package services;

import entities.Summary;
import entities.Ticket;
import entities.VehicleType;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class SummaryCalculator {

    // CALCULAR EL RESUMEN DE LO GANADO
    public Summary calculate(List<Ticket> tickets, LocalDate today) {
        long total = 0;
        int count = 0;
        long monthTotal = 0;
        long todayTotal = 0;
        Map<YearMonth, Long> byMonth = new TreeMap<>();
        Map<VehicleType, Long> byType = new EnumMap<>(VehicleType.class);
        for (VehicleType type : VehicleType.values()) {
            byType.put(type, 0L);
        }
        int[] entriesByHour = new int[24];
        long[] earnedByWeekday = new long[7];

        // SOLO CUENTAN LOS RECIBOS COBRADOS
        for (Ticket ticket : tickets) {
            if (!ticket.isClosed()) {
                continue;
            }
            LocalDate exitDay = ticket.getExitTime().toLocalDate();
            long amount = ticket.getAmount();
            total += amount;
            count++;
            if (YearMonth.from(exitDay).equals(YearMonth.from(today))) {
                monthTotal += amount;
            }
            if (exitDay.equals(today)) {
                todayTotal += amount;
            }
            byMonth.merge(YearMonth.from(exitDay), amount, Long::sum);
            byType.merge(ticket.getVehicle().getType(), amount, Long::sum);
            entriesByHour[ticket.getEntryTime().getHour()]++;
            earnedByWeekday[exitDay.getDayOfWeek().getValue() - 1] += amount;
        }
        long average = count == 0 ? 0 : Math.round((double) total / count);
        return new Summary(total, count, monthTotal, todayTotal, average, byMonth, byType, entriesByHour, earnedByWeekday);
    }
}
