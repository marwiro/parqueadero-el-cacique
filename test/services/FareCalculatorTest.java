package services;

import entities.Bill;
import entities.Ticket;
import entities.Vehicle;
import entities.VehicleType;
import exceptions.InvalidTimeException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FareCalculatorTest {

    // CALCULADORA A PROBAR
    private final FareCalculator calculator = new FareCalculator();

    // ARMAR UN RECIBO DE PRUEBA
    private Ticket ticket(VehicleType type, boolean electric, LocalDateTime entry) {
        return new Ticket("T-0001", Vehicle.create(type, "ABC123", electric), entry);
    }

    private LocalDateTime at(int day, int hour, int minute) {
        return LocalDateTime.of(2026, 12, day, hour, minute);
    }

    // CASOS DEL ENUNCIADO
    @Test
    void tenMinutesAreFree() throws Exception {
        Bill bill = calculator.calculate(ticket(VehicleType.CAR, false, at(5, 7, 0)), at(5, 7, 10), 0);
        assertEquals(0, bill.total());
    }

    @Test
    void carPaysSevenFractions() throws Exception {
        Bill bill = calculator.calculate(ticket(VehicleType.CAR, false, at(5, 7, 30)), at(5, 9, 10), 0);
        assertEquals(8400, bill.total());
    }

    @Test
    void motorcycleCrossesIntoNight() throws Exception {
        Bill bill = calculator.calculate(ticket(VehicleType.MOTORCYCLE, false, at(5, 21, 50)), at(5, 22, 20), 0);
        assertEquals(2, bill.fractions());
        assertEquals(1, bill.nightFractions());
        assertEquals(1320, bill.parkingValue());
        assertEquals(1350, bill.total());
    }

    @Test
    void electricCarGetsHalfAndPaysEnergy() throws Exception {
        Bill bill = calculator.calculate(ticket(VehicleType.CAR, true, at(5, 10, 0)), at(5, 12, 15), 12.5);
        assertEquals(16650, bill.total());
    }

    // REGLAS EXTRA
    @Test
    void pickupPaysMoreAndHasNoElectricDiscount() throws Exception {
        Bill bill = calculator.calculate(ticket(VehicleType.PICKUP, true, at(5, 8, 0)), at(5, 9, 0), 0);
        assertEquals(6000, bill.total());
        assertEquals(0, bill.discount());
    }

    @Test
    void dailyMaximumAppliesEveryTwentyFourHours() throws Exception {
        Ticket car = ticket(VehicleType.CAR, false, at(5, 10, 0));
        assertEquals(25000, calculator.calculate(car, at(6, 10, 0), 0).total());
        assertEquals(26200, calculator.calculate(car, at(6, 10, 15), 0).total());
    }

    @Test
    void exitBeforeEntryIsRejected() {
        Ticket car = ticket(VehicleType.CAR, false, at(5, 10, 0));
        assertThrows(InvalidTimeException.class, () -> calculator.calculate(car, at(5, 9, 59), 0));
    }
}
