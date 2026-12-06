package entities;

public enum TicketStatus {

    // ESTADOS DEL RECIBO
    ACTIVE("ACTIVO"),
    CLOSED("CERRADO"),
    CANCELED("ANULADO");

    // ATRIBUTO
    private final String fileName;

    // CONSTRUCTOR
    TicketStatus(String fileName) {
        this.fileName = fileName;
    }

    // GETTER
    public String getFileName() {
        return fileName;
    }

    // BUSCAR ESTADO POR TEXTO DEL ARCHIVO
    public static TicketStatus fromFileName(String text) {
        for (TicketStatus status : values()) {
            if (status.fileName.equals(text)) {
                return status;
            }
        }
        return null;
    }
}
