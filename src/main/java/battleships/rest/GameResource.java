package battleships.rest;

import battleships.model.BattleField;
import battleships.model.CellState;
import battleships.model.GameSession;
import battleships.model.GameStatus;
import battleships.model.ShotResult;
import battleships.persistence.GameRepository;
import jakarta.json.Json;
import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonObject;
import jakarta.json.JsonObjectBuilder;
import jakarta.json.JsonNumber;
import jakarta.json.JsonString;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.io.IOException;

@Path("games")
@Produces(MediaType.APPLICATION_JSON)
public final class GameResource {
    private static final GameRepository REPOSITORY = createRepository();

    @GET
    public Response listGames() {
        try {
            JsonArrayBuilder games = Json.createArrayBuilder();
            for (GameSession game : REPOSITORY.findAll()) games.add(gameJson(game));
            return ok(Json.createObjectBuilder().add("games", games).build());
        } catch (IOException e) {
            return error(500, "FILE_ERROR", "Impossibile leggere i file delle partite.");
        }
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response createGame(JsonObject body) {
        if (body == null || !hasString(body, "player1") || !hasString(body, "player2")) {
            return error(400, "INVALID_REQUEST", "Specificare player1 e player2.");
        }
        try {
            GameSession game = REPOSITORY.create(body.getString("player1", ""), body.getString("player2", ""));
            return Response.status(Response.Status.CREATED)
                    .header("Location", "/api/games/" + game.getId())
                    .type(MediaType.APPLICATION_JSON_TYPE)
                    .entity(envelope(gameJson(game)))
                    .build();
        } catch (IllegalArgumentException e) {
            return error(400, "INVALID_REQUEST", e.getMessage());
        } catch (IOException e) {
            return error(400, "BOARD_NOT_AVAILABLE", "Impossibile caricare i CSV dei giocatori: " + e.getMessage());
        }
    }

    @GET
    @Path("{id}")
    public Response getGame(@PathParam("id") String id) {
        try {
            GameSession game = REPOSITORY.find(id);
            if (game == null) return notFound();
            return ok(gameJson(game));
        } catch (IllegalArgumentException e) {
            return error(400, "INVALID_ID", e.getMessage());
        } catch (IOException e) {
            return error(500, "FILE_ERROR", "Impossibile leggere la partita.");
        }
    }

    @GET
    @Path("{id}/boards")
    public Response getBoards(@PathParam("id") String id, @QueryParam("player") String player) {
        try {
            GameSession game = REPOSITORY.find(id);
            if (game == null) return notFound();
            if (!game.getPlayer1().equals(player) && !game.getPlayer2().equals(player)) {
                return error(400, "INVALID_PLAYER", "player deve essere uno dei partecipanti alla partita.");
            }
            JsonArrayBuilder yours = rows(game.fieldFor(player), false);
            JsonArrayBuilder theirs = rows(game.opponentFieldFor(player), true);
            JsonObject data = Json.createObjectBuilder()
                    .add("player", player)
                    .add("opponent", game.opponentFor(player))
                    .add("yours", yours)
                    .add("theirs", theirs)
                    .build();
            return ok(data);
        } catch (IllegalArgumentException e) {
            return error(400, "INVALID_ID", e.getMessage());
        } catch (IOException e) {
            return error(500, "FILE_ERROR", "Impossibile leggere i campi della partita.");
        }
    }

    @POST
    @Path("{id}/shots")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response shoot(@PathParam("id") String id, JsonObject body) {
        if (body == null || !hasString(body, "player") || !hasInteger(body, "row")
                || !hasInteger(body, "column")) {
            return error(400, "INVALID_REQUEST", "Specificare player, row e column.");
        }
        String player = body.getString("player", "");
        JsonNumber rowNumber = body.getJsonNumber("row");
        JsonNumber columnNumber = body.getJsonNumber("column");
        int row;
        int column;
        try {
            row = rowNumber.intValueExact();
            column = columnNumber.intValueExact();
        } catch (ArithmeticException e) {
            return error(400, "INVALID_REQUEST", "row e column devono essere interi validi.");
        }
        try {
            ShotResult result = REPOSITORY.shoot(id, player, row, column);
            GameSession game = REPOSITORY.find(id);
            JsonObjectBuilder resultData = Json.createObjectBuilder()
                    .add("result", result.name())
                    .add("status", game.getStatus().name())
                    .add("currentPlayer", game.getStatus() == GameStatus.FINISHED ? "" : game.getCurrentPlayer());
            if (game.getWinner() != null) resultData.add("winner", game.getWinner());
            return ok(resultData.build());
        } catch (GameRepository.GameNotFoundException e) {
            return notFound();
        } catch (GameRepository.WrongTurnException e) {
            return error(409, "WRONG_TURN", "Non è il turno di questo giocatore.");
        } catch (IllegalStateException e) {
            return error(409, "GAME_FINISHED", e.getMessage());
        } catch (IllegalArgumentException e) {
            return error(400, "INVALID_REQUEST", e.getMessage());
        } catch (IOException e) {
            return error(500, "FILE_ERROR", "Impossibile salvare la partita.");
        }
    }

    private static JsonObject gameJson(GameSession game) {
        JsonArrayBuilder players = Json.createArrayBuilder().add(game.getPlayer1()).add(game.getPlayer2());
        JsonObjectBuilder data = Json.createObjectBuilder()
                .add("id", game.getId())
                .add("players", players)
                .add("status", game.getStatus().name())
                .add("currentPlayer", game.getStatus() == GameStatus.FINISHED ? "" : game.getCurrentPlayer());
        if (game.getWinner() != null) data.add("winner", game.getWinner());
        return data.build();
    }

    private static JsonArrayBuilder rows(BattleField field, boolean hideShips) {
        JsonArrayBuilder rows = Json.createArrayBuilder();
        for (int row = 0; row < field.getSize(); row++) {
            StringBuilder line = new StringBuilder();
            for (int column = 0; column < field.getSize(); column++) {
                CellState state = field.getCell(row, column).getState();
                if (hideShips && state == CellState.SHIP) state = CellState.WATER;
                if (column > 0) line.append(',');
                line.append(state.getSymbol());
            }
            rows.add(line.toString());
        }
        return rows;
    }

    private static Response ok(JsonObject data) {
        return Response.ok(envelope(data), MediaType.APPLICATION_JSON_TYPE).build();
    }

    private static boolean hasString(JsonObject body, String key) {
        return body.get(key) instanceof JsonString;
    }

    private static boolean hasInteger(JsonObject body, String key) {
        return body.get(key) instanceof JsonNumber number && number.isIntegral();
    }

    private static JsonObject envelope(JsonObject data) {
        return Json.createObjectBuilder().add("status", "ok").add("data", data).build();
    }

    private static Response notFound() {
        return error(404, "GAME_NOT_FOUND", "Partita non trovata.");
    }

    private static Response error(int status, String code, String message) {
        JsonObject entity = Json.createObjectBuilder().add("status", "error")
                .add("error", code).add("message", message).build();
        return Response.status(status).entity(entity).type(MediaType.APPLICATION_JSON_TYPE).build();
    }

    private static GameRepository createRepository() {
        try {
            String configured = System.getProperty("battleships.data.dir", "data");
            return new GameRepository(java.nio.file.Path.of(configured));
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }
}
