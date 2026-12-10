package battleships.persistence;

import battleships.model.BattleField;
import battleships.model.Cell;
import battleships.model.CellState;
import battleships.model.GameSession;
import battleships.model.GameStatus;
import battleships.model.GridCsvReader;
import battleships.model.GridCsvWriter;
import battleships.model.ShootService;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Persistenza su file CSV: non usa un database. */
public final class GameRepository {
    private static final Pattern PLAYER_NAME = Pattern.compile("[A-Za-z0-9_-]{1,24}");
    private final Path dataDirectory;
    private final Path gamesDirectory;
    private final GridCsvReader sourceReader = new GridCsvReader();
    private final GridCsvWriter writer = new GridCsvWriter();
    private final ShootService shootService = new ShootService();

    public GameRepository(Path dataDirectory) throws IOException {
        this.dataDirectory = dataDirectory.toAbsolutePath().normalize();
        this.gamesDirectory = this.dataDirectory.resolve("games");
        Files.createDirectories(gamesDirectory);
    }

    public synchronized GameSession create(String player1, String player2) throws IOException {
        validatePlayerName(player1);
        validatePlayerName(player2);
        if (player1.equalsIgnoreCase(player2)) {
            throw new IllegalArgumentException("I due giocatori devono essere diversi.");
        }
        BattleField field1 = sourceReader.readFromFile(dataDirectory.resolve(player1 + ".csv"));
        BattleField field2 = sourceReader.readFromFile(dataDirectory.resolve(player2 + ".csv"));
        String id = UUID.randomUUID().toString();
        GameSession game = new GameSession(id, player1, player2, field1, field2, player1, null,
                GameStatus.IN_PROGRESS);
        save(game);
        return game;
    }

    public synchronized GameSession find(String id) throws IOException {
        UUID uuid = parseId(id);
        Path metadata = metadataPath(uuid.toString());
        if (!Files.isRegularFile(metadata)) return null;
        List<String> values = Files.readAllLines(metadata);
        if (values.size() != 1) throw new IOException("Metadati della partita non validi: " + id);
        String[] parts = values.get(0).split(",", -1);
        if (parts.length != 5) throw new IOException("Metadati della partita non validi: " + id);
        String player1 = parts[0];
        String player2 = parts[1];
        String currentPlayer = parts[2];
        String winner = parts[3].isEmpty() ? null : parts[3];
        GameStatus status;
        try {
            status = GameStatus.valueOf(parts[4]);
        } catch (IllegalArgumentException e) {
            throw new IOException("Stato della partita non valido: " + id, e);
        }
        validatePlayerName(player1);
        validatePlayerName(player2);
        if (!player1.equals(currentPlayer) && !player2.equals(currentPlayer)) {
            throw new IOException("Turno della partita non valido: " + id);
        }
        return new GameSession(id, player1, player2,
                readState(boardPath(id, "player1")), readState(boardPath(id, "player2")),
                currentPlayer, winner, status);
    }

    public synchronized List<GameSession> findAll() throws IOException {
        List<GameSession> games = new ArrayList<>();
        try (Stream<Path> paths = Files.list(gamesDirectory)) {
            for (Path path : paths.filter(p -> p.getFileName().toString().endsWith("_meta.csv")).toList()) {
                String filename = path.getFileName().toString();
                games.add(find(filename.substring(0, filename.length() - "_meta.csv".length())));
            }
        }
        return games;
    }

