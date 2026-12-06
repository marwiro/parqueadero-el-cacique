package views;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.scene.Group;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

public class Logo extends Pane {

    // CONSTRUCTOR: VINILO GIRANDO CON SOMBRERO
    public Logo() {
        setMinSize(96, 96);
        setPrefSize(96, 96);
        setMaxSize(96, 96);

        // VINILO QUE GIRA
        Group vinyl = new Group();
        vinyl.getChildren().add(new Circle(48, 56, 38, Color.web("#111113")));
        for (int radius = 34; radius >= 22; radius -= 4) {
            Circle groove = new Circle(48, 56, radius, Color.TRANSPARENT);
            groove.setStroke(Color.web("#2c2c31"));
            vinyl.getChildren().add(groove);
        }
        vinyl.getChildren().add(new Circle(48, 56, 17, Color.web("#d4a62a")));
        vinyl.getChildren().add(new Circle(48, 56, 11, Color.web("#b3202a")));
        vinyl.getChildren().add(new Circle(48, 56, 3, Color.web("#0b0b0d")));
        Circle border = new Circle(48, 56, 38, Color.TRANSPARENT);
        border.setStroke(Color.web("#d4a62a"));
        border.setStrokeWidth(2);
        vinyl.getChildren().add(border);

        RotateTransition spin = new RotateTransition(Duration.seconds(5), vinyl);
        spin.setByAngle(360);
        spin.setCycleCount(Animation.INDEFINITE);
        spin.setInterpolator(Interpolator.LINEAR);
        spin.play();

        // SOMBRERO VUELTIAO DIBUJADO
        Group hat = new Group();
        Rectangle crown = new Rectangle(30, 6, 36, 22);
        crown.setArcWidth(16);
        crown.setArcHeight(16);
        crown.setFill(Color.web("#efe3c2"));
        crown.setStroke(Color.web("#0b0b0d"));
        Ellipse brim = new Ellipse(48, 28, 40, 8);
        brim.setFill(Color.web("#efe3c2"));
        brim.setStroke(Color.web("#0b0b0d"));
        hat.getChildren().addAll(brim, crown);
        for (int x = 36; x <= 60; x += 6) {
            Line stripe = new Line(x, 10, x, 26);
            stripe.setStroke(Color.web("#0b0b0d"));
            stripe.setStrokeWidth(2);
            hat.getChildren().add(stripe);
        }
        Line band = new Line(31, 22, 65, 22);
        band.setStroke(Color.web("#b3202a"));
        band.setStrokeWidth(3);
        hat.getChildren().add(band);

        getChildren().addAll(vinyl, hat);
    }
}
