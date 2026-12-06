package exceptions;

// FECHA U HORA INCORRECTA
public class InvalidTimeException extends ParkingException {

    // CONSTRUCTOR
    public InvalidTimeException(String message) {
        super(message);
    }
}
