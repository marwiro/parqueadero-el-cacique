package exceptions;

// FALLO AL LEER O GUARDAR ARCHIVOS
public class StorageException extends ParkingException {

    // CONSTRUCTOR
    public StorageException(String message) {
        super(message);
    }
}
