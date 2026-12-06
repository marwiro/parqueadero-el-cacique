package entities;

public class Car extends Vehicle {

    // TARIFAS DEL CARRO
    public static final int FRACTION_RATE = 1200;
    public static final int DAILY_MAXIMUM = 25000;

    // CONSTRUCTOR
    public Car(String plate, boolean electric) {
        super(plate, electric);
    }

    // TIPO DE VEHICULO
    @Override
    public VehicleType getType() {
        return VehicleType.CAR;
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
