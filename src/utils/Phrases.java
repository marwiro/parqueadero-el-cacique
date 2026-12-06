package utils;

import java.util.Random;

public final class Phrases {

    // GENERADOR DE ELECCIONES
    private static final Random RANDOM = new Random();

    // FRASES DE BIENVENIDA
    private static final String[] WELCOME = {
            "¡Ajá, mi cuadro! Bienvenido al parqueadero del Cacique.",
            "¡Qué más, pues! Aquí el Cacique le cuida el carro.",
            "Bienvenido al parqueo del Cacique. ¡Todo bacano por aquí!"};

    // FRASES DE ENTRADA: %s PLACA, %s RECIBO
    private static final String[] ENTRY = {
            "¡Bacano! Entró %s. Recibo %s.",
            "¡Ajá, listo! %s ya tiene puesto. Recibo %s.",
            "Pase, mi pelao: %s quedó anotado. Recibo %s.",
            "¡Dale pues! %s adentro, sin vaina. Recibo %s."};

    // FRASES DE SALIDA: %s PLACA, %s VALOR
    private static final String[] EXIT = {
            "Listo, %s pagó %s. ¡Vaya con Dios y vuelva pronto!",
            "¡Ajá! %s cobrado por %s. Que le vaya bacano, mi cuadro.",
            "%s salió y dejó %s. ¡Gracias, mi pelao!",
            "Cuentas claras: %s pagó %s. ¡Hasta la próxima!"};

    // FRASES DE ANULACION
    private static final String[] CANCEL = {
            "Anulado, sin vaina. El puesto quedó libre y no se cobró nada.",
            "Listo, se borró ese registro. Puesto libre y cero pesos.",
            "Tranquilo, mi cuadro: registro anulado y nada cobrado."};

    // TITULOS DE ERROR
    private static final String[] ERROR_TITLES = {
            "¡Eche, qué vaina!",
            "¡No joda, revise eso!",
            "¡Pilas, mi cuadro!",
            "¡Ajá, algo no cuadra!"};

    // FRASES DE TABLA VACIA
    private static final String[] EMPTY = {
            "Todo quietico por aquí. No hay ningún vehículo adentro.",
            "Parqueadero solo, como plaza un lunes. ¡Que lleguen los carros!"};

    // CONSTRUCTOR PRIVADO
    private Phrases() {
    }

    // BIENVENIDA
    public static String welcome() {
        return pick(WELCOME);
    }

    // ENTRADA REGISTRADA
    public static String entry(String plate, String ticketId) {
        return String.format(pick(ENTRY), plate, ticketId);
    }

    // SALIDA COBRADA
    public static String exit(String plate, String money) {
        return String.format(pick(EXIT), plate, money);
    }

    // REGISTRO ANULADO
    public static String cancel() {
        return pick(CANCEL);
    }

    // TITULO DE ERROR
    public static String errorTitle() {
        return pick(ERROR_TITLES);
    }

    // TABLA SIN VEHICULOS
    public static String emptyTable() {
        return pick(EMPTY);
    }

    // ELEGIR UNA FRASE AL AZAR
    private static String pick(String[] pool) {
        return pool[RANDOM.nextInt(pool.length)];
    }
}
