package battleships.model;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Servizio responsabile SOLO della lettura del file CSV originale e della sua
 * trasposizione in un BattleField
 */
public class GridCsvReader {

    public BattleField readFromFile(Path csvPath) throws IOException {
        List<String> lines;

        try (Stream<String> stream = Files.lines(csvPath)) {
            lines = stream.toList();
        }

        int size = lines.size();
        if (size != 15) {
            throw new IOException("Expected a 15x15 board in " + csvPath + ", but found " + size + " rows.");
        }

        BattleField field = new BattleField(size);

        for (int i = 0; i < size; i++) {
            String[] values = lines.get(i).split(",", -1);
            if (values.length != size) {
                throw new IOException("Expected 15 cells in row " + (i + 1) + " of " + csvPath
                        + ", but found " + values.length + ".");
            }

            for (int j = 0; j < size; j++) {
                String value = values[j].trim();
                if (value.length() != 1) {
                    throw new IOException("Invalid cell at row " + (i + 1) + ", column " + (j + 1)
                            + " in " + csvPath + ": expected A or N.");
                }

                CellState state;
                try {
                    state = CellState.fromSymbol(value.charAt(0));
                } catch (IllegalArgumentException e) {
                    throw new IOException("Invalid cell at row " + (i + 1) + ", column " + (j + 1)
                            + " in " + csvPath + ": expected A or N.", e);
                }
                if (state != CellState.WATER && state != CellState.SHIP) {
                    throw new IOException("Source board " + csvPath + " must contain only A and N cells.");
                }
                field.setCell(i, j, new Cell(i, j, state));
            }
        }

        validateFleet(field, csvPath);
        return field;
    }

    private void validateFleet(BattleField field, Path csvPath) throws IOException {
        int size = field.getSize();
        int[][] componentIds = new int[size][size];
        Map<Integer, Integer> shipsByLength = new java.util.HashMap<>();
        int nextComponentId = 0;
        int[] rowOffsets = {-1, 1, 0, 0};
        int[] columnOffsets = {0, 0, -1, 1};

        for (int row = 0; row < size; row++) {
            for (int column = 0; column < size; column++) {
                if (field.getCell(row, column).getState() != CellState.SHIP || componentIds[row][column] != 0) {
                    continue;
                }

                int componentId = ++nextComponentId;
                ArrayDeque<int[]> pending = new ArrayDeque<>();
                java.util.ArrayList<int[]> shipCells = new java.util.ArrayList<>();
                pending.add(new int[]{row, column});
                componentIds[row][column] = componentId;

                while (!pending.isEmpty()) {
                    int[] cell = pending.removeFirst();
                    shipCells.add(cell);
                    for (int direction = 0; direction < rowOffsets.length; direction++) {
                        int nextRow = cell[0] + rowOffsets[direction];
                        int nextColumn = cell[1] + columnOffsets[direction];
                        if (nextRow >= 0 && nextRow < size && nextColumn >= 0 && nextColumn < size
                                && field.getCell(nextRow, nextColumn).getState() == CellState.SHIP
                                && componentIds[nextRow][nextColumn] == 0) {
                            componentIds[nextRow][nextColumn] = componentId;
                            pending.add(new int[]{nextRow, nextColumn});
                        }
                    }
                }

                boolean sameRow = shipCells.stream().allMatch(cell -> cell[0] == shipCells.get(0)[0]);
                boolean sameColumn = shipCells.stream().allMatch(cell -> cell[1] == shipCells.get(0)[1]);
                if (!sameRow && !sameColumn) {
                    throw new IOException("Ships in " + csvPath + " must be straight and contiguous.");
                }
                shipsByLength.merge(shipCells.size(), 1, Integer::sum);
            }
        }

        for (int row = 0; row < size; row++) {
            for (int column = 0; column < size; column++) {
                if (componentIds[row][column] == 0) {
                    continue;
                }
                for (int rowOffset = -1; rowOffset <= 1; rowOffset++) {
                    for (int columnOffset = -1; columnOffset <= 1; columnOffset++) {
                        int neighborRow = row + rowOffset;
                        int neighborColumn = column + columnOffset;
                        if (neighborRow >= 0 && neighborRow < size && neighborColumn >= 0 && neighborColumn < size
                                && componentIds[neighborRow][neighborColumn] != 0
                                && componentIds[neighborRow][neighborColumn] != componentIds[row][column]) {
                            throw new IOException("Ships in " + csvPath + " must not touch, including diagonally.");
                        }
                    }
                }
            }
        }

        Map<Integer, Integer> expectedFleet = Map.of(1, 5, 2, 5, 3, 3, 4, 2, 5, 1);
        if (!shipsByLength.equals(expectedFleet)) {
            throw new IOException("Invalid fleet in " + csvPath + ": expected ship lengths " + expectedFleet
                    + " but found " + shipsByLength + ".");
        }
    }
}
