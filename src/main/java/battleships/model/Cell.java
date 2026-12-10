package battleships.model;

/**
 * Bean che rappresenta una singola casella del campo di battaglia.
 * Nessuna logica qui dentro: solo stato + getter/setter.
 */
public class Cell {

    private final int row;
    private final int column;
    private CellState state;

    public Cell(int row, int column, CellState state) {
        this.row = row;
        this.column = column;
        this.state = state;
    }

    public int getRow() {
        return row;
    }

    public int getColumn() {
        return column;
    }

    public CellState getState() {
        return state;
    }

    public void setState(CellState state) {
        this.state = state;
    }

    @Override
    public String toString() {
        return String.valueOf(state.getSymbol());
    }
}
