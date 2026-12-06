package entities;

public abstract class Vehicle {

    // ATRIBUTOS PRIVADOS
    private final String plate;
    private final boolean electric;

    // CONSTRUCTOR
    protected Vehicle(String plate, boolean electric) {
        this.plate = plate;
        this.electric = electric;
    }

    // METODOS ABSTRACTOS: CADA HIJO DEFINE SU TARIFA
    public abstract VehicleType getType();

    public abstract int getFractionRate();

    public abstract int getDailyMaximum();

    // SOLO CARROS Y MOTOS TIENEN CONVENIO
    public boolean hasElectricDiscount() {
        return electric;
    }

    // FABRICA DE VEHICULOS SEGUN EL TIPO
    public static Vehicle create(VehicleType type, String plate, boolean electric) {
        switch (type) {
            case PICKUP:
                // LA CAMIONETA NUNCA ES ELECTRICA PARA EL COBRO
                return new Pickup(plate, false);
            case MOTORCYCLE:
                return new Motorcycle(plate, electric);
            default:
                return new Car(plate, electric);
        }
    }

    // GETTERS
    public String getPlate() {
        return plate;
    }

    public boolean isElectric() {
        return electric;
    }
}
