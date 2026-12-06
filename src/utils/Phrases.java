package utils;

import java.util.Random;

public final class Phrases {

    // GENERADOR DE ELECCIONES
    private static final Random RANDOM = new Random();

    // FRASES DE BIENVENIDA
    private static final String[] WELCOME = {
            "¡Ajá, mi cuadro! Bienvenido, hoy hay ofertas de parqueo.",
            "¡Qué más, pues! Aquí el Cacique le cuida el carro.",
            "¡Oferta relámpago! Puestos libres y precios bacanos."};

    // FRASES DE ENTRADA: %s PLACA, %s RECIBO
    private static final String[] ENTRY = {
            "¡Agregado al carrito! %s ya tiene puesto. Recibo %s.",
            "¡Bacano! Entró %s. Recibo %s.",
            "¡Dale pues! %s adentro, sin vaina. Recibo %s.",
            "¡Último puesto a ese precio! %s quedó anotado. Recibo %s."};

    // FRASES DE SALIDA: %s PLACA, %s VALOR
    private static final String[] EXIT = {
            "¡Compra exitosa! %s pagó %s. Vuelva pronto, mi pelao.",
            "¡Ajá! %s cobrado por %s. Que le vaya bacano, mi cuadro.",
            "Cuentas claras: %s pagó %s. ¡Hasta la próxima!",
            "Pedido entregado: %s salió y dejó %s. ¡Gracias!"};

    // FRASES DE ANULACION
    private static final String[] CANCEL = {
            "Devolución gratis: registro anulado, puesto libre y cero pesos.",
            "Anulado, sin vaina. El puesto quedó libre y no se cobró nada.",
            "Tranquilo, mi cuadro: registro anulado y nada cobrado."};

    // TITULOS DE ERROR
    private static final String[] ERROR_TITLES = {
            "¡Eche, qué vaina!",
            "¡No joda, revise eso!",
            "¡Pilas, mi cuadro!",
            "¡Ajá, algo no cuadra!"};

    // FRASES DE TABLA VACIA
    private static final String[] EMPTY = {
            "Carrito vacío: no hay ningún vehículo adentro.",
            "Todo quietico por aquí. ¡Que lleguen los carros!"};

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
