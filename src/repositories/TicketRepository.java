package repositories;

import entities.Ticket;
import entities.TicketStatus;
import entities.Vehicle;
import entities.VehicleType;
import exceptions.InvalidDataException;
import exceptions.InvalidPlateException;
import utils.DateUtils;
import utils.PlateValidator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TicketRepository {

    // ENCABEZADO EXACTO DEL ARCHIVO
    public static final String HEADER = "ID;PLACA;TIPO;ELECTRICO;INGRESO;SALIDA;KWH;VALOR;ESTADO";
    private static final String FILE_NAME = "tickets.csv";
    private static final String EMPTY = "-";

    // PATRONES DE VALIDACION
    private static final Pattern ID_PATTERN = Pattern.compile("T-\\d{4,9}");
    private static final Pattern ID_START = Pattern.compile("^\\s*T-(\\d{1,9})");
    private static final Pattern KWH_PATTERN = Pattern.compile("\\d{1,2}\\.\\d");
    private static final Pattern MONEY_PATTERN = Pattern.compile("\\d{1,9}");

    // ATRIBUTOS PRIVADOS
    private final Path folder;
    private final Path file;
    private final Path sequenceFile;
    private final ErrorLogRepository errorLog;
    private final List<Ticket> tickets = new ArrayList<>();
    private int lastNumber = 0;
    private String warning = null;

    // CONSTRUCTOR
    public TicketRepository(Path folder, ErrorLogRepository errorLog) {
        this.folder = folder;
        this.file = folder.resolve(FILE_NAME);
        this.sequenceFile = folder.resolve("consecutivo.txt");
        this.errorLog = errorLog;
    }

    // CARGAR TODO AL ABRIR LA APP
    public void load() throws IOException {
        Files.createDirectories(folder);
        tickets.clear();
        warning = null;
        int storedNumber = readSequence();
        lastNumber = storedNumber;

        // SI NO EXISTE SE CREA CON ENCABEZADO
        if (!Files.exists(file)) {
            save();
            return;
        }

        String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        String[] lines = content.split("\\R", -1);
        int headerIndex = findHeaderIndex(lines);

        // ENCABEZADO DISTINTO: SE APARTA EL ARCHIVO
        if (headerIndex >= 0 && !cleanLine(lines[headerIndex], headerIndex).equals(HEADER)) {
            rememberNumbers(lines);
            moveInvalidFile();
            save();
            writeSequence();
            return;
        }

        // LEER CADA LINEA DE DATOS
        int discarded = 0;
        Set<String> knownIds = new HashSet<>();
        Set<String> activePlates = new HashSet<>();
        for (int i = headerIndex + 1; headerIndex >= 0 && i < lines.length; i++) {
            String line = lines[i];
            if (line.isBlank() || line.stripLeading().startsWith("#")) {
                continue;
            }
            try {
                Ticket ticket = parseLine(line);
                if (!knownIds.add(ticket.getId())) {
                    throw new InvalidDataException("el recibo " + ticket.getId() + " está repetido");
                }
                if (ticket.isActive() && !activePlates.add(ticket.getVehicle().getPlate())) {
                    throw new InvalidDataException("la placa " + ticket.getVehicle().getPlate() + " ya está adentro");
                }
                tickets.add(ticket);
                lastNumber = Math.max(lastNumber, numberOf(ticket.getId()));
            } catch (InvalidDataException e) {
                discarded++;
                errorLog.log(FILE_NAME, i + 1, e.getMessage());
                rememberNumber(line);
            }
        }

        // REESCRIBIR SI HUBO LINEAS DESCARTADAS
        if (discarded > 0 || headerIndex < 0) {
            save();
        }
        if (lastNumber != storedNumber) {
            writeSequence();
        }
    }

    // GUARDAR TODOS LOS RECIBOS
    public void save() throws IOException {
        Files.createDirectories(folder);
        StringBuilder text = new StringBuilder(HEADER).append(System.lineSeparator());
        for (Ticket ticket : tickets) {
            text.append(buildLine(ticket)).append(System.lineSeparator());
        }
        Path temp = folder.resolve(FILE_NAME + ".tmp");
        Files.writeString(temp, text, StandardCharsets.UTF_8);
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    // AGREGAR RECIBO NUEVO Y GUARDAR
    public void add(Ticket ticket) throws IOException {
        tickets.add(ticket);
        save();
    }

    // RESERVAR EL SIGUIENTE NUMERO DE RECIBO
    public String nextId() throws IOException {
        lastNumber++;
        writeSequence();
        return String.format(Locale.ROOT, "T-%04d", lastNumber);
    }

    // BUSCAR VEHICULO ADENTRO POR PLACA
    public Optional<Ticket> findActiveByPlate(String plate) {
        return tickets.stream()
                .filter(ticket -> ticket.isActive() && ticket.getVehicle().getPlate().equals(plate))
                .findFirst();
    }

    // LISTA DE SOLO LECTURA
    public List<Ticket> findAll() {
        return Collections.unmodifiableList(tickets);
    }

    // AVISO DE ARCHIVO APARTADO
    public String getWarning() {
        return warning;
    }

    // BUSCAR EL ENCABEZADO IGNORANDO COMENTARIOS
    private int findHeaderIndex(String[] lines) {
        for (int i = 0; i < lines.length; i++) {
            if (!lines[i].isBlank() && !lines[i].stripLeading().startsWith("#")) {
                return i;
            }
        }
        return -1;
    }

    // QUITAR MARCA BOM DEL INICIO
    private String cleanLine(String line, int index) {
        if (index == 0 && line.startsWith("﻿")) {
            return line.substring(1);
        }
        return line;
    }

    // RENOMBRAR ARCHIVO CON ENCABEZADO INVALIDO
    private void moveInvalidFile() throws IOException {
        String stamp = LocalDateTime.now().format(DateUtils.FILE_STAMP);
        Path target = folder.resolve("tickets_invalido_" + stamp + ".csv");
        int copy = 1;
        while (Files.exists(target)) {
            target = folder.resolve("tickets_invalido_" + stamp + "_" + copy++ + ".csv");
        }
        Files.move(file, target);
        warning = "El archivo tickets.csv tenía un encabezado distinto. Se guardó como "
                + target.getFileName() + " y se empezó con un archivo nuevo.";
    }

    // CONVERTIR UNA LINEA EN RECIBO
    private Ticket parseLine(String line) throws InvalidDataException {
        String[] fields = line.split(";", -1);
        if (fields.length != 9) {
            throw new InvalidDataException("se esperaban 9 campos y hay " + fields.length);
        }
        for (int i = 0; i < fields.length; i++) {
            fields[i] = fields[i].strip();
        }

        // RECIBO, TIPO Y PLACA
        if (!ID_PATTERN.matcher(fields[0]).matches()) {
            throw new InvalidDataException("el recibo '" + fields[0] + "' no es válido");
        }
        VehicleType type = VehicleType.fromFileName(fields[2]);
        if (type == null) {
            throw new InvalidDataException("el tipo '" + fields[2] + "' no existe");
        }
        String plate;
        try {
            plate = PlateValidator.validate(fields[1], type);
        } catch (InvalidPlateException e) {
            throw new InvalidDataException("la placa '" + fields[1] + "' no es válida para " + fields[2]);
        }

        // ELECTRICO, INGRESO Y ESTADO
        if (!fields[3].equals("S") && !fields[3].equals("N")) {
            throw new InvalidDataException("ELECTRICO debe ser S o N");
        }
        boolean electric = fields[3].equals("S");
        LocalDateTime entry = parseDate(fields[4], "INGRESO");
        TicketStatus status = TicketStatus.fromFileName(fields[8]);
        if (status == null) {
            throw new InvalidDataException("el estado '" + fields[8] + "' no existe");
        }
        Vehicle vehicle = Vehicle.create(type, plate, electric);

        // DATOS SEGUN EL ESTADO
        if (status == TicketStatus.ACTIVE) {
            if (!fields[5].equals(EMPTY) || !fields[6].equals(EMPTY) || !fields[7].equals(EMPTY)) {
                throw new InvalidDataException("un registro ACTIVO debe llevar - en SALIDA, KWH y VALOR");
            }
            return new Ticket(fields[0], vehicle, entry);
        }
        LocalDateTime exit = parseDate(fields[5], "SALIDA");
        if (exit.isBefore(entry)) {
            throw new InvalidDataException("la salida es anterior al ingreso");
        }
        if (status == TicketStatus.CANCELED) {
            if (!fields[6].equals("0.0") || !fields[7].equals("0")) {
                throw new InvalidDataException("un registro ANULADO debe tener KWH 0.0 y VALOR 0");
            }
            return new Ticket(fields[0], vehicle, entry, exit, 0.0, 0, status);
        }
        if (!KWH_PATTERN.matcher(fields[6]).matches()) {
            throw new InvalidDataException("KWH '" + fields[6] + "' no es válido");
        }
        double kwh = Double.parseDouble(fields[6]);
        if (kwh > 80) {
            throw new InvalidDataException("KWH no puede pasar de 80");
        }
        if (kwh > 0 && !electric) {
            throw new InvalidDataException("un vehículo no eléctrico no puede tener KWH");
        }
        if (!MONEY_PATTERN.matcher(fields[7]).matches()) {
            throw new InvalidDataException("VALOR '" + fields[7] + "' no es válido");
        }
        return new Ticket(fields[0], vehicle, entry, exit, kwh, Integer.parseInt(fields[7]), status);
    }

    // LEER UNA FECHA ESTRICTA
    private LocalDateTime parseDate(String text, String fieldName) throws InvalidDataException {
        try {
            return LocalDateTime.parse(text, DateUtils.DATE_TIME);
        } catch (java.time.format.DateTimeParseException e) {
            throw new InvalidDataException("la fecha de " + fieldName + " '" + text + "' no es válida");
        }
    }

    // CONVERTIR UN RECIBO EN LINEA
    public static String buildLine(Ticket ticket) {
        String exit = EMPTY;
        String kwh = EMPTY;
        String amount = EMPTY;
        if (!ticket.isActive()) {
            exit = DateUtils.format(ticket.getExitTime());
            kwh = String.format(Locale.US, "%.1f", ticket.getKwh());
            amount = String.valueOf(ticket.getAmount());
        }
        return String.join(";",
                ticket.getId(),
                ticket.getVehicle().getPlate(),
                ticket.getVehicle().getType().getFileName(),
                ticket.getVehicle().isElectric() ? "S" : "N",
                DateUtils.format(ticket.getEntryTime()),
                exit, kwh, amount,
                ticket.getStatus().getFileName());
    }

    // NUMERO DE UN RECIBO T-0001
    private int numberOf(String id) {
        return Integer.parseInt(id.substring(2));
    }

    // GUARDAR NUMEROS VISTOS EN LINEAS DAÑADAS
    private void rememberNumbers(String[] lines) {
        for (String line : lines) {
            rememberNumber(line);
        }
    }

    private void rememberNumber(String line) {
        Matcher matcher = ID_START.matcher(line);
        if (matcher.find()) {
            lastNumber = Math.max(lastNumber, Integer.parseInt(matcher.group(1)));
        }
    }

    // LEER EL ULTIMO CONSECUTIVO USADO
    private int readSequence() {
        try {
            if (Files.exists(sequenceFile)) {
                return Math.max(0, Integer.parseInt(Files.readString(sequenceFile, StandardCharsets.UTF_8).strip()));
            }
        } catch (IOException | NumberFormatException e) {
            // SI SE DAÑA SE RECONSTRUYE DESDE EL CSV
        }
        return 0;
    }

    // GUARDAR EL ULTIMO CONSECUTIVO USADO
    private void writeSequence() throws IOException {
        Files.createDirectories(folder);
        Files.writeString(sequenceFile, String.valueOf(lastNumber), StandardCharsets.UTF_8);
    }
}
