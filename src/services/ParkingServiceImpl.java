package services;

import entities.Bill;
import entities.ClosingReport;
import entities.Summary;
import entities.Ticket;
import entities.Vehicle;
import entities.VehicleType;
import exceptions.InvalidDataException;
import exceptions.InvalidEnergyException;
import exceptions.InvalidTimeException;
import exceptions.LotFullException;
import exceptions.ParkingException;
import exceptions.StorageException;
import exceptions.VehicleAlreadyInsideException;
import exceptions.VehicleNotInsideException;
import repositories.ClosingRepository;
import repositories.TicketRepository;
import utils.DateUtils;
import utils.PlateValidator;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public class ParkingServiceImpl implements IParkingService {

    // MAXIMO DE KWH POR CARGA
    private static final int MAX_KWH = 80;
    private static final Pattern KWH_PATTERN = Pattern.compile("\\d{1,2}(\\.\\d)?");

    // DEPENDENCIAS
    private final TicketRepository ticketRepository;
    private final ClosingRepository closingRepository;
    private final FareCalculator fareCalculator = new FareCalculator();

    // CONSTRUCTOR: CARGA LOS DATOS GUARDADOS
    public ParkingServiceImpl(TicketRepository ticketRepository, ClosingRepository closingRepository)
            throws StorageException {
        this.ticketRepository = ticketRepository;
        this.closingRepository = closingRepository;
        try {
            ticketRepository.load();
        } catch (IOException e) {
            throw new StorageException("No se pudieron leer los datos guardados: " + e.getMessage());
        }
    }

    // REGISTRAR ENTRADA
    @Override
    public Ticket registerEntry(VehicleType type, String rawPlate, boolean electric, LocalDateTime entryTime)
            throws ParkingException {
        if (type == null) {
            throw new InvalidDataException("Elija el tipo de vehículo.");
        }
        if (entryTime == null) {
            throw new InvalidTimeException("Escriba la fecha y hora de entrada.");
        }

        // VALIDAR PLACA Y DUPLICADOS
        String plate = PlateValidator.validate(rawPlate, type);
        if (ticketRepository.findActiveByPlate(plate).isPresent()) {
            throw new VehicleAlreadyInsideException("El vehículo " + plate + " ya está adentro.");
        }

        // REVISAR CUPOS DEL GRUPO
        if (type.usesMotorcycleSpot() && getFreeMotorcycleSpots() == 0) {
            throw new LotFullException("No hay puestos libres para motos.");
        }
        if (!type.usesMotorcycleSpot() && getFreeCarSpots() == 0) {
            throw new LotFullException("No hay puestos libres para carros.");
        }

        // CREAR Y GUARDAR EL RECIBO
        try {
            Ticket ticket = new Ticket(ticketRepository.nextId(), Vehicle.create(type, plate, electric), entryTime);
            ticketRepository.add(ticket);
            return ticket;
        } catch (IOException e) {
            throw new StorageException("No se pudo guardar la entrada: " + e.getMessage());
        }
    }

    // CALCULAR CUENTA SIN COBRAR
    @Override
    public Bill calculateBill(String rawPlate, String kwhText, LocalDateTime exitTime) throws ParkingException {
        Ticket ticket = findActiveOrThrow(rawPlate);
        if (exitTime == null) {
            throw new InvalidTimeException("Escriba la fecha y hora de salida.");
        }
        double kwh = parseKwh(kwhText, ticket.getVehicle().isElectric());
        return fareCalculator.calculate(ticket, exitTime, kwh);
    }

    // COBRAR Y CERRAR EL RECIBO
    @Override
    public Bill registerExit(String rawPlate, String kwhText, LocalDateTime exitTime) throws ParkingException {
        Bill bill = calculateBill(rawPlate, kwhText, exitTime);
        Ticket ticket = findActiveOrThrow(rawPlate);
        ticket.close(exitTime, bill.kwh(), bill.total());
        saveOrThrow();
        return bill;
    }

    // ANULAR REGISTRO
    @Override
    public void cancelEntry(String rawPlate, LocalDateTime cancelTime) throws ParkingException {
        Ticket ticket = findActiveOrThrow(rawPlate);
        if (cancelTime == null) {
            throw new InvalidTimeException("Escriba la fecha y hora de la anulación.");
        }
        if (cancelTime.isBefore(ticket.getEntryTime())) {
            throw new InvalidTimeException("La anulación no puede ser antes de la entrada ("
                    + DateUtils.format(ticket.getEntryTime()) + ").");
        }
        ticket.cancel(cancelTime);
        saveOrThrow();
    }

    // CIERRE DE CAJA POR DIA DE SALIDA
    @Override
    public ClosingReport generateClosing(LocalDate date) throws ParkingException {
        if (date == null) {
            throw new InvalidDataException("Elija la fecha del cierre.");
        }
        List<String> lines = new ArrayList<>();
        lines.add("CIERRE;" + date.format(DateUtils.DATE));

        // TOTALES POR TIPO DE VEHICULO
        int allCount = 0;
        long allValue = 0;
        for (VehicleType type : VehicleType.values()) {
            int count = 0;
            long value = 0;
            for (Ticket ticket : closedOn(date)) {
                if (ticket.getVehicle().getType() == type) {
                    count++;
                    value += ticket.getAmount();
                }
            }
            lines.add(type.getFileName() + ";" + count + ";" + value);
            allCount += count;
            allValue += value;
        }

        // ENERGIA ES SOLO INFORMATIVA
        int tenths = 0;
        for (Ticket ticket : closedOn(date)) {
            tenths += ticket.getKwhTenths();
        }
        long energyValue = (long) tenths * FareCalculator.KWH_PRICE / 10;
        lines.add("ENERGIA;" + (tenths / 10) + "." + (tenths % 10) + ";" + energyValue);
        lines.add("TOTAL;" + allCount + ";" + allValue);

        try {
            return new ClosingReport(closingRepository.write(date, lines), lines);
        } catch (IOException e) {
            throw new StorageException("No se pudo guardar el cierre de caja: " + e.getMessage());
        }
    }

    // VEHICULOS ADENTRO POR ORDEN DE ENTRADA
    @Override
    public List<Ticket> getActiveTickets() {
        List<Ticket> active = new ArrayList<>();
        for (Ticket ticket : ticketRepository.findAll()) {
            if (ticket.isActive()) {
                active.add(ticket);
            }
        }
        active.sort(Comparator.comparing(Ticket::getEntryTime).thenComparing(Ticket::getId));
        return active;
    }

    // BUSCAR VEHICULO ADENTRO
    @Override
    public Optional<Ticket> findActive(String rawPlate) {
        return ticketRepository.findActiveByPlate(PlateValidator.normalize(rawPlate));
    }

    // CUPOS LIBRES DE CARROS Y CAMIONETAS
    @Override
    public int getFreeCarSpots() {
        return Math.max(0, CAR_SPOTS - (int) getActiveTickets().stream()
                .filter(ticket -> !ticket.getVehicle().getType().usesMotorcycleSpot()).count());
    }

    // CUPOS LIBRES DE MOTOS
    @Override
    public int getFreeMotorcycleSpots() {
        return Math.max(0, MOTORCYCLE_SPOTS - (int) getActiveTickets().stream()
                .filter(ticket -> ticket.getVehicle().getType().usesMotorcycleSpot()).count());
    }

    // DINERO COBRADO EN UN DIA
    @Override
    public long getCollectedOn(LocalDate date) {
        return closedOn(date).stream().mapToLong(Ticket::getAmount).sum();
    }

    // AVISO AL ABRIR LA APLICACION
    @Override
    public String getStartupWarning() {
        return ticketRepository.getWarning();
    }

    // RESUMEN DE LO GANADO
    @Override
    public Summary getSummary(LocalDate today) {
        return new SummaryCalculator().calculate(ticketRepository.findAll(), today);
    }

    // RECIBOS CERRADOS EN UN DIA
    private List<Ticket> closedOn(LocalDate date) {
        List<Ticket> closed = new ArrayList<>();
        for (Ticket ticket : ticketRepository.findAll()) {
            if (ticket.isClosed() && ticket.getExitTime().toLocalDate().equals(date)) {
                closed.add(ticket);
            }
        }
        return closed;
    }

    // BUSCAR VEHICULO ADENTRO O AVISAR
    private Ticket findActiveOrThrow(String rawPlate) throws ParkingException {
        String plate = PlateValidator.normalize(rawPlate);
        if (plate.isEmpty()) {
            throw new InvalidDataException("Escriba la placa del vehículo.");
        }
        return ticketRepository.findActiveByPlate(plate)
                .orElseThrow(() -> new VehicleNotInsideException("La placa " + plate + " no está adentro del parqueadero."));
    }

    // LEER KWH CON PUNTO O COMA
    private double parseKwh(String text, boolean electric) throws InvalidEnergyException {
        String clean = text == null ? "" : text.strip().replace(',', '.');
        if (clean.isEmpty()) {
            return 0.0;
        }
        if (!KWH_PATTERN.matcher(clean).matches()) {
            throw new InvalidEnergyException("Los kWh deben ser un número con máximo un decimal, por ejemplo 12,5.");
        }
        double kwh = Double.parseDouble(clean);
        if (kwh > MAX_KWH) {
            throw new InvalidEnergyException("Nadie carga más de " + MAX_KWH + " kWh.");
        }
        if (kwh > 0 && !electric) {
            throw new InvalidEnergyException("Un vehículo que no es eléctrico no puede tener kWh.");
        }
        return Double.parseDouble(String.format(Locale.US, "%.1f", kwh));
    }

    // GUARDAR O AVISAR DEL ERROR
    private void saveOrThrow() throws StorageException {
        try {
            ticketRepository.save();
        } catch (IOException e) {
            throw new StorageException("No se pudo guardar el cambio: " + e.getMessage());
        }
    }
}
