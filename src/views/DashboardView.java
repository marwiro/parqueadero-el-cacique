package views;

import entities.Summary;
import entities.VehicleType;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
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

    // TEXTOS FIJOS
    private static final String[] WEEKDAYS = {"Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"};
    private static final Locale LOCALE = Locale.forLanguageTag("es-CO");

    // TARJETAS DE NUMEROS
    private final Label totalValue = new Label();
    private final Label monthValue = new Label();
    private final Label todayValue = new Label();
    private final Label countValue = new Label();
    private final Label averageValue = new Label();

    // GRAFICAS Y AVISOS
    private final BarChart<String, Number> monthChart = barChart("Ganancias por mes", "Mes");
    private final PieChart typeChart = new PieChart();
    private final BarChart<String, Number> hourChart = barChart("¿A qué hora llegan los vehículos?", "Hora del día (24 h)");
    private final BarChart<String, Number> weekdayChart = barChart("Ganancias por día de la semana", "Día");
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

        // NUMEROS PRINCIPALES
        HBox stats = new HBox(12,
                statCard(totalValue, "Total ganado"),
                statCard(monthValue, "Ganado este mes"),
                statCard(todayValue, "Ganado hoy"),
                statCard(countValue, "Recibos cobrados"),
                statCard(averageValue, "Promedio por recibo"));

        // CUATRO GRAFICAS SIMPLES
        typeChart.setTitle("Ganancias por tipo de vehículo");
        typeChart.setLegendSide(javafx.geometry.Side.BOTTOM);
        typeChart.setLabelsVisible(false);
        typeChart.setAnimated(false);
        GridPane charts = new GridPane();
        charts.setHgap(12);
        charts.setVgap(12);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(50);
            charts.getColumnConstraints().add(column);
        }
        charts.add(chartCard(monthChart), 0, 0);
        charts.add(chartCard(typeChart), 1, 0);
        charts.add(chartCard(hourChart), 0, 1);
        charts.add(chartCard(weekdayChart), 1, 1);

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
        averageValue.setText(Money.format(summary.averageTicket()));

        // AVISO SEGUN EL MODO
        if (demoMode) {
            notice.setText("Estás viendo datos de ejemplo de los últimos 10 meses. No son datos reales.");
        } else if (summary.ticketCount() == 0) {
            notice.setText("Todavía no hay cobros guardados. Cobre un vehículo o pruebe el ejemplo de 10 meses.");
        } else {
            notice.setText("Datos reales del parqueadero.");
        }
        demoButton.setText(demoMode ? "Volver a mis datos reales" : "Ver ejemplo de 10 meses");

        // GANANCIAS POR MES
        XYChart.Series<String, Number> months = new XYChart.Series<>();
        DateTimeFormatter monthFormat = DateTimeFormatter.ofPattern("MMM yy", LOCALE);
        for (Map.Entry<YearMonth, Long> entry : summary.earnedByMonth().entrySet()) {
            months.getData().add(new XYChart.Data<>(entry.getKey().format(monthFormat), entry.getValue()));
        }
        monthChart.getData().setAll(List.of(months));

        // GANANCIAS POR TIPO
        List<PieChart.Data> slices = new ArrayList<>();
        for (VehicleType type : VehicleType.values()) {
            long value = summary.earnedByType().get(type);
            if (value > 0) {
                slices.add(new PieChart.Data(type.getLabel() + " · " + shortMoney(value), value));
            }
        }
        typeChart.setData(FXCollections.observableArrayList(slices));

        // LLEGADAS POR HORA
        XYChart.Series<String, Number> hours = new XYChart.Series<>();
        for (int hour = 0; hour < 24; hour++) {
            hours.getData().add(new XYChart.Data<>(String.format("%02d", hour), summary.entriesByHour()[hour]));
        }
        hourChart.getData().setAll(List.of(hours));

        // GANANCIAS POR DIA DE LA SEMANA
        XYChart.Series<String, Number> weekdays = new XYChart.Series<>();
        for (int day = 0; day < 7; day++) {
            weekdays.getData().add(new XYChart.Data<>(WEEKDAYS[day], summary.earnedByWeekday()[day]));
        }
        weekdayChart.getData().setAll(List.of(weekdays));
    }

    // CREAR GRAFICA DE BARRAS SIMPLE
    private BarChart<String, Number> barChart(String title, String xTitle) {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel(xTitle);
        NumberAxis yAxis = new NumberAxis();
        yAxis.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number value) {
                return shortMoneyOrCount(value.doubleValue());
            }

            @Override
            public Number fromString(String text) {
                return 0;
            }
        });
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle(title);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setCategoryGap(6);
        return chart;
    }

    // DINERO CORTO: $1,2 M O $350 mil
    private String shortMoney(double value) {
        if (value >= 1_000_000) {
            return String.format(LOCALE, "$%.1f M", value / 1_000_000);
        }
        if (value >= 1_000) {
            return String.format(LOCALE, "$%.0f mil", value / 1_000);
        }
        return "$" + (long) value;
    }

    // EJE: CONTEOS CHICOS SIN SIGNO DE PESOS
    private String shortMoneyOrCount(double value) {
        return value < 1_000 ? String.valueOf((long) value) : shortMoney(value);
    }

    // TARJETA BLANCA PARA UNA GRAFICA
    private VBox chartCard(Node chart) {
        VBox box = new VBox(chart);
        box.getStyleClass().add("card");
        box.setPadding(new Insets(8));
        box.setMinHeight(300);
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
