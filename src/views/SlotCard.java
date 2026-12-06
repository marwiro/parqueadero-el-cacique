package views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class SlotCard extends VBox {

    // MEDIDAS DE LA TARJETA
    private static final double WIDTH = 98;
    private static final double HEIGHT = 116;

    // CONSTRUCTOR: TARJETA DE PRODUCTO LIBRE U OCUPADA
    public SlotCard(int number, String plate, boolean selected, boolean motorcycle, int price, String info) {
        super(4);
        boolean free = plate == null;

        // ZONA DE IMAGEN CON NUMERO E INSIGNIA
        StackPane image = new StackPane();
        image.getStyleClass().add(free ? "slot-image-free" : "slot-image-taken");
        image.setMinHeight(54);
        image.setPrefHeight(54);
        Label numberLabel = new Label("#" + number);
        numberLabel.getStyleClass().add("slot-number");
        StackPane.setAlignment(numberLabel, Pos.TOP_LEFT);
        StackPane.setMargin(numberLabel, new Insets(3, 0, 0, 5));
        Label center = new Label(free ? (motorcycle ? "🏍" : "🚗") : plate);
        center.getStyleClass().add(free ? "slot-icon" : "slot-plate");
        if (!free) {
            StackPane.setMargin(center, new Insets(0, 0, 14, 0));
        }
        Label badge = new Label(free ? "10 MIN GRATIS" : "AGOTADO");
        badge.getStyleClass().add(free ? "badge-gold" : "slot-badge-taken");
        StackPane.setAlignment(badge, Pos.BOTTOM_LEFT);
        StackPane.setMargin(badge, new Insets(0, 0, 4, 4));
        image.getChildren().addAll(center, numberLabel, badge);

        // PRECIO Y BOTON RAPIDO, O DATOS DE QUIEN ESTA ADENTRO
        VBox details = new VBox(1);
        details.setPadding(new Insets(0, 6, 4, 6));
        if (free) {
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label quickAdd = new Label("+");
            quickAdd.getStyleClass().add("quick-add");
            HBox priceRow = new HBox(new PriceTag(price, 0, false), spacer, quickAdd);
            priceRow.setAlignment(Pos.CENTER_LEFT);
            Label proof = new Label("/15 min · ⭐ 4,9");
            proof.getStyleClass().add("slot-proof");
            details.getChildren().addAll(priceRow, proof);
        } else {
            Label since = new Label(info);
            since.getStyleClass().add("slot-proof");
            Label hot = new Label("🔥 Adentro ahora");
            hot.getStyleClass().add("slot-proof-hot");
            details.getChildren().addAll(since, hot);
        }

        getChildren().addAll(image, details);
        getStyleClass().add("slot-card");
        getStyleClass().add(free ? "slot-free" : "slot-taken");
        if (selected) {
            getStyleClass().add("slot-selected");
        }
        setCursor(Cursor.HAND);
        setMinSize(WIDTH, HEIGHT);
        setPrefSize(WIDTH, HEIGHT);
        setMaxSize(WIDTH, HEIGHT);
    }
}
