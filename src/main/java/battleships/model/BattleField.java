package battleships.model;

/**
 * Modello dati che rappresenta l'intero campo di battaglia come matrice di Cell
 */
public class BattleField {

    private final Cell[][] grid;
    private final int size;

    public BattleField(int size) {
        this.size = size;
        this.grid = new Cell[size][size];
    }

    public int getSize() {
        return size;
    }

    public Cell getCell(int row, int column) {
        return grid[row][column];
    }

    public void setCell(int row, int column, Cell cell) {
        grid[row][column] = cell;
    }

    public void print() {
        for (Cell[] row : grid) {
            StringBuilder sb = new StringBuilder();
            for (Cell cell : row) {
                sb.append(cell.getState().getSymbol()).append(' ');
            }
            System.out.println(sb.toString().trim());
        }
    }

    /**
     * Come print() ma nasconde le navi non ancora colpite mostrando 'A'
     * al loro posto. Da usare per mostrare il campo dell'AVVERSARIO durante
     * il proprio turno: chi attacca deve vedere solo ciò che ha già scoperto
     * (acqua mancata, colpi andati a segno) non le navi non ancora individuate.
     */
    public void printHidingShips() {
        for (Cell[] row : grid) {
            StringBuilder sb = new StringBuilder();
            for (Cell cell : row) {
                char symbol = (cell.getState() == CellState.SHIP) ? CellState.WATER.getSymbol() : cell.getState().getSymbol();
                sb.append(symbol).append(' ');
            }
            System.out.println(sb.toString().trim());
        }
    }
}
