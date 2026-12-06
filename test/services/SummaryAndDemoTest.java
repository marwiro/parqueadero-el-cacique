package services;

import entities.Summary;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SummaryAndDemoTest {

    // RESUMEN CON RECIBOS CONOCIDOS
    @Test
    void summaryAddsOnlyClosedTickets() {
        LocalDateTime entry = LocalDateTime.of(2026, 12, 5, 8, 0);
        Ticket closed = new Ticket("T-0001", Vehicle.create(VehicleType.CAR, "ABC123", false), entry);
        closed.close(entry.plusHours(2), 0.0, 8400);
        Ticket moto = new Ticket("T-0002", Vehicle.create(VehicleType.MOTORCYCLE, "ABC12D", false), entry);
        moto.close(entry.plusHours(1), 0.0, 1800);
        Ticket canceled = new Ticket("T-0003", Vehicle.create(VehicleType.CAR, "DEF456", false), entry);
        canceled.cancel(entry.plusMinutes(3));
        Ticket active = new Ticket("T-0004", Vehicle.create(VehicleType.CAR, "GHI789", false), entry);

        Summary summary = new SummaryCalculator().calculate(List.of(closed, moto, canceled, active), LocalDate.of(2026, 12, 5));
        assertEquals(10200, summary.totalEarned());
        assertEquals(2, summary.ticketCount());
        assertEquals(10200, summary.todayEarned());
        assertEquals(5100, summary.averageTicket());
        assertEquals(8400, summary.earnedByType().get(VehicleType.CAR));
        assertEquals(2, summary.entriesByHour()[8]);
        assertEquals(10200, summary.earnedByMonth().get(YearMonth.of(2026, 12)));
    }

    // DEMO DE DIEZ MESES QUE EL SERVICIO PUEDE LEER
    @Test
    void demoDataLoadsWithoutDamagedLines(@TempDir Path folder) throws Exception {
        LocalDateTime now = LocalDateTime.of(2026, 12, 5, 15, 30);
        int created = new DemoDataGenerator().generate(folder, now, 10, new Random(7));
        assertTrue(created > 10000);

        IParkingService service = new ParkingServiceImpl(new TicketRepository(folder, new ErrorLogRepository(folder)),
                new ClosingRepository(folder));
        Summary summary = service.getSummary(LocalDate.of(2026, 12, 5));
        assertTrue(summary.earnedByMonth().size() >= 10);
        assertTrue(summary.totalEarned() > 0);
        assertFalse(service.getActiveTickets().isEmpty());
        assertTrue(service.getFreeCarSpots() >= 0 && service.getFreeMotorcycleSpots() >= 0);
        assertTrue(summary.todayEarned() > 0);
        assertFalse(Files.exists(folder.resolve("errores.log")));
    }
}
