package views;

import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class SlotCard extends StackPane {

    // MEDIDAS DE LA TARJETA
    private static final double WIDTH = 78;
    private static final double HEIGHT = 66;

    // CONSTRUCTOR: LIBRE DICE DISPONIBLE, OCUPADO MUESTRA PLACA
    public SlotCard(int number, String plate, boolean selected) {
        Label numberLabel = new Label("#" + number);
        numberLabel.getStyleClass().add("slot-number");

        // CONTENIDO SEGUN EL ESTADO
        Label main = new Label(plate == null ? "LIBRE" : plate);
        main.getStyleClass().add(plate == null ? "slot-free-text" : "slot-plate");
        Label badge = new Label(plate == null ? "Disponible" : "AGOTADO");
        badge.getStyleClass().add(plate == null ? "slot-badge-free" : "slot-badge-taken");

        VBox box = new VBox(2, numberLabel, main, badge);
        box.setAlignment(Pos.CENTER);
        getChildren().add(box);
        getStyleClass().add("slot-card");
        getStyleClass().add(plate == null ? "slot-free" : "slot-taken");
        if (selected) {
            getStyleClass().add("slot-selected");
        }
        setCursor(Cursor.HAND);
        setMinSize(WIDTH, HEIGHT);
        setPrefSize(WIDTH, HEIGHT);
        setMaxSize(WIDTH, HEIGHT);
    }
}
