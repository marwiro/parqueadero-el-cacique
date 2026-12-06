import exceptions.ParkingException;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import repositories.ClosingRepository;
import repositories.ErrorLogRepository;
import repositories.TicketRepository;
import services.IParkingService;
import services.ParkingServiceImpl;
import views.MainView;

import java.nio.file.Path;

public class Main extends Application {

    // CARPETA DE DATOS
    private static final Path DATA_FOLDER = Path.of("datos");

    // INICIAR LA VENTANA
    @Override
    public void start(Stage stage) {
        // NINGUN ERROR CIERRA LA APLICACION
        Thread.setDefaultUncaughtExceptionHandler((thread, error) ->
                Platform.runLater(() -> showProblem("Ocurrió un problema inesperado: " + error.getMessage())));

        try {
            IParkingService service = new ParkingServiceImpl(
                    new TicketRepository(DATA_FOLDER, new ErrorLogRepository(DATA_FOLDER)),
                    new ClosingRepository(DATA_FOLDER));
            Scene scene = new Scene(new MainView(service), 1280, 800);
            scene.getStylesheets().add(getClass().getResource("/views/parking.css").toExternalForm());
            stage.setTitle("Parqueadero El Cacique");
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

    // VENTANA DE PROBLEMA GENERAL
    private void showProblem(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle("Parqueadero El Cacique");
        alert.setHeaderText("¡Eche, qué vaina! Algo salió mal");
        alert.show();
    }

    // PUNTO DE ENTRADA
    public static void main(String[] args) {
        launch(args);
    }
}