    public synchronized String shoot(String id, String player, int row, int column) throws IOException {
        GameSession game = find(id);
        if (game == null) throw new GameNotFoundException();
        if (game.getStatus() == GameStatus.FINISHED) {
            throw new IllegalStateException("La partita è già terminata.");
        }
        if (!game.getPlayer1().equals(player) && !game.getPlayer2().equals(player)) {
            throw new IllegalArgumentException("Il giocatore non fa parte della partita.");
        }
        if (!game.getCurrentPlayer().equals(player)) {
            throw new WrongTurnException();
        }
        BattleField target = game.opponentFieldFor(player);
        if (row < 0 || column < 0 || row >= target.getSize() || column >= target.getSize()) {
            throw new IllegalArgumentException("Riga e colonna devono essere comprese tra 0 e 14.");
        }

        CellState previous = target.getCell(row, column).getState();
        if (previous == CellState.HIT || previous == CellState.MISSED) return "REPEATED";
        shootService.shoot(target, row, column);

        if (shootService.allShipsSunk(target)) {
            game.finish(player);
            save(game);
            return "ALL_DOWN";
        }
        boolean sunk = previous == CellState.SHIP && isShipSunk(target, row, column);
        game.setCurrentPlayer(game.opponentFor(player));
        save(game);
        if (previous == CellState.WATER) return "MISSED";
        return sunk ? "SUNK" : "HIT";
    }

    public synchronized void save(GameSession game) throws IOException {
        writer.writeToFile(game.getField1(), boardPath(game.getId(), "player1"));
        writer.writeToFile(game.getField2(), boardPath(game.getId(), "player2"));
        writeAtomically(metadataPath(game.getId()), String.join(",", game.getPlayer1(), game.getPlayer2(),
                game.getCurrentPlayer(), game.getWinner() == null ? "" : game.getWinner(), game.getStatus().name()));
    }

    private BattleField readState(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path);
        if (lines.size() != 15) throw new IOException("Campo salvato non valido: " + path);
        BattleField field = new BattleField(15);
        for (int row = 0; row < 15; row++) {
            String[] cells = lines.get(row).split(",", -1);
            if (cells.length != 15) throw new IOException("Riga CSV non valida in " + path);
            for (int column = 0; column < 15; column++) {
                if (cells[column].length() != 1) throw new IOException("Cella CSV non valida in " + path);
                CellState state;
                try {
                    state = CellState.fromSymbol(cells[column].charAt(0));
                } catch (IllegalArgumentException e) {
                    throw new IOException("Simbolo CSV non valido in " + path, e);
                }
                field.setCell(row, column, new Cell(row, column, state));
            }
        }
        return field;
    }

    private boolean isShipSunk(BattleField field, int row, int column) {
        boolean horizontal = true;
        int left = column - 1;
        while (left >= 0 && isHitOrShip(field.getCell(row, left).getState())) left--;
        int right = column + 1;
        while (right < field.getSize() && isHitOrShip(field.getCell(row, right).getState())) right++;
        int horizontalLength = right - left - 1;
        if (horizontalLength > 1) {
            for (int col = left + 1; col < right; col++) horizontal &= field.getCell(row, col).getState() == CellState.HIT;
            return horizontal;
        }
        int top = row - 1;
        while (top >= 0 && isHitOrShip(field.getCell(top, column).getState())) top--;
        int bottom = row + 1;
        while (bottom < field.getSize() && isHitOrShip(field.getCell(bottom, column).getState())) bottom++;
        for (int r = top + 1; r < bottom; r++) {
            if (field.getCell(r, column).getState() != CellState.HIT) return false;
        }
        return true;
    }

    private boolean isHitOrShip(CellState state) {
        return state == CellState.HIT || state == CellState.SHIP;
    }

    private Path boardPath(String id, String suffix) {
        return gamesDirectory.resolve(id + "_" + suffix + ".csv");
    }

    private Path metadataPath(String id) {
        return gamesDirectory.resolve(id + "_meta.csv");
    }

    private static UUID parseId(String id) {
        try {
            return UUID.fromString(id);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("ID partita non valido.");
        }
    }

    private static void validatePlayerName(String name) {
        if (name == null || !PLAYER_NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("Nome giocatore non valido (1-24 lettere, numeri, _ o -).");
        }
    }

    private static void writeAtomically(Path target, String content) throws IOException {
        Path temp = Files.createTempFile(target.getParent(), "game-", ".tmp");
        try {
            Files.writeString(temp, content);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public static final class GameNotFoundException extends RuntimeException { }
    public static final class WrongTurnException extends RuntimeException { }
}
