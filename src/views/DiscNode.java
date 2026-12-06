package views;

import javafx.scene.Cursor;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

public class DiscNode extends StackPane {

    // MEDIDAS DEL DISCO
    private static final double RADIUS = 27;

    // CONSTRUCTOR: LIBRE BRILLA, OCUPADO MUESTRA PLACA
    public DiscNode(int number, String plate, boolean selected) {
        Circle disc = new Circle(RADIUS);
        getChildren().add(disc);

        if (plate == null) {
            // DISCO LIBRE NARANJA Y BRILLANTE
            disc.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web("#FFB074")), new Stop(0.4, Color.web("#FB7701")),
                    new Stop(0.65, Color.web("#FFD2A8")), new Stop(1, Color.web("#E65F00"))));
            disc.setEffect(new DropShadow(8, Color.web("#FB7701", 0.45)));
            Circle label = new Circle(12, Color.WHITE);
            Text numberText = new Text(String.valueOf(number));
            numberText.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
            numberText.setFill(Color.web("#FB7701"));
            getChildren().addAll(label, numberText);
        } else {
            // DISCO OCUPADO OSCURO CON PLACA
            disc.setFill(Color.web("#2B2B2B"));
            disc.setStroke(Color.web("#FA3E3E"));
            disc.setStrokeWidth(1.5);
            getChildren().add(groove(22));
            getChildren().add(groove(19));
            getChildren().add(new Circle(16, new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web("#FF5A5A")), new Stop(1, Color.web("#D42B2B")))));
            Text plateText = new Text(plate);
            plateText.setFont(Font.font("Segoe UI", FontWeight.BOLD, 8));
            plateText.setFill(Color.WHITE);
            getChildren().add(plateText);

            // RESALTAR EL DISCO ELEGIDO
            if (selected) {
                disc.setStroke(Color.web("#FB7701"));
                disc.setStrokeWidth(4);
                disc.setEffect(new DropShadow(16, Color.web("#FB7701")));
            }
        }

        // CRECE AL PASAR EL MOUSE
        setCursor(Cursor.HAND);
        setOnMouseEntered(event -> {
            setScaleX(1.1);
            setScaleY(1.1);
        });
        setOnMouseExited(event -> {
            setScaleX(1);
            setScaleY(1);
        });
        setMinSize(RADIUS * 2, RADIUS * 2);
        setMaxSize(RADIUS * 2, RADIUS * 2);
    }

    // SURCO DECORATIVO DEL DISCO
    private Circle groove(double radius) {
        Circle ring = new Circle(radius, Color.TRANSPARENT);
        ring.setStroke(Color.web("#444444"));
        ring.setStrokeWidth(1);
        return ring;
    }
}
