package entities;

import java.time.YearMonth;
import java.util.Map;

public record Summary(long totalEarned, int ticketCount, long monthEarned, long todayEarned, long averageTicket,
                      Map<YearMonth, Long> earnedByMonth, Map<VehicleType, Long> earnedByType,
                      int[] entriesByHour, long[] earnedByWeekday) {
}
