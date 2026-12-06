package services;

import entities.Bill;
import entities.ClosingReport;
import entities.Ticket;
import entities.VehicleType;
import exceptions.InvalidEnergyException;
import exceptions.InvalidPlateException;
import exceptions.LotFullException;
import exceptions.VehicleAlreadyInsideException;
import exceptions.VehicleNotInsideException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repositories.ClosingRepository;
import repositories.ErrorLogRepository;
import repositories.TicketRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParkingServiceTest {

    // CARPETA TEMPORAL DE PRUEBA
    @TempDir
    Path folder;
    private IParkingService service;

    private LocalDateTime at(int hour, int minute) {
        return LocalDateTime.of(2026, 12, 5, hour, minute);
    }

    // CREAR SERVICIO NUEVO
    private IParkingService newService() throws Exception {
        return new ParkingServiceImpl(new TicketRepository(folder, new ErrorLogRepository(folder)),
                new ClosingRepository(folder));
    }

    @BeforeEach
    void setUp() throws Exception {
        service = newService();
    }

    // PLACAS
    @Test
    void platesWithDashAndSpacesAreTheSame() throws Exception {
        service.registerEntry(VehicleType.CAR, "abc-123", false, at(8, 0));
        assertThrows(VehicleAlreadyInsideException.class,
                () -> service.registerEntry(VehicleType.CAR, "ABC 123", false, at(8, 5)));
    }

    @Test
    void invalidPlatesAreRejected() {
        assertThrows(InvalidPlateException.class, () -> service.registerEntry(VehicleType.CAR, "ABC12D", false, at(8, 0)));
        assertThrows(InvalidPlateException.class, () -> service.registerEntry(VehicleType.MOTORCYCLE, "ABC123", false, at(8, 0)));
        assertThrows(InvalidPlateException.class, () -> service.registerEntry(VehicleType.CAR, "ÑAB123", false, at(8, 0)));
    }

    // CUPOS
    @Test
    void motorcycleSpotsRunOut() throws Exception {
        for (int i = 0; i < IParkingService.MOTORCYCLE_SPOTS; i++) {
            service.registerEntry(VehicleType.MOTORCYCLE, String.format("AAA%02dA", i), false, at(8, 0));
        }
        assertEquals(0, service.getFreeMotorcycleSpots());
        assertThrows(LotFullException.class, () -> service.registerEntry(VehicleType.MOTORCYCLE, "ZZZ99Z", false, at(8, 0)));
        assertEquals(IParkingService.CAR_SPOTS, service.getFreeCarSpots());
    }

    // SALIDAS
    @Test
    void exitOfUnknownPlateWarns() {
        assertThrows(VehicleNotInsideException.class, () -> service.registerExit("QQQ111", "", at(9, 0)));
    }

    @Test
    void nonElectricCannotHaveKwh() throws Exception {
        service.registerEntry(VehicleType.CAR, "ABC123", false, at(8, 0));
        assertThrows(InvalidEnergyException.class, () -> service.registerExit("ABC123", "5", at(9, 0)));
    }

    @Test
    void kwhAcceptsCommaAndRejectsTooMuch() throws Exception {
        service.registerEntry(VehicleType.CAR, "ELE123", true, at(10, 0));
        assertThrows(InvalidEnergyException.class, () -> service.calculateBill("ELE123", "80,5", at(12, 15)));
        Bill bill = service.registerExit("ELE123", "12,5", at(12, 15));
        assertEquals(16650, bill.total());
    }

    // ANULACION
    @Test
    void cancelFreesSpotAndChargesNothing() throws Exception {
        service.registerEntry(VehicleType.PICKUP, "JKL456", false, at(8, 0));
        service.cancelEntry("JKL456", at(8, 5));
        assertEquals(IParkingService.CAR_SPOTS, service.getFreeCarSpots());
        assertEquals(0, service.getCollectedOn(LocalDate.of(2026, 12, 5)));
        assertTrue(Files.readString(folder.resolve("tickets.csv")).contains("T-0001;JKL456;CAMIONETA;N;05/12/2026 08:00;05/12/2026 08:05;0.0;0;ANULADO"));
    }

    // CONSECUTIVO Y PERSISTENCIA
    @Test
    void idsNeverRepeatAndDataSurvivesRestart() throws Exception {
        Ticket first = service.registerEntry(VehicleType.CAR, "ABC123", false, at(8, 0));
        service.cancelEntry("ABC123", at(8, 1));
        Ticket second = service.registerEntry(VehicleType.MOTORCYCLE, "XYZ12D", true, at(8, 2));
        assertEquals("T-0001", first.getId());
        assertEquals("T-0002", second.getId());

        IParkingService reopened = newService();
        assertEquals(1, reopened.getActiveTickets().size());
        assertTrue(reopened.getActiveTickets().get(0).getVehicle().isElectric());
        assertEquals("T-0003", reopened.registerEntry(VehicleType.CAR, "DEF456", false, at(9, 0)).getId());
    }

    // ARCHIVO CON LINEAS DAÑADAS
    @Test
    void damagedLinesAreSkippedAndLoggedWithRealLineNumber() throws Exception {
        String content = "# comentario\n\n" + TicketRepository.HEADER + "\n"
                + "T-0001;ABC123;CARRO;N;04/12/2026 07:30;04/12/2026 09:10;0.0;8400;CERRADO\n"
                + "esto esta danado\n"
                + "# otro comentario\n"
                + "T-0007;XYZ12D;MOTO;S;04/12/2026 23:00;-;-;-;ACTIVO\n";
        Files.writeString(folder.resolve("tickets.csv"), content);

        IParkingService loaded = newService();
        assertEquals(1, loaded.getActiveTickets().size());
        assertEquals(8400, loaded.getCollectedOn(LocalDate.of(2026, 12, 4)));
        assertTrue(Files.readString(folder.resolve("errores.log")).contains("tickets.csv línea 5:"));
        assertEquals("T-0008", loaded.registerEntry(VehicleType.CAR, "DEF456", false, at(9, 0)).getId());
    }

    @Test
    void wrongHeaderMovesTheFileAside() throws Exception {
        Files.writeString(folder.resolve("tickets.csv"), "ID;PLACA\nT-0001;ABC123\n");
        IParkingService loaded = newService();
        assertTrue(loaded.getStartupWarning().contains("tickets_invalido_"));
        try (Stream<Path> files = Files.list(folder)) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString().startsWith("tickets_invalido_")));
        }
        assertEquals("T-0002", loaded.registerEntry(VehicleType.CAR, "DEF456", false, at(9, 0)).getId());
    }

    // CIERRE DE CAJA
    @Test
    void closingGroupsByTypeAndUsesExitDay() throws Exception {
        service.registerEntry(VehicleType.CAR, "ABC123", false, at(7, 30));
        service.registerExit("ABC123", "", at(9, 10));
        service.registerEntry(VehicleType.CAR, "ELE123", true, at(10, 0));
        service.registerExit("ELE123", "12.5", at(12, 15));
        service.registerEntry(VehicleType.MOTORCYCLE, "MOT12A", false, at(8, 0));
        service.cancelEntry("MOT12A", at(8, 3));

        ClosingReport report = service.generateClosing(LocalDate.of(2026, 12, 5));
        assertEquals(List.of("CIERRE;05/12/2026", "CARRO;2;25050", "CAMIONETA;0;0", "MOTO;0;0",
                "ENERGIA;12.5;11250", "TOTAL;2;25050"), report.lines());
        assertTrue(Files.exists(folder.resolve("cierre_2026-12-05.txt")));

        ClosingReport empty = service.generateClosing(LocalDate.of(2026, 12, 6));
        assertEquals("TOTAL;0;0", empty.lines().get(empty.lines().size() - 1));
    }
}
