package entities;

public class Motorcycle extends Vehicle {

    // TARIFAS DE LA MOTO
    public static final int FRACTION_RATE = 600;
    public static final int DAILY_MAXIMUM = 10000;

    // CONSTRUCTOR
    public Motorcycle(String plate, boolean electric) {
        super(plate, electric);
    }

    // TIPO DE VEHICULO
    @Override
    public VehicleType getType() {
        return VehicleType.MOTORCYCLE;
    }

    // VALOR POR FRACCION
    @Override
    public int getFractionRate() {
        return FRACTION_RATE;
    }

    // MAXIMO CADA 24 HORAS
    @Override
    public int getDailyMaximum() {
        return DAILY_MAXIMUM;
    }
}
