package entities;

public enum VehicleType {

    // TIPOS DE VEHICULO
    CAR("CARRO", "Carro"),
    PICKUP("CAMIONETA", "Camioneta"),
    MOTORCYCLE("MOTO", "Moto");

    // ATRIBUTOS
    private final String fileName;
    private final String label;

    // CONSTRUCTOR
    VehicleType(String fileName, String label) {
        this.fileName = fileName;
        this.label = label;
    }

    // GETTERS
    public String getFileName() {
        return fileName;
    }

    public String getLabel() {
        return label;
    }

    // LAS MOTOS TIENEN PUESTOS PROPIOS
    public boolean usesMotorcycleSpot() {
        return this == MOTORCYCLE;
    }

    // BUSCAR TIPO POR TEXTO DEL ARCHIVO
    public static VehicleType fromFileName(String text) {
        for (VehicleType type : values()) {
            if (type.fileName.equals(text)) {
                return type;
            }
        }
        return null;
    }

    // TEXTO PARA LA LISTA DESPLEGABLE
    @Override
    public String toString() {
        return label;
    }
}
