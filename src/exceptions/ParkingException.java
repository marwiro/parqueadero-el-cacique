package exceptions;

// EXCEPCION BASE DEL NEGOCIO
public class ParkingException extends Exception {

    // CONSTRUCTOR CON MENSAJE
    public ParkingException(String message) {
        super(message);
    }
}
