package repositories;

import utils.DateUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public class ClosingRepository {

    // CARPETA DE LOS CIERRES
    private final Path folder;

    // CONSTRUCTOR
    public ClosingRepository(Path folder) {
        this.folder = folder;
    }

    // ESCRIBIR EL CIERRE DEL DIA
    public Path write(LocalDate date, List<String> lines) throws IOException {
        Files.createDirectories(folder);
        Path file = folder.resolve("cierre_" + date.format(DateUtils.FILE_DAY) + ".txt");
        Files.writeString(file, String.join(System.lineSeparator(), lines) + System.lineSeparator(),
                StandardCharsets.UTF_8);
        return file;
    }
}
