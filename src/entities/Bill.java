package entities;

// DETALLE DE LA CUENTA AL COBRAR
public record Bill(String ticketId,
                   String plate,
                   long minutes,
                   int fractions,
                   int nightFractions,
                   int parkingValue,
                   int discount,
                   int energyValue,
                   double kwh,
                   int total) {
}
