package exceptions;

// PLACA CON FORMATO INCORRECTO
public class InvalidPlateException extends ParkingException {

    // CONSTRUCTOR
    public InvalidPlateException(String message) {
        super(message);
    }
}
