package services;

import entities.Bill;
import entities.Ticket;
import entities.Vehicle;
import entities.VehicleType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repositories.ClosingRepository;
import repositories.ErrorLogRepository;
import repositories.TicketRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RulesAuditTest {

    private final FareCalculator calculator = new FareCalculator();

    @TempDir
    Path folder;

    private LocalDateTime at(int day, int hour, int minute) {
        return LocalDateTime.of(2026, 12, day, hour, minute);
    }

    private int total(VehicleType type, boolean electric, LocalDateTime entry, LocalDateTime exit, double kwh) throws Exception {
        Ticket ticket = new Ticket("T-0001", Vehicle.create(type, "ABC123", electric), entry);
        return calculator.calculate(ticket, exit, kwh).total();
    }

    // MINUTOS GRATIS Y FRACCIONES
    @Test
    void freeMinutesAndFractionBoundaries() throws Exception {
        assertEquals(0, total(VehicleType.CAR, false, at(5, 9, 0), at(5, 9, 10), 0));
        assertEquals(1200, total(VehicleType.CAR, false, at(5, 9, 0), at(5, 9, 11), 0));
        assertEquals(1200, total(VehicleType.CAR, false, at(5, 9, 0), at(5, 9, 15), 0));
        assertEquals(2400, total(VehicleType.CAR, false, at(5, 9, 0), at(5, 9, 16), 0));
    }

    // TARIFAS POR TIPO
    @Test
    void ratesPerVehicleType() throws Exception {
        assertEquals(6000, total(VehicleType.PICKUP, false, at(5, 8, 0), at(5, 9, 0), 0));
        assertEquals(2400, total(VehicleType.MOTORCYCLE, false, at(5, 8, 0), at(5, 9, 0), 0));
        assertEquals(4800, total(VehicleType.CAR, false, at(5, 8, 0), at(5, 9, 0), 0));
    }

    // HORARIO NOCTURNO
    @Test
    void nightStartsAt22AndEndsAt559() throws Exception {
        Bill nightEntry = calculator.calculate(new Ticket("T-0001", Vehicle.create(VehicleType.CAR, "ABC123", false), at(5, 22, 0)), at(5, 22, 15), 0);
        assertEquals(1, nightEntry.nightFractions());
        assertEquals(1450, nightEntry.total());
        assertEquals(0, calculator.calculate(new Ticket("T-0001", Vehicle.create(VehicleType.CAR, "ABC123", false), at(5, 21, 45)), at(5, 21, 55), 0).nightFractions());
        Bill morning = calculator.calculate(new Ticket("T-0001", Vehicle.create(VehicleType.CAR, "ABC123", false), at(5, 5, 45)), at(5, 6, 0), 0);
        assertEquals(1, morning.nightFractions());
        Bill day = calculator.calculate(new Ticket("T-0001", Vehicle.create(VehicleType.CAR, "ABC123", false), at(5, 6, 0)), at(5, 6, 15), 0);
        assertEquals(0, day.nightFractions());
    }

    // MAXIMO CADA 24 HORAS DESDE LA ENTRADA
    @Test
    void dailyMaximumPerBlockOf24Hours() throws Exception {
        assertEquals(25000, total(VehicleType.CAR, false, at(5, 8, 0), at(6, 8, 0), 0));
        assertEquals(26200, total(VehicleType.CAR, false, at(5, 8, 0), at(6, 8, 10), 0));
        assertEquals(27400, total(VehicleType.CAR, false, at(5, 8, 0), at(6, 8, 25), 0));
        assertEquals(30000, total(VehicleType.MOTORCYCLE, false, at(5, 8, 0), at(8, 8, 0), 0));
        assertEquals(30000, total(VehicleType.PICKUP, false, at(5, 8, 0), at(6, 8, 0), 0));
    }

    // DESCUENTO ELECTRICO Y ENERGIA
    @Test
    void electricDiscountOnlyOnParkingAndEnergyRoundedOnce() throws Exception {
        assertEquals(2500, total(VehicleType.CAR, true, at(5, 8, 0), at(5, 9, 0), 0.1));
        assertEquals(2400, total(VehicleType.CAR, true, at(5, 8, 0), at(5, 9, 0), 0));
        assertEquals(6000, total(VehicleType.PICKUP, true, at(5, 8, 0), at(5, 9, 0), 0));
    }

    // CAMIONETA ELECTRICA SE COBRA COMO NORMAL
    @Test
    void electricPickupIsTreatedAsNormalPickup() throws Exception {
        ParkingServiceImpl service = new ParkingServiceImpl(new TicketRepository(folder, new ErrorLogRepository(folder)),
                new ClosingRepository(folder));
        service.registerEntry(VehicleType.PICKUP, "JKL456", true, at(5, 8, 0));
        assertFalse(service.findActive("JKL456").get().getVehicle().isElectric());
        assertTrue(Files.readString(folder.resolve("tickets.csv")).contains("CAMIONETA;N;"));
    }

    // LIMITES DE ENERGIA Y PUNTO O COMA
    @Test
    void kwhFormats() throws Exception {
        ParkingServiceImpl service = new ParkingServiceImpl(new TicketRepository(folder, new ErrorLogRepository(folder)),
                new ClosingRepository(folder));
        service.registerEntry(VehicleType.MOTORCYCLE, "ABC12D", true, at(5, 8, 0));
        assertEquals(72000, service.calculateBill("abc-12d", "80", at(5, 8, 5)).energyValue());
        assertEquals(1350, service.calculateBill("ABC12D", " 1,5 ", at(5, 8, 5)).energyValue());
        for (String bad : new String[]{"80,1", "-1", "1,25", "abc", "1e1", "12.", ".5"}) {
            org.junit.jupiter.api.Assertions.assertThrows(exceptions.InvalidEnergyException.class,
                    () -> service.calculateBill("ABC12D", bad, at(5, 8, 5)), bad);
        }
    }

    // MUCHOS VEHICULOS EN EL ARCHIVO NO DAN CUPOS NEGATIVOS
    @Test
    void freeSpotsNeverNegative() throws Exception {
        StringBuilder text = new StringBuilder(TicketRepository.HEADER).append("\n");
        for (int i = 1; i <= 45; i++) {
            text.append(String.format("T-%04d;AAA%03d;CARRO;N;05/12/2026 08:00;-;-;-;ACTIVO%n", i, i));
        }
        Files.writeString(folder.resolve("tickets.csv"), text);
        ParkingServiceImpl service = new ParkingServiceImpl(new TicketRepository(folder, new ErrorLogRepository(folder)),
                new ClosingRepository(folder));
        assertEquals(0, service.getFreeCarSpots());
    }
}
