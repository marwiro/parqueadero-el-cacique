package exceptions;

// EL VEHICULO YA ESTA ADENTRO
public class VehicleAlreadyInsideException extends ParkingException {

    // CONSTRUCTOR
    public VehicleAlreadyInsideException(String message) {
        super(message);
    }
}
