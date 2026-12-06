package views;

import services.IParkingService;

public interface ServiceProvider {

    // ABRIR LOS DATOS REALES O LOS DE EJEMPLO
    IParkingService open(boolean demo) throws Exception;
}
