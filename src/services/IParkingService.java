package services;

import entities.Bill;
import entities.ClosingReport;
import entities.Summary;
import entities.Ticket;
import entities.VehicleType;
import exceptions.ParkingException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IParkingService {

    // CAPACIDAD DEL PARQUEADERO
    int CAR_SPOTS = 40;
    int MOTORCYCLE_SPOTS = 25;

    // REGISTRAR LA ENTRADA DE UN VEHICULO
    Ticket registerEntry(VehicleType type, String rawPlate, boolean electric, LocalDateTime entryTime)
            throws ParkingException;

    // CALCULAR LA CUENTA SIN COBRAR
    Bill calculateBill(String rawPlate, String kwhText, LocalDateTime exitTime) throws ParkingException;

    // COBRAR Y REGISTRAR LA SALIDA
    Bill registerExit(String rawPlate, String kwhText, LocalDateTime exitTime) throws ParkingException;

    // ANULAR UN REGISTRO HECHO POR ERROR
    void cancelEntry(String rawPlate, LocalDateTime cancelTime) throws ParkingException;

    // GENERAR EL CIERRE DE CAJA DE UN DIA
    ClosingReport generateClosing(LocalDate date) throws ParkingException;

    // CONSULTAS PARA LA PANTALLA
    List<Ticket> getActiveTickets();

    Optional<Ticket> findActive(String rawPlate);

    int getFreeCarSpots();

    int getFreeMotorcycleSpots();

    long getCollectedOn(LocalDate date);

    String getStartupWarning();

    // RESUMEN DE LO GANADO
    Summary getSummary(LocalDate today);
}
