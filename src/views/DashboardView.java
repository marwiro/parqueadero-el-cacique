package views;

import entities.Summary;
import entities.VehicleType;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import utils.Money;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DashboardView extends ScrollPane {

    // FORMATO DE NUMEROS Y MESES
    private static final Locale LOCALE = Locale.forLanguageTag("es-CO");

    // TARJETAS DE NUMEROS
    private final Label totalValue = new Label();
    private final Label monthValue = new Label();
    private final Label todayValue = new Label();
    private final Label countValue = new Label();

    // GRAFICA DE MESES EN TRES FORMAS
    private final BarChart<String, Number> barChart = new BarChart<>(new CategoryAxis(), moneyAxis());
    private final LineChart<String, Number> lineChart = new LineChart<>(new CategoryAxis(), moneyAxis());
    private final AreaChart<String, Number> areaChart = new AreaChart<>(new CategoryAxis(), moneyAxis());
    private final StackPane monthHolder = new StackPane(barChart, lineChart, areaChart);

    // OTRAS PIEZAS
    private final PieChart typeChart = new PieChart();
    private final Label notice = new Label();
    private final Button demoButton = new Button();

    // CONSTRUCTOR
    public DashboardView(Runnable onToggleDemo) {
        // ENCABEZADO CON AVISO Y BOTON DE EJEMPLO
        Label title = new Label("RESUMEN DE GANANCIAS");
        title.getStyleClass().add("section-title");
        notice.getStyleClass().add("hint");
        notice.setWrapText(true);
        VBox titles = new VBox(2, title, notice);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        demoButton.getStyleClass().add("primary-button");
        demoButton.setOnAction(event -> onToggleDemo.run());
        HBox top = new HBox(12, titles, spacer, demoButton);
        top.setAlignment(Pos.CENTER_LEFT);

        // CUATRO NUMEROS PRINCIPALES
        HBox stats = new HBox(12,
                statCard(totalValue, "Total ganado"),
                statCard(monthValue, "Ganado este mes"),
                statCard(todayValue, "Ganado hoy"),
                statCard(countValue, "Recibos cobrados"));

        // GRAFICA DE MESES CON SELECTOR DE TIPO
        for (XYChart<String, Number> chart : List.of(barChart, lineChart, areaChart)) {
            chart.setLegendVisible(false);
            chart.setAnimated(false);
        }
        lineChart.setCreateSymbols(true);
        areaChart.setCreateSymbols(false);
        barChart.setCategoryGap(8);
        showOnly(barChart);
        VBox monthCard = chartCard(new VBox(8, chartHeader(), monthHolder));

        // TORTA POR TIPO DE VEHICULO
        typeChart.setTitle("Por tipo de vehículo");
        typeChart.setLegendSide(javafx.geometry.Side.BOTTOM);
        typeChart.setLabelsVisible(false);
        typeChart.setAnimated(false);
        VBox typeCard = chartCard(typeChart);

        GridPane charts = new GridPane();
        charts.setHgap(12);
        ColumnConstraints wide = new ColumnConstraints();
        wide.setPercentWidth(62);
        ColumnConstraints narrow = new ColumnConstraints();
        narrow.setPercentWidth(38);
        charts.getColumnConstraints().addAll(wide, narrow);
        charts.add(monthCard, 0, 0);
        charts.add(typeCard, 1, 0);

        VBox content = new VBox(12, top, stats, charts);
        content.setPadding(new Insets(14));
        setContent(content);
        setFitToWidth(true);
        getStyleClass().add("side-scroll");
    }

    // ACTUALIZAR NUMEROS Y GRAFICAS
    public void update(Summary summary, boolean demoMode) {
        totalValue.setText(Money.format(summary.totalEarned()));
        monthValue.setText(Money.format(summary.monthEarned()));
        todayValue.setText(Money.format(summary.todayEarned()));
        countValue.setText(String.format(LOCALE, "%,d", summary.ticketCount()));

        // AVISO SEGUN EL MODO
        if (demoMode) {
            notice.setText("Estás viendo datos de ejemplo de los últimos 10 meses. No son datos reales.");
        } else if (summary.ticketCount() == 0) {
            notice.setText("Todavía no hay cobros guardados. Cobre un vehículo o pruebe el ejemplo de 10 meses.");
        } else {
            notice.setText("Datos reales del parqueadero.");
        }
        demoButton.setText(demoMode ? "Volver a mis datos reales" : "Ver ejemplo de 10 meses");

        // MISMOS MESES EN LAS TRES GRAFICAS
        DateTimeFormatter monthFormat = DateTimeFormatter.ofPattern("MMM yy", LOCALE);
        for (XYChart<String, Number> chart : List.of(barChart, lineChart, areaChart)) {
            XYChart.Series<String, Number> months = new XYChart.Series<>();
            for (Map.Entry<YearMonth, Long> entry : summary.earnedByMonth().entrySet()) {
                months.getData().add(new XYChart.Data<>(entry.getKey().format(monthFormat), entry.getValue()));
            }
            chart.getData().setAll(List.of(months));
        }

        // GANANCIAS POR TIPO
        List<PieChart.Data> slices = new ArrayList<>();
        for (VehicleType type : VehicleType.values()) {
            long value = summary.earnedByType().get(type);
            if (value > 0) {
                slices.add(new PieChart.Data(type.getLabel() + " · " + shortMoney(value), value));
            }
        }
        typeChart.setData(FXCollections.observableArrayList(slices));
    }

    // TITULO Y BOTONES PARA CAMBIAR EL TIPO DE GRAFICA
    private HBox chartHeader() {
        Label title = new Label("Ganancias por mes");
        title.getStyleClass().add("chart-heading");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        ToggleGroup group = new ToggleGroup();
        HBox segments = new HBox(0);
        segments.setAlignment(Pos.CENTER);
        String[] names = {"Barras", "Línea", "Área"};
        List<XYChart<String, Number>> charts = List.of(barChart, lineChart, areaChart);
        for (int i = 0; i < names.length; i++) {
            ToggleButton button = new ToggleButton(names[i]);
            button.setToggleGroup(group);
            button.getStyleClass().add("segment");
            XYChart<String, Number> chart = charts.get(i);
            button.setOnAction(event -> showOnly(chart));
            if (i == 0) {
                button.setSelected(true);
            }
            segments.getChildren().add(button);
        }

        // SIEMPRE HAY UNA OPCION ELEGIDA
        group.selectedToggleProperty().addListener((observable, oldToggle, newToggle) -> {
            if (newToggle == null && oldToggle != null) {
                oldToggle.setSelected(true);
            }
        });
        HBox header = new HBox(10, title, spacer, segments);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    // MOSTRAR SOLO UNA GRAFICA
    private void showOnly(Node chart) {
        for (Node node : monthHolder.getChildren()) {
            node.setVisible(node == chart);
            node.setManaged(node == chart);
        }
    }

    // EJE DE DINERO CORTO
    private static NumberAxis moneyAxis() {
        NumberAxis axis = new NumberAxis();
        axis.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number value) {
                return shortMoney(value.doubleValue());
            }

            @Override
            public Number fromString(String text) {
                return 0;
            }
        });
        return axis;
    }

    // DINERO CORTO: $1,2 M O $350 mil
    private static String shortMoney(double value) {
        if (value >= 1_000_000) {
            return String.format(LOCALE, "$%.1f M", value / 1_000_000);
        }
        if (value >= 1_000) {
            return String.format(LOCALE, "$%.0f mil", value / 1_000);
        }
        return "$" + (long) value;
    }

    // TARJETA BLANCA PARA UNA GRAFICA
    private VBox chartCard(Node content) {
        VBox box = new VBox(content);
        box.getStyleClass().add("card");
        box.setPadding(new Insets(12));
        box.setMinHeight(380);
        return box;
    }

    // TARJETA DE NUMERO GRANDE
    private VBox statCard(Label value, String caption) {
        value.getStyleClass().add("stat-value");
        Label captionLabel = new Label(caption);
        captionLabel.getStyleClass().add("stat-caption");
        VBox box = new VBox(2, value, captionLabel);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(10));
        box.getStyleClass().add("card");
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }
}
