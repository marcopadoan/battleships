package battleships.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Servizio che genera automaticamente un BattleField con le navi
 * posizionate casualmente, rispettando le quantità richieste e senza
 * mai far toccare due navi tra loro (nemmeno in diagonale)
 */
public class ShipPlacementService {

    private static final int[] SHIP_LENGTHS = {5, 4, 4, 3, 3, 3, 2, 2, 2, 2, 2, 1, 1, 1, 1, 1};
    private static final int MAX_GENERATION_ATTEMPTS = 100;

    private final Random random = new Random();

    public BattleField generate(int size) {
        if (size < 5) {
            throw new IllegalArgumentException("Board size must be at least 5.");
        }

        // Restart a partial board when random placement gets stuck, but cap
        // the number of restarts so impossible board sizes cannot loop forever.
        for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
            BattleField field = tryGenerate(size);
            if (field != null) {
                return field;
            }
        }

        throw new IllegalArgumentException("Could not place the full fleet on a " + size + "x" + size + " board.");
    }

    private BattleField tryGenerate(int size) {
        CellState[][] states = new CellState[size][size];
        for (CellState[] row : states) {
            java.util.Arrays.fill(row, CellState.WATER);
        }

        for (int length : SHIP_LENGTHS) {
            boolean placed = false;
            for (int tentativo = 0; tentativo < 500 && !placed; tentativo++) {
                boolean orizzontale = random.nextBoolean();
                int row = random.nextInt(size);
                int column = random.nextInt(size);
                List<int[]> celle = celleValide(states, size, row, column, length, orizzontale);
                if (celle != null) {
                    for (int[] cella : celle) {
                        states[cella[0]][cella[1]] = CellState.SHIP;
                    }
                    placed = true;
                }
            }
            if (!placed) {
                return null; // riprova da capo con tryGenerate()
            }
        }

        BattleField field = new BattleField(size);
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                field.setCell(i, j, new Cell(i, j, states[i][j]));
            }
        }
        return field;
    }

    /**
     * Restituisce le coordinate delle celle occupate da una nave di data
     * lunghezza/orientamento a partire da (row, column) oppure null se il
     * posizionamento non e' valido (fuori dai bordi, sovrapposto, o troppo
     * vicino a un'altra nave)
     */
    private List<int[]> celleValide(CellState[][] states, int size, int row, int column, int length, boolean orizzontale) {
        List<int[]> celle = new ArrayList<>();
        for (int i = 0; i < length; i++) {
            int r = row + (orizzontale ? 0 : i);
            int c = column + (orizzontale ? i : 0);
            if (r < 0 || r >= size || c < 0 || c >= size) {
                return null;
            }
            celle.add(new int[]{r, c});
        }

        for (int[] cella : celle) {
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    int nr = cella[0] + dr;
                    int nc = cella[1] + dc;
                    if (nr >= 0 && nr < size && nc >= 0 && nc < size && states[nr][nc] == CellState.SHIP) {
                        return null;
                    }
                }
            }
        }

        return celle;
    }
}
