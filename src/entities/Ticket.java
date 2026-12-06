package entities;

import java.time.LocalDateTime;

public class Ticket {

    // ATRIBUTOS PRIVADOS
    private final String id;
    private final Vehicle vehicle;
    private final LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private double kwh;
    private int amount;
    private TicketStatus status;

    // CONSTRUCTOR PARA UNA ENTRADA NUEVA
    public Ticket(String id, Vehicle vehicle, LocalDateTime entryTime) {
        this(id, vehicle, entryTime, null, 0.0, 0, TicketStatus.ACTIVE);
    }

    // CONSTRUCTOR COMPLETO PARA EL ARCHIVO
    public Ticket(String id, Vehicle vehicle, LocalDateTime entryTime, LocalDateTime exitTime,
                  double kwh, int amount, TicketStatus status) {
        this.id = id;
        this.vehicle = vehicle;
        this.entryTime = entryTime;
        this.exitTime = exitTime;
        this.kwh = kwh;
        this.amount = amount;
        this.status = status;
    }

    // CERRAR EL RECIBO AL COBRAR
    public void close(LocalDateTime exitTime, double kwh, int amount) {
        this.exitTime = exitTime;
        this.kwh = kwh;
        this.amount = amount;
        this.status = TicketStatus.CLOSED;
    }

    // ANULAR: NO SE COBRA NADA
    public void cancel(LocalDateTime cancelTime) {
        this.exitTime = cancelTime;
        this.kwh = 0.0;
        this.amount = 0;
        this.status = TicketStatus.CANCELED;
    }

    // KWH EN DECIMAS PARA NO PERDER PRECISION
    public int getKwhTenths() {
        return (int) Math.round(kwh * 10);
    }

    // CONSULTAS DE ESTADO
    public boolean isActive() {
        return status == TicketStatus.ACTIVE;
    }

    public boolean isClosed() {
        return status == TicketStatus.CLOSED;
    }

    // GETTERS
    public String getId() {
        return id;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public LocalDateTime getEntryTime() {
        return entryTime;
    }

    public LocalDateTime getExitTime() {
        return exitTime;
    }

    public double getKwh() {
        return kwh;
    }

    public int getAmount() {
        return amount;
    }

    public TicketStatus getStatus() {
        return status;
    }
}
