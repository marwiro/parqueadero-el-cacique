package views;

import entities.Bill;
import entities.ClosingReport;
import entities.Ticket;
import entities.VehicleType;
import exceptions.InvalidTimeException;
import exceptions.ParkingException;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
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

    // MENSAJES ROTATIVOS DE LA BARRA NEGRA
    private static final String[] ANNOUNCEMENTS = {
            "🚚 ENVÍO GRATIS: los primeros 10 minutos no se cobran",
            "↩ DEVOLUCIÓN GRATIS: anule un registro y no pague nada",
            "⚡ 50% DE DESCUENTO en el parqueo para eléctricos",
            "🔒 PAGO ÚNICO Y SEGURO al momento de salir"};

    // META DE GANANCIAS DEL DIA
    private static final long DAILY_GOAL = 500_000;

    // TEXTO GUIA DE LA CUENTA
    private static final String BILL_HINT = "Toque un puesto AGOTADO del mapa o una fila de la tabla.\nLa cuenta aparece aquí sola.";

    // SERVICIO Y PUESTOS
    private IParkingService service;
    private final ServiceProvider provider;
    private final DashboardView dashboard;
    private boolean demoMode;
    private boolean spinEnabled = true;
    private final Label demoBanner = new Label("MODO DEMO · DATOS DE EJEMPLO");
    private final String[] carSlots = new String[IParkingService.CAR_SPOTS];
    private final String[] motorcycleSlots = new String[IParkingService.MOTORCYCLE_SPOTS];
    private List<Ticket> active = List.of();

    // CONTROLES DE LA HORA
    private final Label clockLabel = new Label();
    private final Label announceLabel = new Label();
    private final Label hoursBox = new Label("00");
    private final Label minutesBox = new Label("00");
    private final Label secondsBox = new Label("00");
    private final TextField searchField = new TextField();
    private final Label cartCount = new Label("0");
    private final CheckBox useComputerTime = new CheckBox("Hora del computador");
    private final TextField manualTime = new TextField();

    // CONTROLES DE ENTRADA
    private final ComboBox<VehicleType> typeBox = new ComboBox<>();
    private final TextField entryPlate = new TextField();
    private final CheckBox electricBox = new CheckBox("Es eléctrico");
    private final Button entryButton = new Button("Registrar entrada");

    // CONTROLES DE SALIDA
    private final TextField exitPlate = new TextField();
    private final Label selectedLabel = new Label();
    private final TextField kwhField = new TextField();
    private final VBox kwhBox = new VBox(4);
    private final VBox billBox = new VBox(6);
    private final Button payButton = new Button("Cobrar y dar salida");
    private final Button cancelButton = new Button("Anular registro");

    // PANEL CENTRAL
    private final Label insideValue = new Label();
    private final Label freeCarsValue = new Label();
    private final Label freeMotorcyclesValue = new Label();
    private final Label collectedValue = new Label();
    private final Label goalLabel = new Label();
    private final ProgressBar goalBar = new ProgressBar(0);
    private final FlowPane carCards = new FlowPane(8, 8);
    private final FlowPane motorcycleCards = new FlowPane(8, 8);
    private final TableView<Ticket> table = new TableView<>();
    private final Label statusLabel = new Label();

    // CONSTRUCTOR
    public MainView(IParkingService service, ServiceProvider provider) {
        this.service = service;
        this.provider = provider;
        this.dashboard = new DashboardView(() -> attempt(this::toggleDemo));
        getStyleClass().add("root-pane");
        setTop(buildHeader());

        // DOS PESTAÑAS: OPERACION Y RESUMEN
        BorderPane operations = new BorderPane();
        operations.setLeft(buildSidebar());
        operations.setCenter(buildCenter());
        TabPane tabs = new TabPane(new Tab("🚗  Parqueadero", operations), new Tab("📊  Resumen de ganancias", dashboard));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        setCenter(tabs);
        setBottom(buildStatusBar());
        wireEvents();
        startClock();
        refresh();
        setStatus(Phrases.welcome());
        showStartupWarning();
    }

    // ENCABEZADO: BARRA NEGRA, MARCA, BUSCADOR Y CARRITO
    private VBox buildHeader() {
        // BARRA NEGRA CON MENSAJES Y CUENTA REGRESIVA
        announceLabel.getStyleClass().add("announce-text");
        announceLabel.setText(ANNOUNCEMENTS[0]);
        Label offer = new Label("Oferta del día termina en");
        offer.getStyleClass().add("announce-text");
        for (Label box : new Label[]{hoursBox, minutesBox, secondsBox}) {
            box.getStyleClass().add("countdown-box");
        }
        Label colonOne = new Label(":");
        Label colonTwo = new Label(":");
        colonOne.getStyleClass().add("announce-text");
        colonTwo.getStyleClass().add("announce-text");
        Region barSpacer = new Region();
        HBox.setHgrow(barSpacer, Priority.ALWAYS);
        HBox announceBar = new HBox(8, announceLabel, barSpacer, offer, hoursBox, colonOne, minutesBox, colonTwo, secondsBox);
        announceBar.setAlignment(Pos.CENTER_LEFT);
        announceBar.setPadding(new Insets(5, 24, 5, 24));
        announceBar.getStyleClass().add("announce-bar");

        // MARCA: TEMU GRANDE, EL RESTO PEQUEÑO
        Label brand = new Label("Temu");
        brand.getStyleClass().add("wordmark");
        Label product = new Label("Parqueadero");
        product.getStyleClass().add("title");
        HBox titleRow = new HBox(8, brand, product);
        titleRow.setAlignment(Pos.BASELINE_LEFT);
        Label subtitle = new Label("del Cacique · Valledupar · ★★★★★ 4,9");
        subtitle.getStyleClass().add("subtitle");
        demoBanner.getStyleClass().add("demo-banner");
        demoBanner.setVisible(false);
        demoBanner.setManaged(false);
        VBox texts = new VBox(0, titleRow, subtitle, demoBanner);
        texts.setAlignment(Pos.CENTER_LEFT);

        // BUSCADOR CON BORDE NARANJA Y CARRITO
        searchField.setPromptText("Buscar placa en el parqueadero");
        searchField.getStyleClass().add("search-field");
        searchField.setPrefWidth(250);
        searchField.setOnAction(event -> attempt(this::doSearch));
        Button searchButton = new Button("Buscar");
        searchButton.getStyleClass().add("search-button");
        searchButton.setOnAction(event -> attempt(this::doSearch));
        HBox searchBox = new HBox(searchField, searchButton);
        searchBox.setAlignment(Pos.CENTER);
        searchBox.getStyleClass().add("search-box");
        cartCount.getStyleClass().add("cart-badge");
        Label cartLabel = new Label("🛒");
        cartLabel.getStyleClass().add("cart-icon");
        HBox cart = new HBox(4, cartLabel, cartCount);
        cart.setAlignment(Pos.CENTER);
        Tooltip.install(cart, new Tooltip("Vehículos que están adentro ahora"));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Region spacerTwo = new Region();
        HBox.setHgrow(spacerTwo, Priority.ALWAYS);
        clockLabel.getStyleClass().add("clock");

        // HORA DEL COMPUTADOR O MANUAL
        useComputerTime.setSelected(true);
        manualTime.setPromptText("dd/MM/aaaa HH:mm");
        manualTime.setPrefWidth(150);
        manualTime.setVisible(false);
        manualTime.setManaged(false);
        HBox timeRow = new HBox(8, useComputerTime, manualTime);
        timeRow.setAlignment(Pos.CENTER_RIGHT);
        VBox clockBox = new VBox(4, clockLabel, timeRow);
        clockBox.setAlignment(Pos.CENTER_RIGHT);

        Button closingButton = button("Cierre de caja", "ghost-button");
        closingButton.setOnAction(event -> attempt(this::doClosing));

        // NADA SE CORTA EN EL ENCABEZADO
        for (Region fixed : new Region[]{texts, cart, clockBox, closingButton, searchBox}) {
            fixed.setMinWidth(Region.USE_PREF_SIZE);
        }
        for (Label fixed : new Label[]{brand, product, subtitle, clockLabel, announceLabel, offer, hoursBox, minutesBox, secondsBox}) {
            fixed.setMinWidth(Region.USE_PREF_SIZE);
        }

        HBox header = new HBox(14, new Logo(), texts, spacer, searchBox, cart, spacerTwo, clockBox, closingButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10, 24, 10, 24));
        header.getStyleClass().add("header");
        return new VBox(announceBar, header);
    }

    // COLUMNA IZQUIERDA: ENTRADA Y SALIDA
    private ScrollPane buildSidebar() {
        // ENTRADA
        typeBox.setItems(FXCollections.observableArrayList(VehicleType.values()));
        typeBox.getSelectionModel().selectFirst();
        typeBox.setMaxWidth(Double.MAX_VALUE);
        entryPlate.setPromptText("Placa, ej: ABC123");
        entryButton.getStyleClass().add("primary-button");
        entryButton.setMaxWidth(Double.MAX_VALUE);
        entryButton.setOnAction(event -> attempt(this::doEntry));
        entryButton.disableProperty().bind(entryPlate.textProperty().isEmpty());
        VBox entryCard = card("ENTRADA · LLEGÓ UN VEHÍCULO", hint("Toque un puesto Disponible o llene los datos."),
                typeBox, entryPlate, electricBox, entryButton);

        // SALIDA
        exitPlate.setPromptText("Toque un puesto AGOTADO o escriba la placa");
        selectedLabel.getStyleClass().add("selected-box");
        selectedLabel.setMaxWidth(Double.MAX_VALUE);
        selectedLabel.setWrapText(true);
        Label kwhLabel = new Label("Energía consumida (kWh)");
        kwhLabel.getStyleClass().add("field-label");
        kwhField.setPromptText("Ej: 12,5");
        kwhBox.getChildren().addAll(kwhLabel, kwhField);
        kwhBox.setVisible(false);
        kwhBox.setManaged(false);
        billBox.getStyleClass().add("bill-box");
        payButton.getStyleClass().add("primary-button");
        payButton.setMaxWidth(Double.MAX_VALUE);
        payButton.setOnAction(event -> attempt(this::doExit));
        cancelButton.getStyleClass().add("danger-button");
        cancelButton.setMaxWidth(Double.MAX_VALUE);
        cancelButton.setOnAction(event -> attempt(this::doCancel));
        VBox exitCard = card("SALIDA · SE VA UN VEHÍCULO", exitPlate, selectedLabel, kwhBox, billBox, payButton, cancelButton);

        VBox column = new VBox(12, entryCard, exitCard);
        column.setPadding(new Insets(14));
        ScrollPane scroll = new ScrollPane(column);
        scroll.setFitToWidth(true);
        scroll.setPrefWidth(330);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("side-scroll");
        return scroll;
    }

    // ZONA CENTRAL: RESUMEN, PUESTOS Y TABLA
    private ScrollPane buildCenter() {
        // TARJETAS DE RESUMEN
        HBox stats = new HBox(12,
                statCard(insideValue, "Vehículos adentro"),
                statCard(freeCarsValue, "Puestos libres de carros"),
                statCard(freeMotorcyclesValue, "Puestos libres de motos"),
                statCard(collectedValue, "Recaudado hoy"));

        // BARRA DE PROGRESO DE LA META DEL DIA
        goalLabel.getStyleClass().add("goal-text");
        goalBar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(goalBar, Priority.ALWAYS);
        HBox goalBox = new HBox(12, goalLabel, goalBar);
        goalBox.setAlignment(Pos.CENTER_LEFT);
        goalBox.setPadding(new Insets(10, 14, 10, 14));
        goalBox.getStyleClass().add("goal-box");
        goalLabel.setMinWidth(Region.USE_PREF_SIZE);

        // MAPAS DE PUESTOS
        carCards.setPrefWrapLength(560);
        motorcycleCards.setPrefWrapLength(560);
        VBox carCard = card("CARROS Y CAMIONETAS · 40 PUESTOS",
                hint("Disponible = libre (toque para registrar entrada). Agotado = ocupado (toque para ver la cuenta y cobrar)."), carCards);
        VBox motorcycleCard = card("MOTOS · 25 PUESTOS", motorcycleCards);

        // TABLA DE VEHICULOS ADENTRO
        buildTable();
        VBox tableCard = card("VEHÍCULOS ADENTRO", table);
        table.setMinHeight(240);
        table.setPrefHeight(240);

        VBox center = new VBox(12, goalBox, stats, carCard, motorcycleCard, tableCard);
        center.setPadding(new Insets(14, 14, 14, 2));
        ScrollPane scroll = new ScrollPane(center);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("side-scroll");
        return scroll;
    }

    // COLUMNAS DE LA TABLA
    private void buildTable() {
        TableColumn<Ticket, String> idColumn = new TableColumn<>("Recibo");
        idColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getId()));
        TableColumn<Ticket, String> plateColumn = new TableColumn<>("Placa");
        plateColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getVehicle().getPlate()));
        TableColumn<Ticket, String> typeColumn = new TableColumn<>("Tipo");
        typeColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getVehicle().getType().getLabel()));
        TableColumn<Ticket, String> electricColumn = new TableColumn<>("Eléctrico");
        electricColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getVehicle().isElectric() ? "Sí" : "No"));
        TableColumn<Ticket, String> entryColumn = new TableColumn<>("Ingreso");
        entryColumn.setCellValueFactory(cell -> new SimpleStringProperty(DateUtils.format(cell.getValue().getEntryTime())));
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
        Label trust = new Label("🔒 Pago seguro     ↩ Devolución gratis     🚚 10 min gratis");
        trust.getStyleClass().add("trust-text");
        Region barSpacer = new Region();
        HBox.setHgrow(barSpacer, Priority.ALWAYS);
        HBox bar = new HBox(12, statusLabel, barSpacer, trust);
        bar.setAlignment(Pos.CENTER_LEFT);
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

        // HORA MANUAL SOLO CUANDO SE NECESITA
        useComputerTime.selectedProperty().addListener((observable, oldValue, selected) -> {
            manualTime.setVisible(!selected);
            manualTime.setManaged(!selected);
            if (!selected) {
                manualTime.setText(DateUtils.format(LocalDateTime.now()));
            }
            updateBill();
        });
        manualTime.textProperty().addListener((observable, oldText, newText) -> updateBill());

        // CAMPOS DE ENTRADA
        typeBox.valueProperty().addListener((observable, oldType, newType) -> {
            boolean pickup = newType == VehicleType.PICKUP;
            electricBox.setDisable(pickup);
            if (pickup) {
                electricBox.setSelected(false);
            }
        });

        // CAMBIOS EN LA SALIDA ACTUALIZAN TODO
        exitPlate.textProperty().addListener((observable, oldText, newText) -> updateSelection());
        kwhField.textProperty().addListener((observable, oldText, newText) -> updateBill());
    }

    // RELOJ DE LA PANTALLA
    private void startClock() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEE d MMM yyyy · HH:mm:ss", Locale.forLanguageTag("es-CO"));
        int[] seconds = {0};
        Timeline clock = new Timeline(new KeyFrame(Duration.ZERO, event -> {
            LocalDateTime now = LocalDateTime.now();
            clockLabel.setText(now.format(formatter));

            // OFERTA DEL DIA TERMINA A MEDIANOCHE
            java.time.Duration left = java.time.Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay());
            hoursBox.setText(String.format("%02d", left.toHours()));
            minutesBox.setText(String.format("%02d", left.toMinutesPart()));
            secondsBox.setText(String.format("%02d", left.toSecondsPart()));

            // CAMBIAR EL MENSAJE CADA 4 SEGUNDOS
            if (seconds[0] % 4 == 0) {
                announceLabel.setText(ANNOUNCEMENTS[(seconds[0] / 4) % ANNOUNCEMENTS.length]);
            }

            // CUENTA VIVA CADA 10 SEGUNDOS
            seconds[0]++;
            if (seconds[0] % 10 == 0 && useComputerTime.isSelected()) {
                updateBill();
            }
        }), new KeyFrame(Duration.seconds(1)));
        clock.setCycleCount(Timeline.INDEFINITE);
        clock.play();
    }

    // ACCION: BUSCAR UNA PLACA
    private void doSearch() throws Exception {
        String plate = searchField.getText();
        if (service.findActive(plate).isPresent()) {
            exitPlate.setText(utils.PlateValidator.normalize(plate));
            searchField.clear();
            setStatus("¡Encontrado! Revise la cuenta y pulse \"Cobrar y dar salida\".");
        } else {
            throw new exceptions.VehicleNotInsideException("No encontramos esa placa adentro del parqueadero.");
        }
    }

    // ACCION: REGISTRAR ENTRADA
    private void doEntry() throws Exception {
        Ticket ticket = service.registerEntry(typeBox.getValue(), entryPlate.getText(), electricBox.isSelected(), readTime());
        entryPlate.clear();
        electricBox.setSelected(false);
        refresh();
        entryPlate.requestFocus();
        setStatus(Phrases.entry(ticket.getVehicle().getPlate(), ticket.getId()));
    }

    // ACCION: COBRAR Y SALIR
    private void doExit() throws Exception {
        Bill bill = service.registerExit(exitPlate.getText(), kwhField.getText(), readTime());
        exitPlate.clear();
        kwhField.clear();
        refresh();
        showBill(bill, "COBRADO · RECIBO " + bill.ticketId());
        setStatus(Phrases.exit(bill.plate(), Money.format(bill.total())));
        offerSpin(bill);
    }

    // NOTIFICACION: POSIBLE DESCUENTO PARA EL CLIENTE
    private void offerSpin(Bill bill) {
        if (!spinEnabled) {
            return;
        }
        ButtonType yes = new ButtonType("🎡 ¡Quiero girar!", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType("Ahora no", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert offer = new Alert(Alert.AlertType.NONE, "🎁 " + bill.plate() + " acaba de pagar " + Money.format(bill.total())
                + ".\n\n🔥 ¡Posible descuento para el cliente!\n⚡ Tienes 1 giro GRATIS en la ruleta de descuentos.\n"
                + "⭐ Premios de hasta 50% OFF y parqueo GRATIS.\n\n¿Quieres intentar tu suerte?", yes, no);
        offer.setTitle("Parqueadero del Cacique de Temu");
        offer.setHeaderText("🔔 ¡Tienes una oferta especial!");
        style(offer);
        if (offer.showAndWait().orElse(no) == yes) {
            WheelDialog.show(getScene().getWindow(), getClass().getResource("/views/parking.css").toExternalForm());
            setStatus("¡Gracias por parquear con nosotros! Sigue intentando en tu próxima visita.");
        }
    }

    // PERMITIR O NO LA RULETA (PARA PRUEBAS)
    public void setSpinEnabled(boolean spinEnabled) {
        this.spinEnabled = spinEnabled;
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
        confirm.setTitle("Parqueadero del Cacique de Temu");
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
        // PEDIR EL DIA DEL CIERRE
        DatePicker picker = new DatePicker(LocalDate.now());
        picker.setConverter(dateConverter());
        picker.setMaxWidth(Double.MAX_VALUE);
        Label question = new Label("¿De qué día quiere el cierre?");
        ButtonType generate = new ButtonType("Generar cierre", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        Alert ask = new Alert(Alert.AlertType.CONFIRMATION);
        ask.setTitle("Parqueadero del Cacique de Temu");
        ask.setHeaderText("Cierre de caja");
        ask.getDialogPane().setContent(new VBox(8, question, picker));
        ask.getButtonTypes().setAll(generate, ButtonType.CANCEL);
        style(ask);
        if (ask.showAndWait().orElse(ButtonType.CANCEL) != generate) {
            return;
        }
        picker.setValue(picker.getConverter().fromString(picker.getEditor().getText()));

        // GENERAR Y MOSTRAR EL CIERRE
        ClosingReport report = service.generateClosing(picker.getValue());
        Alert result = new Alert(Alert.AlertType.INFORMATION, String.join("\n", report.lines()) + "\n\nGuardado en:\n" + report.file());
        result.setTitle("Parqueadero del Cacique de Temu");
        result.setHeaderText("¡Ajá! Cierre de caja listo");
        style(result);
        result.showAndWait();
        setStatus("Cierre de caja guardado en " + report.file().getFileName() + ".");
    }

    // FECHA COMO dd/MM/aaaa
    private StringConverter<LocalDate> dateConverter() {
        return new StringConverter<>() {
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
        };
    }

    // LEER LA HORA ELEGIDA
    private LocalDateTime readTime() throws InvalidTimeException {
        if (useComputerTime.isSelected()) {
            return LocalDateTime.now().withSecond(0).withNano(0);
        }
        return DateUtils.parseOrThrow(manualTime.getText());
    }

    // REFRESCAR NUMEROS, TABLA Y PUESTOS
    private void refresh() {
        active = service.getActiveTickets();
        assignSlots(carSlots, false);
        assignSlots(motorcycleSlots, true);
        table.setItems(FXCollections.observableArrayList(active));

        // NUMEROS DEL RESUMEN
        insideValue.setText(String.valueOf(active.size()));
        cartCount.setText(String.valueOf(active.size()));
        freeCarsValue.setText(String.valueOf(service.getFreeCarSpots()));
        freeMotorcyclesValue.setText(String.valueOf(service.getFreeMotorcycleSpots()));
        long collected = service.getCollectedOn(LocalDate.now());
        collectedValue.setText(Money.format(collected));
        goalBar.setProgress(Math.min(1.0, (double) collected / DAILY_GOAL));
        goalLabel.setText(collected >= DAILY_GOAL ? "🎉 ¡Meta del día lograda! " + Money.format(DAILY_GOAL)
                : "🎯 ¡Añade " + Money.format(DAILY_GOAL - collected) + " más para lograr la meta del día!");
        dashboard.update(service.getSummary(LocalDate.now()), demoMode);
        updateSelection();
    }

    // CAMBIAR ENTRE DATOS REALES Y DE EJEMPLO
    private void toggleDemo() throws Exception {
        service = provider.open(!demoMode);
        demoMode = !demoMode;
        exitPlate.clear();
        kwhField.clear();
        Arrays.fill(carSlots, null);
        Arrays.fill(motorcycleSlots, null);
        demoBanner.setVisible(demoMode);
        demoBanner.setManaged(demoMode);
        showHint(BILL_HINT);
        refresh();
        setStatus(demoMode ? "Mostrando 10 meses de datos de ejemplo. Nada de esto es real."
                : "De vuelta a los datos reales del parqueadero.");
    }

    // ACTUALIZAR TODO LO QUE DEPENDE DE LA PLACA
    private void updateSelection() {
        Ticket ticket = service.findActive(exitPlate.getText()).orElse(null);
        boolean found = ticket != null;
        boolean electric = found && ticket.getVehicle().isElectric();

        // MOSTRAR KWH SOLO SI ES ELECTRICO
        kwhBox.setVisible(electric);
        kwhBox.setManaged(electric);
        if (!electric) {
            kwhField.clear();
        }
        payButton.setDisable(!found);
        cancelButton.setDisable(!found);

        // MENSAJE DEL VEHICULO ELEGIDO
        if (found) {
            selectedLabel.setText(ticket.getVehicle().getPlate() + " · " + ticket.getVehicle().getType().getLabel()
                    + (electric ? " eléctrico" : "") + "\nEntró " + DateUtils.format(ticket.getEntryTime()));
        } else if (exitPlate.getText().isBlank()) {
            selectedLabel.setText("Ningún vehículo elegido");
        } else {
            selectedLabel.setText("Esa placa no está adentro del parqueadero.");
        }

        // SINCRONIZAR TABLA, PUESTOS Y CUENTA
        if (found) {
            table.getSelectionModel().select(ticket);
        } else {
            table.getSelectionModel().clearSelection();
        }
        drawSlots(carCards, carSlots, false);
        drawSlots(motorcycleCards, motorcycleSlots, true);
        updateBill();
    }

    // CALCULAR LA CUENTA EN VIVO
    private void updateBill() {
        if (service.findActive(exitPlate.getText()).isEmpty()) {
            if (billBox.getUserData() == null) {
                showHint(BILL_HINT);
            }
            return;
        }
        try {
            showBill(service.calculateBill(exitPlate.getText(), kwhField.getText(), readTime()), "CUENTA ACTUAL");
        } catch (ParkingException e) {
            showHint(e.getMessage());
        }
    }

    // MOSTRAR TEXTO GUIA EN LA CUENTA
    private void showHint(String text) {
        billBox.setUserData(null);
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("hint");
        billBox.getChildren().setAll(label);
    }

    // MOSTRAR EL DETALLE DE UNA CUENTA
    private void showBill(Bill bill, String heading) {
        billBox.setUserData(bill);
        Label title = new Label(heading);
        title.getStyleClass().add("card-title");
        billBox.getChildren().setAll(title);
        billBox.getChildren().add(row("Tiempo", describeMinutes(bill.minutes())));
        if (bill.fractions() == 0) {
            billBox.getChildren().add(row("Fracciones", "Gratis (10 min)"));
        } else {
            billBox.getChildren().add(row("Fracciones de 15 min", bill.fractions() + " (" + bill.nightFractions() + " nocturnas)"));
        }
        billBox.getChildren().add(row("Parqueo", Money.format(bill.parkingValue())));
        if (bill.discount() > 0) {
            billBox.getChildren().add(row("Descuento eléctrico", "-" + Money.format(bill.discount())));
        }
        if (bill.energyValue() > 0) {
            billBox.getChildren().add(row("Energía (" + bill.kwh() + " kWh)", Money.format(bill.energyValue())));
        }
        Label totalName = new Label("TOTAL");
        totalName.getStyleClass().add("bill-name");
        long original = bill.discount() > 0 ? bill.parkingValue() + bill.energyValue() : 0;
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox totalRow = new HBox(totalName, spacer, new PriceTag(bill.total(), original, true));
        totalRow.setAlignment(Pos.CENTER_LEFT);
        billBox.getChildren().add(totalRow);
    }

    // FILA DE NOMBRE Y VALOR
    private HBox row(String name, String value) {
        Label nameLabel = new Label(name);
        nameLabel.getStyleClass().add("bill-name");
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("bill-value");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return new HBox(nameLabel, spacer, valueLabel);
    }

    // MINUTOS COMO HORAS Y MINUTOS
    private String describeMinutes(long minutes) {
        return minutes < 60 ? minutes + " min" : minutes / 60 + " h " + minutes % 60 + " min";
    }

    // PUESTO ESTABLE POR PLACA
    private void assignSlots(String[] slots, boolean motorcycle) {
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

    // DIBUJAR LOS PUESTOS DE UN GRUPO
    private void drawSlots(FlowPane pane, String[] slots, boolean motorcycle) {
        Map<String, Ticket> byPlate = new HashMap<>();
        for (Ticket ticket : active) {
            byPlate.put(ticket.getVehicle().getPlate(), ticket);
        }
        String chosen = utils.PlateValidator.normalize(exitPlate.getText());
        int price = entities.Vehicle.create(motorcycle ? VehicleType.MOTORCYCLE : VehicleType.CAR, "AAA111", false).getFractionRate();
        pane.getChildren().clear();
        for (int index = 0; index < slots.length; index++) {
            String plate = slots[index];
            int number = index + 1;
            Ticket inside = plate == null ? null : byPlate.get(plate);
            String info = inside == null ? "" : "Entró " + inside.getEntryTime().format(DateTimeFormatter.ofPattern("HH:mm"));
            SlotCard disc = new SlotCard(number, plate, plate != null && plate.equals(chosen), motorcycle, price, info);
            if (plate != null) {
                Ticket ticket = byPlate.get(plate);
                Tooltip.install(disc, new Tooltip(plate + " · " + ticket.getVehicle().getType().getLabel()
                        + "\nEntró: " + DateUtils.format(ticket.getEntryTime()) + "\nToque para ver la cuenta y cobrar"));
                disc.setOnMouseClicked(event -> {
                    exitPlate.setText(plate);
                    setStatus("Elegido " + plate + ". Revise la cuenta y pulse \"Cobrar y dar salida\".");
                });
            } else {
                Tooltip.install(disc, new Tooltip("Puesto " + number + " libre\nToque para registrar una entrada"));
                disc.setOnMouseClicked(event -> chooseFreeSlot(number, motorcycle));
            }
            pane.getChildren().add(disc);
        }
    }

    // PUESTO LIBRE: PREPARAR LA ENTRADA
    private void chooseFreeSlot(int number, boolean motorcycle) {
        if (motorcycle) {
            typeBox.setValue(VehicleType.MOTORCYCLE);
        } else if (typeBox.getValue() == VehicleType.MOTORCYCLE) {
            typeBox.setValue(VehicleType.CAR);
        }
        entryPlate.requestFocus();
        setStatus("Puesto " + number + " libre. Escriba la placa y pulse Enter para registrar la entrada.");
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
        alert.setTitle("Parqueadero del Cacique de Temu");
        alert.setHeaderText(Phrases.errorTitle());
        style(alert);
        alert.showAndWait();
        setStatus(message);
    }

    // AVISO AL ABRIR LA APLICACION
    private void showStartupWarning() {
        String warning = service.getStartupWarning();
        if (warning != null && !warning.isBlank()) {
            Platform.runLater(() -> showError(warning));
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
    private VBox card(String title, Node... content) {
        Label heading = new Label(title);
        heading.getStyleClass().add("card-title");
        VBox box = new VBox(8, heading);
        box.getChildren().addAll(content);
        box.setPadding(new Insets(12));
        box.getStyleClass().add("card");
        return box;
    }

    // CREAR TEXTO DE AYUDA
    private Label hint(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("hint");
        return label;
    }

    // CREAR TARJETA DE RESUMEN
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

    // CREAR BOTON CON ESTILO
    private Button button(String text, String styleClass) {
        Button button = new Button(text);
        button.getStyleClass().add(styleClass);
        button.setMaxWidth(Double.MAX_VALUE);
        return button;
    }
}
