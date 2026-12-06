package repositories;

import utils.DateUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

public class ErrorLogRepository {

    // ARCHIVO DEL REGISTRO DE ERRORES
    private final Path folder;
    private final Path file;

    // CONSTRUCTOR
    public ErrorLogRepository(Path folder) {
        this.folder = folder;
        this.file = folder.resolve("errores.log");
    }

    // AGREGAR LINEA SIN BORRAR LO ANTERIOR
    public void log(String sourceFile, int lineNumber, String reason) {
        String line = "[" + LocalDateTime.now().format(DateUtils.LOG_TIME) + "] " + sourceFile
                + " línea " + lineNumber + ": " + reason + System.lineSeparator();
        try {
            Files.createDirectories(folder);
            Files.writeString(file, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            // UN FALLO DEL LOG NO DETIENE LA APP
            System.err.println("No se pudo escribir errores.log: " + e.getMessage());
        }
    }
}
