package views;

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
    public DiscNode(int number, String plate) {
        Circle disc = new Circle(RADIUS);
        getChildren().add(disc);

        if (plate == null) {
            // DISCO LIBRE Y BRILLANTE
            disc.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web("#f6e08a")), new Stop(0.4, Color.web("#d4a62a")),
                    new Stop(0.65, Color.web("#fff3c4")), new Stop(1, Color.web("#b8860b"))));
            disc.setEffect(new DropShadow(10, Color.web("#d4a62a", 0.55)));
            Circle label = new Circle(12, Color.web("#0b0b0d", 0.85));
            Text numberText = new Text(String.valueOf(number));
            numberText.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
            numberText.setFill(Color.web("#f6e08a"));
            getChildren().addAll(label, numberText);
        } else {
            // DISCO OCUPADO CON SURCOS
            disc.setFill(Color.web("#121214"));
            disc.setStroke(Color.web("#b3202a"));
            disc.setStrokeWidth(1.5);
            getChildren().add(groove(22));
            getChildren().add(groove(19));
            getChildren().add(new Circle(16, new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web("#d0303b")), new Stop(1, Color.web("#7d1119")))));
            Text plateText = new Text(plate);
            plateText.setFont(Font.font("Segoe UI", FontWeight.BOLD, 8));
            plateText.setFill(Color.web("#fbf3da"));
            getChildren().add(plateText);
        }
        setMinSize(RADIUS * 2, RADIUS * 2);
        setMaxSize(RADIUS * 2, RADIUS * 2);
    }

    // SURCO DECORATIVO DEL VINILO
    private Circle groove(double radius) {
        Circle ring = new Circle(radius, Color.TRANSPARENT);
        ring.setStroke(Color.web("#2c2c31"));
        ring.setStrokeWidth(1);
        return ring;
    }
}
