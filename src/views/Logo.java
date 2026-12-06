package views;

import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

public class Logo extends Pane {

    // CONSTRUCTOR: BOLSA DE COMPRAS CON UNA P
    public Logo() {
        setMinSize(52, 52);
        setPrefSize(52, 52);
        setMaxSize(52, 52);

        // CUADRO BLANCO REDONDEADO
        Rectangle tile = new Rectangle(0, 0, 52, 52);
        tile.setArcWidth(16);
        tile.setArcHeight(16);
        tile.setFill(Color.WHITE);

        // ASA Y CUERPO NARANJA DE LA BOLSA
        Arc handle = new Arc(26, 19, 7, 8, 0, 180);
        handle.setType(ArcType.OPEN);
        handle.setFill(Color.TRANSPARENT);
        handle.setStroke(Color.web("#FB7701"));
        handle.setStrokeWidth(3);
        Rectangle bag = new Rectangle(11, 19, 30, 26);
        bag.setArcWidth(8);
        bag.setArcHeight(8);
        bag.setFill(Color.web("#FB7701"));

        // LETRA P DE PARQUEADERO
        Text letter = new Text(20.5, 40, "P");
        letter.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        letter.setFill(Color.WHITE);

        getChildren().addAll(tile, handle, bag, letter);
    }
}
