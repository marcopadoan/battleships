package battleships.model;

import java.util.Objects;

/** Stato persistente di una partita tra due giocatori. */
public final class GameSession {
    private final String id;
    private final String player1;
    private final String player2;
    private final BattleField field1;
    private final BattleField field2;
    private String currentPlayer;
    private String winner;
    private GameStatus status;

    public GameSession(String id, String player1, String player2, BattleField field1, BattleField field2,
                       String currentPlayer, String winner, GameStatus status) {
        this.id = Objects.requireNonNull(id);
        this.player1 = Objects.requireNonNull(player1);
        this.player2 = Objects.requireNonNull(player2);
        this.field1 = Objects.requireNonNull(field1);
        this.field2 = Objects.requireNonNull(field2);
        this.currentPlayer = Objects.requireNonNull(currentPlayer);
        this.winner = winner;
        this.status = Objects.requireNonNull(status);
    }

    public String getId() { return id; }
    public String getPlayer1() { return player1; }
    public String getPlayer2() { return player2; }
    public BattleField getField1() { return field1; }
    public BattleField getField2() { return field2; }
    public String getCurrentPlayer() { return currentPlayer; }
    public String getWinner() { return winner; }
    public GameStatus getStatus() { return status; }
    public void setCurrentPlayer(String currentPlayer) { this.currentPlayer = currentPlayer; }
    public void finish(String winner) {
        this.winner = winner;
        this.status = GameStatus.FINISHED;
    }

    public BattleField fieldFor(String player) {
        if (player1.equals(player)) return field1;
        if (player2.equals(player)) return field2;
        throw new IllegalArgumentException("Il giocatore non fa parte della partita.");
    }

    public BattleField opponentFieldFor(String player) {
        if (player1.equals(player)) return field2;
        if (player2.equals(player)) return field1;
        throw new IllegalArgumentException("Il giocatore non fa parte della partita.");
    }

    public String opponentFor(String player) {
        if (player1.equals(player)) return player2;
        if (player2.equals(player)) return player1;
        throw new IllegalArgumentException("Il giocatore non fa parte della partita.");
    }
}
