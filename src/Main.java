import exceptions.ParkingException;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import repositories.ClosingRepository;
import repositories.ErrorLogRepository;
import repositories.TicketRepository;
import services.DemoDataGenerator;
import services.IParkingService;
import services.ParkingServiceImpl;
import views.MainView;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Random;

public class Main extends Application {

    // CARPETAS DE DATOS REALES Y DE EJEMPLO
    private static final Path DATA_FOLDER = Path.of("datos");
    private static final Path DEMO_FOLDER = Path.of("datos-demo");

    // INICIAR LA VENTANA
    @Override
    public void start(Stage stage) {
        // NINGUN ERROR CIERRA LA APLICACION
        Thread.setDefaultUncaughtExceptionHandler((thread, error) ->
                Platform.runLater(() -> showProblem("Ocurrió un problema inesperado: " + error.getMessage())));

        try {
            Scene scene = new Scene(new MainView(openService(DATA_FOLDER), this::openFor), 1280, 820);
            scene.getStylesheets().add(getClass().getResource("/views/parking.css").toExternalForm());
            stage.setTitle("Parqueadero del Cacique de Temu");
            stage.setMinWidth(1100);
            stage.setMinHeight(700);
            stage.setScene(scene);
            stage.show();
        } catch (ParkingException e) {
            showProblem(e.getMessage());
            Platform.exit();
        } catch (Exception e) {
            showProblem("No se pudo abrir el parqueadero: " + e.getMessage());
            Platform.exit();
        }
    }

    // ABRIR DATOS REALES O DE EJEMPLO
    private IParkingService openFor(boolean demo) throws Exception {
        if (!demo) {
            return openService(DATA_FOLDER);
        }
        if (!Files.exists(DEMO_FOLDER.resolve("tickets.csv"))) {
            new DemoDataGenerator().generate(DEMO_FOLDER, LocalDate.now().minusDays(1), 10, new Random());
        }
        return openService(DEMO_FOLDER);
    }

    // CREAR EL SERVICIO DE UNA CARPETA
    private IParkingService openService(Path folder) throws ParkingException {
        return new ParkingServiceImpl(new TicketRepository(folder, new ErrorLogRepository(folder)),
                new ClosingRepository(folder));
    }

    // VENTANA DE PROBLEMA GENERAL
    private void showProblem(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle("Parqueadero del Cacique de Temu");
        alert.setHeaderText("¡Eche, qué vaina! Algo salió mal");
        alert.show();
    }

    // PUNTO DE ENTRADA
    public static void main(String[] args) {
        launch(args);
    }
}
