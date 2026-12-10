package battleships.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Servizio che gestisce la logica di un colpo sparato su una cella
 */
public class ShootService {

    /**
     * Spara sulla cella indicata. Restituisce lo stato che la cella aveva
     * PRIMA del colpo: è quello che permtte a chi chiama di sapere se il
     * colpo era "nuovo" (WATER o SHIP) oppure ripetuto (HIT o MISSED), e
     * quindi decidere se il turno va consumato o ripetuto
     */
    public CellState shoot(BattleField field, int row, int column) {
        Cell cell = field.getCell(row, column);
        CellState previousState = cell.getState();

        System.out.println("--- Colpo su (" + row + "," + column + ") ---");

        switch (previousState) {
            case WATER -> {
                cell.setState(CellState.MISSED);
                System.out.println("Risultato: acqua, colpo mancato.");
            }
            case SHIP -> {
                cell.setState(CellState.HIT);
                System.out.println("Risultato: nave colpita!");

                List<Cell> shipCells = getShipCells(field, row, column);
                boolean sunk = shipCells.stream().allMatch(c -> c.getState() == CellState.HIT);

                if (sunk) {
                    System.out.println("La nave (lunghezza " + shipCells.size() + ") e' affondata!");
                }

                if (allShipsSunk(field)) {
                    System.out.println("Tutte le navi sono state affondate. Partita terminata!");
                }
            }
            case HIT, MISSED -> System.out.println("Risultato: cella gia' colpita in precedenza, nessun effetto.");
        }

        return previousState;
    }

    /**
     * Trova tutte le celle che appartengono alla stessa nave della cella colpita
     * Le navi sono sempre in linea retta e non si toccano tra loro, quindi
     * l'espansione contigua di celle SHIP/HIT identifica esattamente una nave
     */
    private List<Cell> getShipCells(BattleField field, int row, int column) {
        List<Cell> horizontal = new ArrayList<>();
        int c = column;
        while (c >= 0 && isPartOfShip(field, row, c)) {
            horizontal.add(0, field.getCell(row, c));
            c--;
        }
        c = column + 1;
        while (c < field.getSize() && isPartOfShip(field, row, c)) {
            horizontal.add(field.getCell(row, c));
            c++;
        }

        if (horizontal.size() > 1) {
            return horizontal;
        }

        List<Cell> vertical = new ArrayList<>();
        int r = row;
        while (r >= 0 && isPartOfShip(field, r, column)) {
            vertical.add(0, field.getCell(r, column));
            r--;
        }
        r = row + 1;
        while (r < field.getSize() && isPartOfShip(field, r, column)) {
            vertical.add(field.getCell(r, column));
            r++;
        }

        return vertical.size() > 1 ? vertical : horizontal; // nave di lunghezza 1
    }

    private boolean isPartOfShip(BattleField field, int row, int column) {
        if (row < 0 || row >= field.getSize() || column < 0 || column >= field.getSize()) {
            return false;
        }
        CellState state = field.getCell(row, column).getState();
        return state == CellState.SHIP || state == CellState.HIT;
    }

    public boolean allShipsSunk(BattleField field) {
        for (int i = 0; i < field.getSize(); i++) {
            for (int j = 0; j < field.getSize(); j++) {
                if (field.getCell(i, j).getState() == CellState.SHIP) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Controlla se la nave che contiene la cella indicata è stata affondata. */
    public boolean isShipSunk(BattleField field, int row, int column) {
        List<Cell> shipCells = getShipCells(field, row, column);
        return !shipCells.isEmpty() && shipCells.stream().allMatch(cell -> cell.getState() == CellState.HIT);
    }
}
