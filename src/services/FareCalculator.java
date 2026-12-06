package services;

import entities.Bill;
import entities.Ticket;
import entities.Vehicle;
import exceptions.InvalidTimeException;

import java.time.Duration;
import java.time.LocalDateTime;

public class FareCalculator {

    // REGLAS DE COBRO
    public static final int FREE_MINUTES = 10;
    public static final int FRACTION_MINUTES = 15;
    public static final int NIGHT_SURCHARGE_PERCENT = 120;
    public static final int KWH_PRICE = 900;
    public static final int ROUND_STEP = 50;
    private static final int FRACTIONS_PER_DAY = 24 * 60 / FRACTION_MINUTES;

    // CALCULAR LA CUENTA COMPLETA
    public Bill calculate(Ticket ticket, LocalDateTime exitTime, double kwh) throws InvalidTimeException {
        if (exitTime.isBefore(ticket.getEntryTime())) {
            throw new InvalidTimeException("La salida no puede ser antes de la entrada ("
                    + utils.DateUtils.format(ticket.getEntryTime()) + ").");
        }
        Vehicle vehicle = ticket.getVehicle();
        long minutes = Duration.between(ticket.getEntryTime(), exitTime).toMinutes();

        // LOS PRIMEROS MINUTOS SON GRATIS
        int fractions = 0;
        int nightFractions = 0;
        int parkingValue = 0;
        if (minutes > FREE_MINUTES) {
            fractions = (int) ((minutes + FRACTION_MINUTES - 1) / FRACTION_MINUTES);

            // SUMAR FRACCIONES CON TOPE POR CADA 24 HORAS
            long blockSum = 0;
            long total = 0;
            int currentBlock = 0;
            for (int index = 0; index < fractions; index++) {
                int block = index / FRACTIONS_PER_DAY;
                if (block != currentBlock) {
                    total += Math.min(blockSum, vehicle.getDailyMaximum());
                    blockSum = 0;
                    currentBlock = block;
                }
                LocalDateTime start = ticket.getEntryTime().plusMinutes((long) index * FRACTION_MINUTES);
                if (isNight(start)) {
                    nightFractions++;
                    blockSum += vehicle.getFractionRate() * NIGHT_SURCHARGE_PERCENT / 100;
                } else {
                    blockSum += vehicle.getFractionRate();
                }
            }
            total += Math.min(blockSum, vehicle.getDailyMaximum());
            parkingValue = (int) total;
        }

        // DESCUENTO ELECTRICO: LA MITAD DEL PARQUEO
        int discount = vehicle.hasElectricDiscount() ? parkingValue / 2 : 0;

        // ENERGIA SIN DESCUENTO
        int energyValue = (int) Math.round(kwh * 10) * KWH_PRICE / 10;

        // REDONDEAR UNA SOLA VEZ AL FINAL
        int total = roundUp(parkingValue - discount + energyValue);
        return new Bill(ticket.getId(), vehicle.getPlate(), minutes, fractions, nightFractions,
                parkingValue, discount, energyValue, kwh, total);
    }

    // HORARIO NOCTURNO: 10 PM A 5:59 AM
    public boolean isNight(LocalDateTime time) {
        int hour = time.getHour();
        return hour >= 22 || hour < 6;
    }

    // REDONDEAR HACIA ARRIBA A MULTIPLOS DE 50
    public int roundUp(int value) {
        return (value + ROUND_STEP - 1) / ROUND_STEP * ROUND_STEP;
    }
}
