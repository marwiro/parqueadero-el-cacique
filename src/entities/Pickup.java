package entities;

public class Pickup extends Car {

    // MAXIMO PROPIO DE LA CAMIONETA
    public static final int DAILY_MAXIMUM = 30000;

    // CONSTRUCTOR
    public Pickup(String plate, boolean electric) {
        super(plate, electric);
    }

    // TIPO DE VEHICULO
    @Override
    public VehicleType getType() {
        return VehicleType.PICKUP;
    }

    // 25 POR CIENTO MAS QUE UN CARRO
    @Override
    public int getFractionRate() {
        return super.getFractionRate() * 125 / 100;
    }

    // MAXIMO CADA 24 HORAS
    @Override
    public int getDailyMaximum() {
        return DAILY_MAXIMUM;
    }

    // LA CAMIONETA NO TIENE CONVENIO
    @Override
    public boolean hasElectricDiscount() {
        return false;
    }
}
