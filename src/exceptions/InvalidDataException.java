package exceptions;

// DATO DAÑADO O INCOMPLETO
public class InvalidDataException extends ParkingException {

    // CONSTRUCTOR
    public InvalidDataException(String message) {
        super(message);
    }
}
