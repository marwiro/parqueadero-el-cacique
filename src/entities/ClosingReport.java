package entities;

import java.nio.file.Path;
import java.util.List;

// RESULTADO DEL CIERRE DE CAJA
public record ClosingReport(Path file, List<String> lines) {
}
