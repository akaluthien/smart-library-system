package com.smartlibrary.ui.views;

import com.smartlibrary.exception.BookingConflictException;
import com.smartlibrary.exception.LibraryException;
import com.smartlibrary.model.User;
import com.smartlibrary.model.Workspace;
import com.smartlibrary.model.WorkspaceBooking;
import com.smartlibrary.model.enums.BookingStatus;
import com.smartlibrary.model.enums.WorkspaceType;
import com.smartlibrary.service.WorkspaceService;
import com.smartlibrary.ui.components.BadgeFactory;
import com.smartlibrary.ui.components.IconFactory;
import com.smartlibrary.ui.components.ToastManager;
import com.smartlibrary.util.AlertUtil;
import com.smartlibrary.util.AsyncTaskUtil;
import com.smartlibrary.util.DateTimeUtil;
import com.smartlibrary.util.SessionManager;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class WorkspaceBookingView extends VBox {

    private final WorkspaceService workspaceService;

    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final ComboBox<LocalTime> startTimeCombo = new ComboBox<>();
    private final ComboBox<LocalTime> endTimeCombo = new ComboBox<>();
    private final ComboBox<Object> typeCombo = new ComboBox<>();
    private final TextField noteField = new TextField();

    private final Button mapModeBtn = new Button("Görsel Harita");
    private final Button listModeBtn = new Button("Tablo");
    private boolean mapMode = true;

    private final VBox floorMapContainer = new VBox(16);
    private final TableView<Workspace> workspaceTable = new TableView<>();
    private final StackPane availabilityContent = new StackPane();
    private final List<Button> slotChips = new ArrayList<>();

    private final ObservableList<Workspace> availableItems = FXCollections.observableArrayList();
    private final ObservableList<WorkspaceBooking> myBookingItems = FXCollections.observableArrayList();

    public WorkspaceBookingView(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
        setSpacing(16);

        initTimeSelectors();

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        tabPane.getTabs().addAll(
                new Tab("Müsait Alan Ara & Randevu Al", buildSearchAndBookTab()),
                new Tab("Randevularım & Check-in", buildMyBookingsTab())
        );

        getChildren().add(tabPane);

        searchAvailable();
        loadMyBookings();
    }

    private void initTimeSelectors() {
        List<LocalTime> times = new ArrayList<>();
        LocalTime t = LocalTime.of(8, 0);
        while (!t.isAfter(LocalTime.of(23, 0))) {
            times.add(t);
            if (t.equals(LocalTime.of(23, 0))) {
                break;
            }
            t = t.plusMinutes(30);
        }
        startTimeCombo.getItems().addAll(times.subList(0, times.size() - 1));
        endTimeCombo.getItems().addAll(times.subList(1, times.size()));

        LocalTime nextSlot = LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0);
        if (nextSlot.isBefore(LocalTime.of(8, 0)) || nextSlot.isAfter(LocalTime.of(21, 0))) {
            datePicker.setValue(LocalDate.now().plusDays(1));
            startTimeCombo.setValue(LocalTime.of(10, 0));
            endTimeCombo.setValue(LocalTime.of(12, 0));
        } else {
            startTimeCombo.setValue(nextSlot);
            endTimeCombo.setValue(nextSlot.plusHours(2).isAfter(LocalTime.of(23, 0))
                    ? LocalTime.of(23, 0) : nextSlot.plusHours(2));
        }

        typeCombo.getItems().add("Tüm Alan Tipleri");
        typeCombo.getItems().addAll((Object[]) WorkspaceType.values());
        typeCombo.getSelectionModel().selectFirst();
    }

    private VBox buildSearchAndBookTab() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(12, 0, 0, 0));

        VBox filterCard = new VBox(10);
        filterCard.getStyleClass().add("card");

        HBox headerRow = new HBox(10);
        headerRow.setAlignment(Pos.CENTER_LEFT);
        Label filterTitle = new Label("Tarih, Saat Aralığı ve Alan Tipine Göre Filtrele");
        filterTitle.getStyleClass().add("card-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        mapModeBtn.setGraphic(IconFactory.create(IconFactory.Icon.GRID, 13));
        mapModeBtn.getStyleClass().addAll("segmented-btn", "segmented-btn-active");
        mapModeBtn.setOnAction(e -> switchViewMode(true));

        listModeBtn.setGraphic(IconFactory.create(IconFactory.Icon.LIST, 13));
        listModeBtn.getStyleClass().add("segmented-btn");
        listModeBtn.setOnAction(e -> switchViewMode(false));

        HBox modeToggle = new HBox(4, mapModeBtn, listModeBtn);
        modeToggle.getStyleClass().add("segmented-bar");
        headerRow.getChildren().addAll(filterTitle, spacer, modeToggle);

        datePicker.setPrefWidth(145);
        startTimeCombo.setPrefWidth(95);
        endTimeCombo.setPrefWidth(95);
        typeCombo.setPrefWidth(170);
        noteField.setPromptText("Randevu notu (opsiyonel, örn. Tez çalışması)");
        HBox.setHgrow(noteField, Priority.ALWAYS);

        Button searchBtn = new Button("Müsaitleri Listele");
        searchBtn.setGraphic(IconFactory.create(IconFactory.Icon.SEARCH, 13));
        searchBtn.getStyleClass().add("btn-primary");
        searchBtn.setOnAction(e -> {
            clearSlotChipSelection();
            searchAvailable();
        });

        HBox row1 = new HBox(10,
                labeledInline("Tarih:", datePicker),
                labeledInline("Başlangıç:", startTimeCombo),
                labeledInline("Bitiş:", endTimeCombo),
                labeledInline("Alan Tipi:", typeCombo),
                searchBtn
        );
        row1.setAlignment(Pos.CENTER_LEFT);

        HBox quickSlotsRow = new HBox(8);
        quickSlotsRow.setAlignment(Pos.CENTER_LEFT);
        Label quickLbl = new Label("Hızlı Saat:");
        quickLbl.getStyleClass().add("field-label");
        quickSlotsRow.getChildren().add(quickLbl);
        addSlotChip(quickSlotsRow, "09:00", "11:00");
        addSlotChip(quickSlotsRow, "11:00", "13:00");
        addSlotChip(quickSlotsRow, "14:00", "16:00");
        addSlotChip(quickSlotsRow, "16:00", "18:00");
        addSlotChip(quickSlotsRow, "18:00", "20:00");

        HBox row2 = new HBox(10, labeledInline("Not:", noteField));
        row2.setAlignment(Pos.CENTER_LEFT);

        filterCard.getChildren().addAll(headerRow, row1, quickSlotsRow, row2);

        VBox contentCard = new VBox(12);
        contentCard.getStyleClass().add("card");
        VBox.setVgrow(contentCard, Priority.ALWAYS);

        configureWorkspaceTable();
        availabilityContent.getChildren().setAll(floorMapContainer);
        VBox.setVgrow(availabilityContent, Priority.ALWAYS);

        contentCard.getChildren().add(availabilityContent);
        root.getChildren().addAll(filterCard, contentCard);
        return root;
    }

    private void addSlotChip(HBox container, String startStr, String endStr) {
        LocalTime s = LocalTime.parse(startStr);
        LocalTime e = LocalTime.parse(endStr);
        Button chip = new Button(startStr + " – " + endStr);
        chip.getStyleClass().add("slot-chip");
        chip.setOnAction(ev -> {
            clearSlotChipSelection();
            chip.getStyleClass().add("slot-chip-active");
            startTimeCombo.setValue(s);
            endTimeCombo.setValue(e);
            searchAvailable();
        });
        slotChips.add(chip);
        container.getChildren().add(chip);
    }

    private void clearSlotChipSelection() {
        for (Button c : slotChips) {
            c.getStyleClass().remove("slot-chip-active");
        }
    }

    private void switchViewMode(boolean toMapMode) {
        this.mapMode = toMapMode;
        mapModeBtn.getStyleClass().remove("segmented-btn-active");
        listModeBtn.getStyleClass().remove("segmented-btn-active");
        if (toMapMode) {
            mapModeBtn.getStyleClass().add("segmented-btn-active");
            availabilityContent.getChildren().setAll(floorMapContainer);
            renderFloorMap();
        } else {
            listModeBtn.getStyleClass().add("segmented-btn-active");
            availabilityContent.getChildren().setAll(workspaceTable);
        }
    }

    private void configureWorkspaceTable() {
        workspaceTable.setItems(availableItems);
        workspaceTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        workspaceTable.setPlaceholder(new Label("Seçilen saat aralığında müsait çalışma alanı bulunamadı."));
        workspaceTable.setPrefHeight(400);

        TableColumn<Workspace, String> codeCol = new TableColumn<>("Kod");
        codeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCode()));
        codeCol.setMaxWidth(85);
        codeCol.setMinWidth(70);

        TableColumn<Workspace, String> nameCol = new TableColumn<>("Alan Adı");
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        nameCol.setMinWidth(160);

        TableColumn<Workspace, String> typeCol = new TableColumn<>("Tip");
        typeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getType().getLabel()));

        TableColumn<Workspace, String> floorCol = new TableColumn<>("Kat / Konum");
        floorCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFloor()));

        TableColumn<Workspace, String> capCol = new TableColumn<>("Kapasite");
        capCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCapacity() + " Kişi"));
        capCol.setMaxWidth(95);

        TableColumn<Workspace, String> featCol = new TableColumn<>("Özellikler");
        featCol.setCellValueFactory(c -> {
            Workspace w = c.getValue();
            List<String> feats = new ArrayList<>();
            if (w.isHasPowerOutlet()) feats.add("Priz");
            if (w.isHasWhiteboard()) feats.add("Akıllı Tahta");
            return new SimpleStringProperty(feats.isEmpty() ? "Standart" : String.join(", ", feats));
        });

        TableColumn<Workspace, Workspace> actionCol = new TableColumn<>("İşlem");
        actionCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        actionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Workspace ws, boolean empty) {
                super.updateItem(ws, empty);
                if (empty || ws == null) {
                    setGraphic(null);
                    return;
                }
                Button bookBtn = new Button("Randevu Al");
                bookBtn.getStyleClass().addAll("btn-success", "btn-sm");
                bookBtn.setOnAction(e -> handleCreateBooking(ws));
                setGraphic(bookBtn);
            }
        });

        workspaceTable.getColumns().addAll(List.of(codeCol, nameCol, typeCol, floorCol, capCol, featCol, actionCol));
    }

    private void renderFloorMap() {
        floorMapContainer.getChildren().clear();
        if (availableItems.isEmpty()) {
            Label empty = new Label("Seçilen tarih ve saat aralığında müsait çalışma alanı bulunamadı.");
            empty.getStyleClass().add("page-subtitle");
            empty.setPadding(new Insets(24));
            floorMapContainer.getChildren().add(empty);
            return;
        }

        Map<String, List<Workspace>> byFloor = new LinkedHashMap<>();
        for (Workspace ws : availableItems) {
            String floor = ws.getFloor() != null ? ws.getFloor() : "Diğer";
            byFloor.computeIfAbsent(floor, k -> new ArrayList<>()).add(ws);
        }

        for (Map.Entry<String, List<Workspace>> entry : byFloor.entrySet()) {
            HBox floorHeader = new HBox(8);
            floorHeader.setAlignment(Pos.CENTER_LEFT);
            Label floorTitle = new Label(entry.getKey());
            floorTitle.getStyleClass().add("floor-header-label");
            Label countBadge = BadgeFactory.create(entry.getValue().size() + " Müsait", "badge-success");
            floorHeader.getChildren().addAll(
                    IconFactory.create(IconFactory.Icon.BUILDING, 15, "icon-accent"),
                    floorTitle,
                    countBadge
            );

            FlowPane grid = new FlowPane(12, 12);
            for (Workspace ws : entry.getValue()) {
                grid.getChildren().add(buildSeatCard(ws));
            }
            floorMapContainer.getChildren().addAll(floorHeader, grid);
        }
    }

    private VBox buildSeatCard(Workspace ws) {
        VBox card = new VBox(10);
        card.getStyleClass().add("seat-card");
        card.setPrefWidth(260);
        card.setMinWidth(245);
        card.setMaxWidth(285);

        Label codePill = new Label(ws.getCode());
        codePill.getStyleClass().add("seat-code-pill");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label typeLbl = BadgeFactory.create(ws.getType().getLabel(), "badge-info");
        HBox topRow = new HBox(8, codePill, spacer, typeLbl);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label nameLbl = new Label(ws.getName());
        nameLbl.getStyleClass().add("book-card-title");
        nameLbl.setWrapText(true);

        String descText = (ws.getDescription() != null && !ws.getDescription().isBlank())
                ? ws.getDescription()
                : ws.getFloor();
        Label descLbl = new Label(descText);
        descLbl.getStyleClass().add("stat-subtitle");
        descLbl.setWrapText(true);
        descLbl.setMinHeight(32);

        HBox featuresRow = new HBox(6);
        featuresRow.setAlignment(Pos.CENTER_LEFT);
        featuresRow.getChildren().add(featureChip(IconFactory.Icon.USERS, ws.getCapacity() + " Kişi"));
        if (ws.isHasPowerOutlet()) {
            featuresRow.getChildren().add(featureChip(IconFactory.Icon.BOLT, "Priz"));
        }
        if (ws.isHasWhiteboard()) {
            featuresRow.getChildren().add(featureChip(IconFactory.Icon.BOARD, "Tahta"));
        }

        Button bookBtn = new Button("Randevu Al");
        bookBtn.setGraphic(IconFactory.create(IconFactory.Icon.CHECK, 13));
        bookBtn.getStyleClass().addAll("btn-success", "btn-sm");
        bookBtn.setMaxWidth(Double.MAX_VALUE);
        bookBtn.setOnAction(e -> handleCreateBooking(ws));

        card.getChildren().addAll(topRow, nameLbl, descLbl, featuresRow, bookBtn);
        return card;
    }

    private HBox featureChip(IconFactory.Icon icon, String label) {
        HBox chip = new HBox(4, IconFactory.create(icon, 11), new Label(label));
        chip.getStyleClass().add("seat-feature-chip");
        chip.setAlignment(Pos.CENTER_LEFT);
        return chip;
    }

    private VBox buildMyBookingsTab() {
        VBox root = new VBox(12);
        root.setPadding(new Insets(12, 0, 0, 0));

        VBox card = new VBox(12);
        card.getStyleClass().add("card");
        VBox.setVgrow(card, Priority.ALWAYS);

        HBox topRow = new HBox(10);
        topRow.setAlignment(Pos.CENTER_LEFT);

        HBox info = new HBox(8);
        info.getStyleClass().add("info-strip");
        info.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label infoLbl = new Label("Kural: Randevu saatinden en erken 15 dk önce Check-in yapabilirsiniz. Başlangıçtan 15 dk geçmesine rağmen check-in yapılmazsa randevunuz 'Gelmedi' olarak işaretlenir ve alan diğer üyelere açılır.");
        infoLbl.getStyleClass().add("info-strip-text");
        infoLbl.setWrapText(true);
        info.getChildren().addAll(IconFactory.create(IconFactory.Icon.INFO, 15, "icon-accent"), infoLbl);

        Button refreshBtn = new Button("Listeyi Yenile");
        refreshBtn.setGraphic(IconFactory.create(IconFactory.Icon.REFRESH, 13));
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> loadMyBookings());

        topRow.getChildren().addAll(info, refreshBtn);

        TableView<WorkspaceBooking> table = new TableView<>(myBookingItems);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Henüz çalışma alanı randevunuz bulunmuyor."));
        table.setPrefHeight(440);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<WorkspaceBooking, String> dateCol = new TableColumn<>("Tarih");
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.formatDate(c.getValue().getBookingDate())));
        dateCol.setMaxWidth(105);

        TableColumn<WorkspaceBooking, String> timeCol = new TableColumn<>("Saat Aralığı");
        timeCol.setCellValueFactory(c -> new SimpleStringProperty(
                DateTimeUtil.formatTime(c.getValue().getStartTime()) + " - " + DateTimeUtil.formatTime(c.getValue().getEndTime())));
        timeCol.setMaxWidth(125);

        TableColumn<WorkspaceBooking, String> wsCol = new TableColumn<>("Alan");
        wsCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getWorkspaceCode() + " - " + c.getValue().getWorkspaceName()));
        wsCol.setMinWidth(180);

        TableColumn<WorkspaceBooking, String> typeCol = new TableColumn<>("Tip");
        typeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getWorkspaceType().getLabel()));

        TableColumn<WorkspaceBooking, BookingStatus> statusCol = new TableColumn<>("Durum");
        statusCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getStatus()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BookingStatus status, boolean empty) {
                super.updateItem(status, empty);
                setGraphic(empty || status == null ? null : BadgeFactory.forBookingStatus(status));
            }
        });

        TableColumn<WorkspaceBooking, WorkspaceBooking> actionCol = new TableColumn<>("İşlemler");
        actionCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        actionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(WorkspaceBooking booking, boolean empty) {
                super.updateItem(booking, empty);
                if (empty || booking == null || booking.getStatus() != BookingStatus.BOOKED) {
                    setGraphic(null);
                    return;
                }
                Button checkInBtn = new Button("Check-in Yap");
                checkInBtn.getStyleClass().addAll("btn-success", "btn-sm");
                checkInBtn.setOnAction(e -> handleCheckIn(booking));

                Button cancelBtn = new Button("İptal Et");
                cancelBtn.getStyleClass().addAll("btn-danger", "btn-sm");
                cancelBtn.setOnAction(e -> handleCancel(booking));

                HBox box = new HBox(6, checkInBtn, cancelBtn);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
            }
        });
        actionCol.setMinWidth(185);

        table.getColumns().addAll(List.of(dateCol, timeCol, wsCol, typeCol, statusCol, actionCol));
        card.getChildren().addAll(topRow, table);
        root.getChildren().add(card);
        return root;
    }

    private HBox labeledInline(String text, javafx.scene.Node control) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("field-label");
        HBox box = new HBox(6, lbl, control);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private void searchAvailable() {
        LocalDate date = datePicker.getValue();
        LocalTime start = startTimeCombo.getValue();
        LocalTime end = endTimeCombo.getValue();
        Object selType = typeCombo.getValue();
        WorkspaceType type = (selType instanceof WorkspaceType wt) ? wt : null;

        AsyncTaskUtil.runAsync(
                () -> workspaceService.getAvailableWorkspaces(date, start, end, type),
                list -> {
                    availableItems.setAll(list);
                    if (mapMode) {
                        renderFloorMap();
                    }
                },
                ex -> {
                    if (ex instanceof LibraryException) {
                        AlertUtil.showWarning("Filtre Uyarısı", ex.getMessage());
                    } else {
                        AlertUtil.showError("Sorgu Hatası", ex.getMessage());
                    }
                }
        );
    }

    private void loadMyBookings() {
        User current = SessionManager.getInstance().getCurrentUser();
        if (current == null) {
            return;
        }
        long userId = current.getId();
        AsyncTaskUtil.runAsync(
                () -> workspaceService.getUserBookings(userId),
                myBookingItems::setAll,
                ex -> AlertUtil.showError("Randevu Yükleme Hatası", ex.getMessage())
        );
    }

    private void handleCreateBooking(Workspace ws) {
        User current = SessionManager.getInstance().getCurrentUser();
        if (current == null) {
            return;
        }
        LocalDate date = datePicker.getValue();
        LocalTime start = startTimeCombo.getValue();
        LocalTime end = endTimeCombo.getValue();
        String notes = noteField.getText();

        if (!AlertUtil.showConfirm("Randevu Onayı",
                ws.getCode() + " - " + ws.getName()
                        + "\nTarih: " + DateTimeUtil.formatDate(date)
                        + "\nSaat: " + DateTimeUtil.formatTime(start) + " - " + DateTimeUtil.formatTime(end)
                        + "\n\nRandevuyu onaylıyor musunuz?")) {
            return;
        }

        AsyncTaskUtil.runAsyncVoid(
                () -> workspaceService.createBooking(current.getId(), ws.getId(), date, start, end, notes),
                () -> {
                    ToastManager.showSuccess("Randevu Oluşturuldu",
                            ws.getCode() + " (" + DateTimeUtil.formatDate(date) + " "
                                    + DateTimeUtil.formatTime(start) + "-" + DateTimeUtil.formatTime(end) + ")");
                    searchAvailable();
                    loadMyBookings();
                },
                ex -> {
                    if (ex instanceof BookingConflictException) {
                        AlertUtil.showWarning("Zaman Çakışması", ex.getMessage());
                        searchAvailable();
                    } else {
                        AlertUtil.showError("Randevu Oluşturulamadı", ex.getMessage());
                    }
                }
        );
    }

    private void handleCheckIn(WorkspaceBooking booking) {
        User current = SessionManager.getInstance().getCurrentUser();
        AsyncTaskUtil.runAsyncVoid(
                () -> workspaceService.checkIn(booking.getId(), current),
                () -> {
                    ToastManager.showSuccess("Check-in Başarılı",
                            booking.getWorkspaceCode() + " için girişiniz onaylandı. İyi çalışmalar!");
                    loadMyBookings();
                },
                ex -> {
                    AlertUtil.showWarning("Check-in Yapılamadı", ex.getMessage());
                    loadMyBookings();
                }
        );
    }

    private void handleCancel(WorkspaceBooking booking) {
        User current = SessionManager.getInstance().getCurrentUser();
        if (!AlertUtil.showConfirm("Randevu İptali",
                booking.getWorkspaceCode() + " (" + DateTimeUtil.formatDate(booking.getBookingDate()) + " "
                        + DateTimeUtil.formatTime(booking.getStartTime()) + ") randevusunu iptal etmek istiyor musunuz?")) {
            return;
        }
        AsyncTaskUtil.runAsyncVoid(
                () -> workspaceService.cancelBooking(booking.getId(), current),
                () -> {
                    ToastManager.showInfo("İptal Edildi", booking.getWorkspaceCode() + " randevunuz iptal edildi.");
                    searchAvailable();
                    loadMyBookings();
                },
                ex -> AlertUtil.showError("İptal Hatası", ex.getMessage())
        );
    }
}
