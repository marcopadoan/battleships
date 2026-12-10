package battleships.model;

/**
 * Rappresenta i possibili stati di una cella del campo di battaglia
 */
public enum CellState {
    WATER('A'),
    SHIP('N'),
    HIT('C'),
    MISSED('M');

    private final char symbol;

    CellState(char symbol) {
        this.symbol = symbol;
    }

    public char getSymbol() {
        return symbol;
    }

    /**
     * Ricostruisce l'enum a partire dal carattere letto dal CSV
     */
    public static CellState fromSymbol(char symbol) {
        for (CellState state : values()) {
            if (state.symbol == symbol) {
                return state;
            }
        }
        throw new IllegalArgumentException("Simbolo non valido: " + symbol);
    }
}
