package utils;

import java.text.NumberFormat;
import java.util.Locale;

public final class Money {

    // FORMATO DE PESOS COLOMBIANOS
    private static final NumberFormat FORMAT = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"));

    // CONSTRUCTOR PRIVADO
    private Money() {
    }

    // VALOR COMO TEXTO CON PUNTOS
    public static String format(long value) {
        return "$" + FORMAT.format(value);
    }
}
