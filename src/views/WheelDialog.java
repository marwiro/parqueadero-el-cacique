package views;

import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.stage.Window;
import javafx.util.Duration;

import java.util.Random;

public final class WheelDialog {

    // PREMIOS DE LA RULETA Y SU COLOR
    private static final String[] PRIZES = {"10% OFF", "Parqueo\nGRATIS", "5% OFF", "20% OFF",
            "¡Sigue\nintentando!", "15% OFF", "2x1", "50% OFF"};
    private static final String[] COLORS = {"#FB7701", "#FFD54F", "#E02020", "#FFB74D",
            "#FFD54F", "#FB7701", "#E02020", "#FFB74D"};

    // LA RULETA SIEMPRE CAE EN "SIGUE INTENTANDO"
    private static final int WINNER = 4;
    private static final double RADIUS = 130;
    private static final double SLICE = 360.0 / PRIZES.length;

    // CONSTRUCTOR PRIVADO
    private WheelDialog() {
    }

    // MOSTRAR LA RULETA Y GIRARLA
    public static void show(Window owner, String stylesheet) {
        Group wheel = buildWheel();

        // FLECHA FIJA ARRIBA Y CENTRO DE LA RULETA
        Polygon pointer = new Polygon(0, 0, 22, 0, 11, 26);
        pointer.setFill(Color.web("#111111"));
        StackPane.setAlignment(pointer, Pos.TOP_CENTER);
        Circle hub = new Circle(24, Color.WHITE);
        hub.setStroke(Color.web("#FB7701"));
        hub.setStrokeWidth(4);
        StackPane stack = new StackPane(wheel, hub, pointer);
        stack.setPrefSize(RADIUS * 2 + 20, RADIUS * 2 + 20);
        stack.setMaxSize(RADIUS * 2 + 20, RADIUS * 2 + 20);

        // TEXTOS Y BOTON DE GIRAR
        Label title = new Label("🎡 ¡Gira y gana descuentos!");
        title.getStyleClass().add("section-title");
        Label result = new Label("Pulsa GIRAR y prueba tu suerte.");
        result.getStyleClass().add("goal-text");
        result.setWrapText(true);
        result.setPrefWidth(280);
        result.setMinHeight(40);
        Button spin = new Button("¡GIRAR!");
        spin.getStyleClass().add("primary-button");
        spin.setMaxWidth(Double.MAX_VALUE);

        VBox content = new VBox(10, title, stack, result, spin);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(6));

        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle("Parqueadero del Cacique de Temu");
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().getStylesheets().add(stylesheet);
        dialog.getDialogPane().getStyleClass().add("dialog");
        javafx.scene.Node closeButton = dialog.getDialogPane().lookupButton(ButtonType.CLOSE);

        // GIRAR: CAE SIEMPRE EN EL MISMO PREMIO
        spin.setOnAction(event -> {
            spin.setDisable(true);
            closeButton.setDisable(true);
            result.setText("Girando... ¡cruza los dedos!");
            double jitter = (new Random().nextDouble() - 0.5) * (SLICE - 14);
            double target = 360 * 6 + (360 - (WINNER * SLICE + SLICE / 2)) + jitter;
            RotateTransition turn = new RotateTransition(Duration.seconds(5), wheel);
            turn.setFromAngle(0);
            turn.setToAngle(target);
            turn.setInterpolator(Interpolator.SPLINE(0.1, 0.7, 0.15, 1));
            turn.setOnFinished(done -> {
                result.setText("¡Casi! Te tocó \"Sigue intentando\" 🍀\nLa suerte te espera en tu próxima visita.");
                closeButton.setDisable(false);
            });
            turn.play();
        });
        dialog.showAndWait();
    }

    // DIBUJAR LAS REBANADAS CON SUS TEXTOS
    private static Group buildWheel() {
        Group wheel = new Group();
        for (int k = 0; k < PRIZES.length; k++) {
            Arc slice = new Arc(0, 0, RADIUS, RADIUS, 90 - (k + 1) * SLICE, SLICE);
            slice.setType(ArcType.ROUND);
            slice.setFill(Color.web(COLORS[k]));
            slice.setStroke(Color.WHITE);
            slice.setStrokeWidth(2);
            wheel.getChildren().add(slice);

            // TEXTO GIRADO HACIA AFUERA
            double angle = Math.toRadians(k * SLICE + SLICE / 2);
            Label prize = new Label(PRIZES[k]);
            prize.setPrefSize(84, 40);
            prize.setMinSize(84, 40);
            prize.setAlignment(Pos.CENTER);
            prize.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
            prize.setLayoutX(-42);
            prize.setLayoutY(-20);
            prize.setTranslateX(Math.sin(angle) * RADIUS * 0.64);
            prize.setTranslateY(-Math.cos(angle) * RADIUS * 0.64);
            prize.setRotate(k * SLICE + SLICE / 2);
            boolean dark = COLORS[k].equals("#FFD54F") || COLORS[k].equals("#FFB74D");
            prize.setStyle("-fx-font-weight: bold; -fx-font-size: 12px; -fx-text-fill: "
                    + (dark ? "#663C00" : "white") + ";");
            wheel.getChildren().add(prize);
        }
        Circle rim = new Circle(RADIUS, Color.TRANSPARENT);
        rim.setStroke(Color.web("#111111"));
        rim.setStrokeWidth(5);
        wheel.getChildren().add(rim);
        return wheel;
    }
}
