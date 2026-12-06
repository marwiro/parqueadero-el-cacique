package views;

import entities.Bill;
import entities.ClosingReport;
import entities.Ticket;
import entities.VehicleType;
import exceptions.InvalidTimeException;
import exceptions.ParkingException;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javafx.util.StringConverter;
import services.IParkingService;
import utils.DateUtils;
import utils.Money;
import utils.Phrases;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class MainView extends BorderPane {

    // ACCION QUE PUEDE FALLAR
    private interface Action {
        void run() throws Exception;
    }

    // SERVICIO Y PUESTOS
    private final IParkingService service;
    private final String[] carSlots = new String[IParkingService.CAR_SPOTS];
    private final String[] motorcycleSlots = new String[IParkingService.MOTORCYCLE_SPOTS];

    // CONTROLES DE LA HORA
    private final Label clockLabel = new Label();
    private final CheckBox useComputerTime = new CheckBox("Usar la hora del computador");
    private final TextField manualTime = new TextField();

    // CONTROLES DE ENTRADA
    private final ComboBox<VehicleType> typeBox = new ComboBox<>();
    private final TextField entryPlate = new TextField();
    private final CheckBox electricBox = new CheckBox("Es eléctrico");

    // CONTROLES DE SALIDA
    private final TextField exitPlate = new TextField();
    private final TextField kwhField = new TextField();
    private final VBox kwhBox = new VBox(4);

    // CIERRE DE CAJA
    private final DatePicker closingDate = new DatePicker(LocalDate.now());

    // PANEL CENTRAL
    private final Label insideValue = new Label();
    private final Label freeCarsValue = new Label();
    private final Label freeMotorcyclesValue = new Label();
    private final Label collectedValue = new Label();
    private final FlowPane carDiscs = new FlowPane(8, 8);
    private final FlowPane motorcycleDiscs = new FlowPane(8, 8);
    private final TableView<Ticket> table = new TableView<>();
    private final TextArea billArea = new TextArea();
    private final Label statusLabel = new Label();

    // CONSTRUCTOR
    public MainView(IParkingService service) {
        this.service = service;
        getStyleClass().add("root-pane");
        setTop(buildHeader());
        setLeft(buildSidebar());
        setCenter(buildCenter());
        setBottom(buildStatusBar());
        wireEvents();
        startClock();
        refresh();
        setStatus(Phrases.welcome());
        showStartupWarning();
    }

    // ENCABEZADO CON LOGO Y RELOJ
    private HBox buildHeader() {
        Label title = new Label("PARQUEADERO EL CACIQUE");
        title.getStyleClass().add("title");
        Label subtitle = new Label("El Cacique de La Junta · Valledupar · Aquí todo carro tiene su canción");
        subtitle.getStyleClass().add("subtitle");
        VBox texts = new VBox(2, title, subtitle);
        texts.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        clockLabel.getStyleClass().add("clock");

        HBox header = new HBox(16, new Logo(), texts, spacer, clockLabel);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10, 24, 10, 24));
        header.getStyleClass().add("header");
        return header;
    }

    // COLUMNA IZQUIERDA CON FORMULARIOS
    private ScrollPane buildSidebar() {
        // HORA
        useComputerTime.setSelected(true);
        manualTime.setPromptText("dd/MM/aaaa HH:mm");
        manualTime.setDisable(true);
        VBox timeCard = card("HORA DEL MOVIMIENTO", useComputerTime, manualTime);

        // ENTRADA
        typeBox.setItems(FXCollections.observableArrayList(VehicleType.values()));
        typeBox.getSelectionModel().selectFirst();
        typeBox.setMaxWidth(Double.MAX_VALUE);
        entryPlate.setPromptText("Placa, ej: ABC123");
        Button entryButton = button("Registrar entrada", "gold-button");
        entryButton.setOnAction(event -> attempt(this::doEntry));
        VBox entryCard = card("ENTRADA", typeBox, entryPlate, electricBox, entryButton);

        // SALIDA
        exitPlate.setPromptText("Placa del vehículo");
        kwhField.setPromptText("kWh cargados, ej: 12,5");
        Label kwhLabel = new Label("Energía consumida");
        kwhLabel.getStyleClass().add("field-label");
        kwhBox.getChildren().addAll(kwhLabel, kwhField);
        kwhBox.setVisible(false);
        kwhBox.setManaged(false);
        Button billButton = button("Ver cuenta", "ghost-button");
        billButton.setOnAction(event -> attempt(this::doShowBill));
        Button exitButton = button("Cobrar y dar salida", "gold-button");
        exitButton.setOnAction(event -> attempt(this::doExit));
        Button cancelButton = button("Anular registro", "red-button");
        cancelButton.setOnAction(event -> attempt(this::doCancel));
        VBox exitCard = card("SALIDA", exitPlate, kwhBox, billButton, exitButton, cancelButton);

        // CIERRE
        closingDate.setMaxWidth(Double.MAX_VALUE);
        Button closingButton = button("Generar cierre de caja", "ghost-button");
        closingButton.setOnAction(event -> attempt(this::doClosing));
        VBox closingCard = card("CIERRE DE CAJA", closingDate, closingButton);

        VBox column = new VBox(12, timeCard, entryCard, exitCard, closingCard);
        column.setPadding(new Insets(14));
        ScrollPane scroll = new ScrollPane(column);
        scroll.setFitToWidth(true);
        scroll.setPrefWidth(300);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("side-scroll");
        return scroll;
    }

    // ZONA CENTRAL: RESUMEN, DISCOS Y TABLA
    private ScrollPane buildCenter() {
        // TARJETAS DE RESUMEN
        HBox stats = new HBox(12,
                statCard(insideValue, "Vehículos adentro"),
                statCard(freeCarsValue, "Puestos libres de carros"),
                statCard(freeMotorcyclesValue, "Puestos libres de motos"),
                statCard(collectedValue, "Recaudado hoy"));

        // MAPAS DE DISCOS
        carDiscs.setPrefWrapLength(560);
        motorcycleDiscs.setPrefWrapLength(560);
        VBox carCard = card("CARROS Y CAMIONETAS · 40 DISCOS", carDiscs);
        VBox motorcycleCard = card("MOTOS · 25 DISCOS", motorcycleDiscs);

        // TABLA DE VEHICULOS ADENTRO
        buildTable();
        VBox tableCard = card("VEHÍCULOS ADENTRO", table);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setMinHeight(300);
        table.setPrefHeight(300);

        // DETALLE DE LA CUENTA
        billArea.setEditable(false);
        billArea.setWrapText(true);
        billArea.setPrefWidth(260);
        billArea.setText("Elija un vehículo y pulse \"Ver cuenta\".\nAquí sale el detalle del cobro.");
        VBox billCard = card("DETALLE DE LA CUENTA", billArea);
        VBox.setVgrow(billArea, Priority.ALWAYS);

        HBox lower = new HBox(12, tableCard, billCard);
        HBox.setHgrow(tableCard, Priority.ALWAYS);

        VBox discsColumn = new VBox(12, carCard, motorcycleCard);
        VBox center = new VBox(12, stats, discsColumn, lower);
        center.setPadding(new Insets(14, 14, 14, 2));

        ScrollPane scroll = new ScrollPane(center);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("side-scroll");
        return scroll;
    }

    // COLUMNAS DE LA TABLA
    private void buildTable() {
        TableColumn<Ticket, String> idColumn = new TableColumn<>("Recibo");
        idColumn.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getId()));
        TableColumn<Ticket, String> plateColumn = new TableColumn<>("Placa");
        plateColumn.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getVehicle().getPlate()));
        TableColumn<Ticket, String> typeColumn = new TableColumn<>("Tipo");
        typeColumn.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getVehicle().getType().getLabel()));
        TableColumn<Ticket, String> electricColumn = new TableColumn<>("Eléctrico");
        electricColumn.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getVehicle().isElectric() ? "Sí" : "No"));
        TableColumn<Ticket, String> entryColumn = new TableColumn<>("Ingreso");
        entryColumn.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(DateUtils.format(cell.getValue().getEntryTime())));
        entryColumn.setPrefWidth(140);
        table.getColumns().addAll(List.of(idColumn, plateColumn, typeColumn, electricColumn, entryColumn));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label(Phrases.emptyTable()));
        table.getSelectionModel().selectedItemProperty().addListener((observable, oldTicket, newTicket) -> {
            if (newTicket != null) {
                exitPlate.setText(newTicket.getVehicle().getPlate());
            }
        });
    }

    // BARRA DE ESTADO
    private HBox buildStatusBar() {
        statusLabel.getStyleClass().add("status-text");
        HBox bar = new HBox(statusLabel);
        bar.setPadding(new Insets(8, 24, 8, 24));
        bar.getStyleClass().add("status-bar");
        return bar;
    }

    // EVENTOS DE LOS CONTROLES
    private void wireEvents() {
        // ENTER EJECUTA LA ACCION
        entryPlate.setOnAction(event -> attempt(this::doEntry));
        exitPlate.setOnAction(event -> attempt(this::doExit));
        kwhField.setOnAction(event -> attempt(this::doExit));
        closingDate.getEditor().setOnAction(event -> attempt(this::doClosing));

        // FECHA DEL CIERRE COMO dd/MM/aaaa
        closingDate.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : date.format(DateUtils.DATE);
            }

            @Override
            public LocalDate fromString(String text) {
                try {
                    return text == null || text.isBlank() ? null : LocalDate.parse(text.strip(), DateUtils.DATE);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });

        useComputerTime.selectedProperty().addListener((observable, oldValue, selected) -> manualTime.setDisable(selected));
        typeBox.valueProperty().addListener((observable, oldType, newType) -> {
            boolean pickup = newType == VehicleType.PICKUP;
            electricBox.setDisable(pickup);
            if (pickup) {
                electricBox.setSelected(false);
            }
        });
        exitPlate.textProperty().addListener((observable, oldText, newText) -> {
            Optional<Ticket> found = service.findActive(newText);
            boolean electric = found.isPresent() && found.get().getVehicle().isElectric();
            kwhBox.setVisible(electric);
            kwhBox.setManaged(electric);
            if (!electric) {
                kwhField.clear();
            }
        });
    }

    // RELOJ DE LA PANTALLA
    private void startClock() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM yyyy · HH:mm:ss", Locale.forLanguageTag("es-CO"));
        Timeline clock = new Timeline(new KeyFrame(Duration.ZERO, event -> clockLabel.setText(LocalDateTime.now().format(formatter))),
                new KeyFrame(Duration.seconds(1)));
        clock.setCycleCount(Timeline.INDEFINITE);
        clock.play();
    }

    // ACCION: REGISTRAR ENTRADA
    private void doEntry() throws Exception {
        Ticket ticket = service.registerEntry(typeBox.getValue(), entryPlate.getText(), electricBox.isSelected(), readTime());
        entryPlate.clear();
        electricBox.setSelected(false);
        refresh();
        setStatus(Phrases.entry(ticket.getVehicle().getPlate(), ticket.getId()));
    }

    // ACCION: VER CUENTA
    private void doShowBill() throws Exception {
        Bill bill = service.calculateBill(exitPlate.getText(), kwhField.getText(), readTime());
        billArea.setText(describe(bill, "CUENTA (AÚN SIN COBRAR)"));
        setStatus("Cuenta calculada para " + bill.plate() + ". Falta cobrar.");
    }

    // ACCION: COBRAR Y SALIR
    private void doExit() throws Exception {
        Bill bill = service.registerExit(exitPlate.getText(), kwhField.getText(), readTime());
        billArea.setText(describe(bill, "COBRADO"));
        exitPlate.clear();
        kwhField.clear();
        refresh();
        setStatus(Phrases.exit(bill.plate(), Money.format(bill.total())));
    }

    // ACCION: ANULAR REGISTRO
    private void doCancel() throws Exception {
        String plate = exitPlate.getText();
        Optional<Ticket> found = service.findActive(plate);
        if (found.isEmpty()) {
            // EL SERVICIO AVISA EL ERROR
            service.cancelEntry(plate, readTime());
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Se libera el puesto y no se cobra nada. ¿Anular el registro de "
                + found.get().getVehicle().getPlate() + "?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Parqueadero El Cacique");
        confirm.setHeaderText("¿Seguro, mi cuadro?");
        style(confirm);
        if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            service.cancelEntry(plate, readTime());
            exitPlate.clear();
            refresh();
            setStatus(Phrases.cancel());
        }
    }

    // ACCION: CIERRE DE CAJA
    private void doClosing() throws Exception {
        ClosingReport report = service.generateClosing(closingDate.getValue());
        Alert alert = new Alert(Alert.AlertType.INFORMATION, String.join("\n", report.lines()) + "\n\nGuardado en:\n" + report.file());
        alert.setTitle("Parqueadero El Cacique");
        alert.setHeaderText("¡Ajá! Cierre de caja listo");
        style(alert);
        alert.showAndWait();
        setStatus("Cierre de caja guardado en " + report.file().getFileName() + ".");
    }

    // LEER LA HORA ELEGIDA
    private LocalDateTime readTime() throws InvalidTimeException {
        if (useComputerTime.isSelected()) {
            return LocalDateTime.now().withSecond(0).withNano(0);
        }
        return DateUtils.parseOrThrow(manualTime.getText());
    }

    // TEXTO DEL DETALLE DE CUENTA
    private String describe(Bill bill, String heading) {
        StringBuilder text = new StringBuilder(heading).append("\n\n");
        text.append("Recibo:       ").append(bill.ticketId()).append("\n");
        text.append("Placa:        ").append(bill.plate()).append("\n");
        text.append("Tiempo:       ").append(bill.minutes()).append(" min\n");
        text.append("Fracciones:   ").append(bill.fractions()).append(" (nocturnas: ").append(bill.nightFractions()).append(")\n");
        text.append("Parqueo:      ").append(Money.format(bill.parkingValue())).append("\n");
        text.append("Descuento:    -").append(Money.format(bill.discount())).append("\n");
        text.append("Energía:      ").append(Money.format(bill.energyValue())).append(" (").append(bill.kwh()).append(" kWh)\n\n");
        text.append("TOTAL: ").append(Money.format(bill.total()));
        return text.toString();
    }

    // REFRESCAR TODA LA PANTALLA
    private void refresh() {
        List<Ticket> active = service.getActiveTickets();
        Map<String, Ticket> byPlate = new HashMap<>();
        for (Ticket ticket : active) {
            byPlate.put(ticket.getVehicle().getPlate(), ticket);
        }
        assignSlots(carSlots, active, false);
        assignSlots(motorcycleSlots, active, true);
        drawDiscs(carDiscs, carSlots, byPlate);
        drawDiscs(motorcycleDiscs, motorcycleSlots, byPlate);
        table.setItems(FXCollections.observableArrayList(active));

        // NUMEROS DEL RESUMEN
        insideValue.setText(String.valueOf(active.size()));
        freeCarsValue.setText(String.valueOf(service.getFreeCarSpots()));
        freeMotorcyclesValue.setText(String.valueOf(service.getFreeMotorcycleSpots()));
        collectedValue.setText(Money.format(service.getCollectedOn(LocalDate.now())));
    }

    // PUESTO ESTABLE POR PLACA
    private void assignSlots(String[] slots, List<Ticket> active, boolean motorcycle) {
        for (int index = 0; index < slots.length; index++) {
            String plate = slots[index];
            boolean stillInside = plate != null && active.stream().anyMatch(ticket -> ticket.getVehicle().getPlate().equals(plate));
            if (!stillInside) {
                slots[index] = null;
            }
        }
        for (Ticket ticket : active) {
            String plate = ticket.getVehicle().getPlate();
            if (ticket.getVehicle().getType().usesMotorcycleSpot() == motorcycle && !Arrays.asList(slots).contains(plate)) {
                int free = Arrays.asList(slots).indexOf(null);
                if (free >= 0) {
                    slots[free] = plate;
                }
            }
        }
    }

    // DIBUJAR LOS DISCOS DE UN GRUPO
    private void drawDiscs(FlowPane pane, String[] slots, Map<String, Ticket> byPlate) {
        pane.getChildren().clear();
        for (int index = 0; index < slots.length; index++) {
            DiscNode disc = new DiscNode(index + 1, slots[index]);
            if (slots[index] != null) {
                Ticket ticket = byPlate.get(slots[index]);
                String plate = slots[index];
                Tooltip.install(disc, new Tooltip(plate + " · " + ticket.getVehicle().getType().getLabel()
                        + "\nEntró: " + DateUtils.format(ticket.getEntryTime())));
                disc.setOnMouseClicked(event -> exitPlate.setText(plate));
                disc.getStyleClass().add("disc-taken");
            } else {
                Tooltip.install(disc, new Tooltip("Puesto " + (index + 1) + " libre"));
            }
            pane.getChildren().add(disc);
        }
    }

    // EJECUTAR SIN CERRAR LA APLICACION
    private void attempt(Action action) {
        try {
            action.run();
        } catch (ParkingException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            showError("Ocurrió un problema inesperado: " + e.getMessage());
        }
    }

    // VENTANA DE ERROR CLARA
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message);
        alert.setTitle("Parqueadero El Cacique");
        alert.setHeaderText(Phrases.errorTitle());
        style(alert);
        alert.showAndWait();
        setStatus(message);
    }

    // AVISO AL ABRIR LA APLICACION
    private void showStartupWarning() {
        String warning = service.getStartupWarning();
        if (warning != null && !warning.isBlank()) {
            javafx.application.Platform.runLater(() -> showError(warning));
        }
    }

    // MENSAJE EN LA BARRA DE ESTADO
    private void setStatus(String message) {
        statusLabel.setText(message);
    }

    // APLICAR TEMA OSCURO A UN DIALOGO
    private void style(Alert alert) {
        alert.getDialogPane().getStylesheets().add(getClass().getResource("/views/parking.css").toExternalForm());
        alert.getDialogPane().getStyleClass().add("dialog");
    }

    // CREAR TARJETA CON TITULO
    private VBox card(String title, javafx.scene.Node... content) {
        Label heading = new Label(title);
        heading.getStyleClass().add("card-title");
        VBox box = new VBox(8, heading);
        box.getChildren().addAll(content);
        box.setPadding(new Insets(12));
        box.getStyleClass().add("card");
        return box;
    }

    // CREAR TARJETA DE RESUMEN
    private VBox statCard(Label value, String caption) {
        value.getStyleClass().add("stat-value");
        Label captionLabel = new Label(caption);
        captionLabel.getStyleClass().add("stat-caption");
        VBox box = new VBox(2, value, captionLabel);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(12));
        box.getStyleClass().add("card");
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    // CREAR BOTON CON ESTILO
    private Button button(String text, String styleClass) {
        Button button = new Button(text);
        button.getStyleClass().add(styleClass);
        button.setMaxWidth(Double.MAX_VALUE);
        return button;
    }
}
