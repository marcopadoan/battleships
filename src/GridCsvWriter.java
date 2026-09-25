import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Servizio responsabile SOLO della scrittura del BattleField su CSV
 * Ogni chiamata SOVRASCRIVE interamente il file (non fa append)
 */
public class GridCsvWriter {

    public void writeToFile(BattleField field, Path csvPath) throws IOException {
        String content = IntStream.range(0, field.getSize())
                .mapToObj(i -> IntStream.range(0, field.getSize())
                        .mapToObj(j -> String.valueOf(field.getCell(i, j).getState().getSymbol()))
                        .collect(Collectors.joining(",")))
                .collect(Collectors.joining(System.lineSeparator()));

        if (csvPath.getParent() != null) {
            Files.createDirectories(csvPath.getParent());
        }

        Files.writeString(csvPath, content,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE);
    }
}