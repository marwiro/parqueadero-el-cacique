package utils;

import exceptions.InvalidTimeException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public final class DateUtils {

    // FORMATOS DEL PROYECTO
    public static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    public static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    public static final DateTimeFormatter FILE_DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // CONSTRUCTOR PRIVADO
    private DateUtils() {
    }

    // LEER FECHA ESCRITA POR EL USUARIO
    public static LocalDateTime parseOrThrow(String text) throws InvalidTimeException {
        if (text == null || text.isBlank()) {
            throw new InvalidTimeException("Escriba la fecha y hora con el formato dd/MM/aaaa HH:mm.");
        }
        try {
            return LocalDateTime.parse(text.strip(), DATE_TIME);
        } catch (DateTimeParseException e) {
            throw new InvalidTimeException("La fecha y hora no es válida. Use el formato dd/MM/aaaa HH:mm, por ejemplo 05/12/2026 07:30.");
        }
    }

    // FECHA Y HORA COMO TEXTO
    public static String format(LocalDateTime dateTime) {
        return dateTime.format(DATE_TIME);
    }
}
