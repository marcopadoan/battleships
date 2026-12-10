package battleships.model;

/** Risultato restituito dall'API dopo un tiro. */
public enum ShotResult {
    HIT,
    SUNK,
    ALL_DOWN,
    MISSED,
    REPEATED
}
