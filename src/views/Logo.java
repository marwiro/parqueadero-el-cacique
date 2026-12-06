package views;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.scene.Group;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

public class Logo extends Pane {

    // CONSTRUCTOR: BOLSA DE COMPRAS CON DISCO
    public Logo() {
        setMinSize(60, 60);
        setPrefSize(60, 60);
        setMaxSize(60, 60);

        // CUADRO NARANJA REDONDEADO
        Rectangle tile = new Rectangle(0, 0, 60, 60);
        tile.setArcWidth(18);
        tile.setArcHeight(18);
        tile.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#FF8A1F")), new Stop(1, Color.web("#FB7701"))));

        // ASA Y CUERPO DE LA BOLSA
        Arc handle = new Arc(30, 22, 8, 9, 0, 180);
        handle.setType(ArcType.OPEN);
        handle.setFill(Color.TRANSPARENT);
        handle.setStroke(Color.WHITE);
        handle.setStrokeWidth(3);
        Rectangle bag = new Rectangle(14, 22, 32, 28);
        bag.setArcWidth(8);
        bag.setArcHeight(8);
        bag.setFill(Color.WHITE);

        // DISCO QUE GIRA DENTRO DE LA BOLSA
        Group disc = new Group();
        disc.getChildren().add(new Circle(30, 36, 9, Color.web("#FB7701")));
        disc.getChildren().add(new Circle(30, 36, 5.5, Color.web("#FFD2A8")));
        disc.getChildren().add(new Circle(30, 36, 2, Color.WHITE));
        Circle shine = new Circle(30, 36, 9, Color.TRANSPARENT);
        shine.setStroke(Color.web("#E65F00"));
        disc.getChildren().add(shine);
        Rectangle mark = new Rectangle(35, 35, 4, 2);
        mark.setFill(Color.WHITE);
        disc.getChildren().add(mark);
        RotateTransition spin = new RotateTransition(Duration.seconds(4), disc);
        spin.setByAngle(360);
        spin.setCycleCount(Animation.INDEFINITE);
        spin.setInterpolator(Interpolator.LINEAR);
        spin.play();

        getChildren().addAll(tile, handle, bag, disc);
    }
}
