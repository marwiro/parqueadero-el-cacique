package services;

import entities.Bill;
import entities.Ticket;
import entities.Vehicle;
import entities.VehicleType;
import exceptions.InvalidTimeException;
import repositories.TicketRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;

public class DemoDataGenerator {

    // LLEGADAS POR HORA: SUBE DESDE LAS 6 Y PICO A LAS 8-10
    private static final double[] HOUR_WEIGHTS = {0.3, 0.2, 0.1, 0.1, 0.2, 1, 3, 7, 10, 10, 7, 6,
            7, 7, 5, 5, 5, 6, 6, 4, 3, 2, 1.2, 0.6};

    // MOVIMIENTO POR DIA, LUNES A DOMINGO
    private static final double[] WEEKDAY_SHARE = {14, 16.3, 14.5, 15, 16.1, 14.5, 9.6};

    // MEZCLA DE VEHICULOS SEGUN EL PARQUE AUTOMOTOR
    private static final double MOTORCYCLE_SHARE = 0.58;
    private static final double CAR_SHARE = 0.26;
    private static final int BASE_PER_DAY = 105;

    // CALCULADORA DE COBRO REAL
    private final FareCalculator fareCalculator = new FareCalculator();

    // CREAR LOS ARCHIVOS DE EJEMPLO
    public int generate(Path folder, LocalDateTime now, int months, Random random) throws IOException {
        LocalDate lastDay = now.toLocalDate();
        LocalDate firstDay = lastDay.minusMonths(months).plusDays(1);
        List<String> carPool = plates(random, 500, false);
        List<String> pickupPool = plates(random, 200, false);
        List<String> motorcyclePool = plates(random, 500, true);
        PriorityQueue<LocalDateTime> carExits = new PriorityQueue<>();
        PriorityQueue<LocalDateTime> motorcycleExits = new PriorityQueue<>();
        Map<String, LocalDateTime> lastExit = new HashMap<>();
        StringBuilder text = new StringBuilder(TicketRepository.HEADER).append(System.lineSeparator());
        int number = 0;

        for (LocalDate day = firstDay; !day.isAfter(lastDay); day = day.plusDays(1)) {
            // CUANTOS VEHICULOS LLEGAN ESE DIA
            double dayFactor = WEEKDAY_SHARE[day.getDayOfWeek().getValue() - 1] / (100.0 / 7);
            int entries = (int) Math.round(BASE_PER_DAY * dayFactor * monthFactor(day.getMonthValue())
                    * (0.85 + random.nextDouble() * 0.3));
            List<LocalDateTime> times = new ArrayList<>();
            for (int i = 0; i < entries; i++) {
                times.add(day.atTime(pickHour(random), random.nextInt(60)));
            }
            Collections.sort(times);

            // CADA LLEGADA RESPETA CUPOS Y PLACAS ADENTRO
            for (LocalDateTime entry : times) {
                // NADIE LLEGA EN EL FUTURO
                if (entry.isAfter(now)) {
                    continue;
                }
                VehicleType type = pickType(random);
                boolean motorcycle = type.usesMotorcycleSpot();
                PriorityQueue<LocalDateTime> exits = motorcycle ? motorcycleExits : carExits;
                while (!exits.isEmpty() && !exits.peek().isAfter(entry)) {
                    exits.poll();
                }
                int capacity = motorcycle ? IParkingService.MOTORCYCLE_SPOTS : IParkingService.CAR_SPOTS;
                if (exits.size() >= capacity) {
                    continue;
                }
                String plate = pickPlate(random, type, carPool, pickupPool, motorcyclePool);
                LocalDateTime previous = lastExit.get(plate);
                if (previous != null && previous.isAfter(entry)) {
                    continue;
                }

                // CREAR EL RECIBO COBRADO O ANULADO
                boolean electric = type != VehicleType.PICKUP && random.nextDouble() < (motorcycle ? 0.03 : 0.025);
                double kwh = electric ? Math.round((5 + random.nextDouble() * 25) * 10) / 10.0 : 0.0;
                Ticket ticket = new Ticket(String.format("T-%04d", ++number), Vehicle.create(type, plate, electric), entry);
                LocalDateTime exit = entry.plusMinutes(pickStayMinutes(random, entry.getHour()));
                LocalDateTime cancelTime = entry.plusMinutes(2 + random.nextInt(7));
                if (random.nextDouble() < 0.01 && !cancelTime.isAfter(now)) {
                    // REGISTRO ANULADO
                    exit = cancelTime;
                    ticket.cancel(exit);
                } else if (!exit.isAfter(now)) {
                    // YA SALIO Y PAGO
                    try {
                        Bill bill = fareCalculator.calculate(ticket, exit, kwh);
                        ticket.close(exit, bill.kwh(), bill.total());
                    } catch (InvalidTimeException e) {
                        throw new IllegalStateException(e.getMessage());
                    }
                }
                // SI SALE DESPUES DE AHORA SIGUE ADENTRO
                exits.add(exit);
                lastExit.put(plate, exit);
                text.append(TicketRepository.buildLine(ticket)).append(System.lineSeparator());
            }
        }

        // GUARDAR EL CSV Y EL CONSECUTIVO
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("tickets.csv"), text, StandardCharsets.UTF_8);
        Files.writeString(folder.resolve("consecutivo.txt"), String.valueOf(number), StandardCharsets.UTF_8);
        return number;
    }

    // MESES CON MAS MOVIMIENTO: FESTIVAL, VACACIONES Y DICIEMBRE
    private double monthFactor(int month) {
        return switch (month) {
            case 1 -> 0.9;
            case 4 -> 1.15;
            case 6, 7 -> 1.05;
            case 12 -> 1.2;
            default -> 1.0;
        };
    }

    // HORA DE LLEGADA SEGUN LOS PESOS
    private int pickHour(Random random) {
        double total = 0;
        for (double weight : HOUR_WEIGHTS) {
            total += weight;
        }
        double target = random.nextDouble() * total;
        for (int hour = 0; hour < HOUR_WEIGHTS.length; hour++) {
            target -= HOUR_WEIGHTS[hour];
            if (target <= 0) {
                return hour;
            }
        }
        return 23;
    }

    // TIPO DE VEHICULO SEGUN LA MEZCLA
    private VehicleType pickType(Random random) {
        double value = random.nextDouble();
        if (value < MOTORCYCLE_SHARE) {
            return VehicleType.MOTORCYCLE;
        }
        return value < MOTORCYCLE_SHARE + CAR_SHARE ? VehicleType.CAR : VehicleType.PICKUP;
    }

    // TIEMPO ADENTRO: CORTO, MEDIO O TODO EL DIA
    private int pickStayMinutes(Random random, int entryHour) {
        double value = random.nextDouble();
        if (entryHour >= 17) {
            value *= 0.8;
        }
        if (value < 0.08) {
            return 3 + random.nextInt(8);
        }
        if (value < 0.50) {
            return 15 + random.nextInt(76);
        }
        if (value < 0.80) {
            return 90 + random.nextInt(151);
        }
        if (value < 0.95) {
            return 240 + random.nextInt(301);
        }
        return 540 + random.nextInt(301);
    }

    // PLACA HABITUAL O NUEVA
    private String pickPlate(Random random, VehicleType type, List<String> cars, List<String> pickups, List<String> motorcycles) {
        if (random.nextDouble() < 0.6) {
            List<String> pool = type == VehicleType.MOTORCYCLE ? motorcycles : type == VehicleType.CAR ? cars : pickups;
            return pool.get(random.nextInt(pool.size()));
        }
        return randomPlate(random, type == VehicleType.MOTORCYCLE);
    }

    // LISTA DE PLACAS HABITUALES
    private List<String> plates(Random random, int count, boolean motorcycle) {
        List<String> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(randomPlate(random, motorcycle));
        }
        return list;
    }

    // PLACA AL AZAR: ABC123 O ABC12D
    private String randomPlate(Random random, boolean motorcycle) {
        StringBuilder plate = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            plate.append((char) ('A' + random.nextInt(26)));
        }
        if (motorcycle) {
            plate.append(random.nextInt(10)).append(random.nextInt(10)).append((char) ('A' + random.nextInt(26)));
        } else {
            plate.append(random.nextInt(10)).append(random.nextInt(10)).append(random.nextInt(10));
        }
        return plate.toString();
    }
}
