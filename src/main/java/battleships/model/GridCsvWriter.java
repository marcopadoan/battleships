package battleships.model;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.StandardCopyOption;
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

        Path target = csvPath.toAbsolutePath().normalize();
        Files.createDirectories(target.getParent());
        Path temporaryFile = Files.createTempFile(target.getParent(), "board-", ".tmp");
        try {
            Files.writeString(temporaryFile, content, StandardOpenOption.TRUNCATE_EXISTING);
            try {
                Files.move(temporaryFile, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }
}
