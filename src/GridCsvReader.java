import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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
        BattleField field = new BattleField(size);

        for (int i = 0; i < size; i++) {
            String[] values = lines.get(i).split(",");
            for (int j = 0; j < values.length; j++) {
                char symbol = values[j].trim().charAt(0);
                CellState state = CellState.fromSymbol(symbol);
                field.setCell(i, j, new Cell(i, j, state));
            }
        }

        return field;
    }
}
