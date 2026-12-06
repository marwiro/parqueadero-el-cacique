package views;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.text.Text;
import utils.Money;

public class PriceTag extends HBox {

    // CONSTRUCTOR: SIMBOLO CHICO, NUMERO GRANDE Y PRECIO TACHADO
    public PriceTag(long value, long original, boolean large) {
        super(4);
        setAlignment(Pos.BASELINE_LEFT);

        // SIMBOLO Y NUMERO SIN EL PESO
        Label symbol = new Label("$");
        symbol.getStyleClass().add(large ? "price-symbol-large" : "price-symbol");
        Label amount = new Label(Money.format(value).substring(1));
        amount.getStyleClass().add(large ? "price-big" : "price-small");
        getChildren().addAll(symbol, amount);

        // PRECIO ORIGINAL TACHADO CON ETIQUETA DE DESCUENTO
        if (original > value) {
            Text old = new Text(Money.format(original));
            old.setStrikethrough(true);
            old.getStyleClass().add("price-old");
            long percent = Math.round((original - value) * 100.0 / original);
            Label badge = new Label("-" + percent + "%");
            badge.getStyleClass().add("badge-discount");
            getChildren().addAll(old, badge);
        }
    }
}
