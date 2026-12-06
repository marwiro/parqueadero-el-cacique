package exceptions;

// NO QUEDAN PUESTOS LIBRES
public class LotFullException extends ParkingException {

    // CONSTRUCTOR
    public LotFullException(String message) {
        super(message);
    }
}
