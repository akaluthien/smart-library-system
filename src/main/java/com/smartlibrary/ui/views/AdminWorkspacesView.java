package com.smartlibrary.ui.views;

import com.smartlibrary.exception.LibraryException;
import com.smartlibrary.model.User;
import com.smartlibrary.model.Workspace;
import com.smartlibrary.model.WorkspaceBooking;
import com.smartlibrary.model.enums.BookingStatus;
import com.smartlibrary.model.enums.WorkspaceStatus;
import com.smartlibrary.model.enums.WorkspaceType;
import com.smartlibrary.service.WorkspaceService;
import com.smartlibrary.ui.ThemeManager;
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
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;

public class AdminWorkspacesView extends VBox {

    private final WorkspaceService workspaceService;

    private final TableView<Workspace> wsTable = new TableView<>();
    private final ObservableList<Workspace> wsItems = FXCollections.observableArrayList();

    private final ComboBox<Object> bookingStatusCombo = new ComboBox<>();
    private final DatePicker bookingDateFilter = new DatePicker();
    private final ObservableList<WorkspaceBooking> bookingItems = FXCollections.observableArrayList();

    public AdminWorkspacesView(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
        setSpacing(16);

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        tabPane.getTabs().addAll(
                new Tab("Çalışma Masaları & Odalar", buildWorkspacesTab()),
                new Tab("Tüm Randevular", buildBookingsTab())
        );

        getChildren().add(tabPane);
        loadWorkspaces();
        loadBookings();
    }

    private VBox buildWorkspacesTab() {
        VBox root = new VBox(12);
        root.setPadding(new Insets(12, 0, 0, 0));

        VBox card = new VBox(12);
        card.getStyleClass().add("card");
        VBox.setVgrow(card, Priority.ALWAYS);

        Button addBtn = new Button("Yeni Alan Ekle");
        addBtn.setGraphic(IconFactory.create(IconFactory.Icon.PLUS, 13));
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> openWorkspaceDialog(null));

        Button editBtn = new Button("Düzenle");
        editBtn.setGraphic(IconFactory.create(IconFactory.Icon.EDIT, 13));
        editBtn.getStyleClass().add("btn-secondary");
        editBtn.setOnAction(e -> {
            Workspace sel = wsTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                AlertUtil.showWarning("Seçim Gerekli", "Lütfen düzenlemek için bir çalışma alanı seçin.");
                return;
            }
            openWorkspaceDialog(sel);
        });

        Button deleteBtn = new Button("Sil");
        deleteBtn.setGraphic(IconFactory.create(IconFactory.Icon.TRASH, 13));
        deleteBtn.getStyleClass().add("btn-danger");
        deleteBtn.setOnAction(e -> handleDeleteWorkspace());

        Button refreshBtn = new Button("Yenile");
        refreshBtn.setGraphic(IconFactory.create(IconFactory.Icon.REFRESH, 13));
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> loadWorkspaces());

        HBox toolbar = new HBox(10, addBtn, editBtn, deleteBtn, refreshBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        wsTable.setItems(wsItems);
        wsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        wsTable.setPrefHeight(470);
        VBox.setVgrow(wsTable, Priority.ALWAYS);

        TableColumn<Workspace, String> codeCol = new TableColumn<>("Kod");
        codeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCode()));
        codeCol.setMaxWidth(90);

        TableColumn<Workspace, String> nameCol = new TableColumn<>("Adı");
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        nameCol.setMinWidth(160);

        TableColumn<Workspace, String> typeCol = new TableColumn<>("Tip");
        typeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getType().getLabel()));

        TableColumn<Workspace, String> floorCol = new TableColumn<>("Kat / Konum");
        floorCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFloor()));

        TableColumn<Workspace, String> capCol = new TableColumn<>("Kapasite");
        capCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getCapacity())));
        capCol.setMaxWidth(85);

        TableColumn<Workspace, WorkspaceStatus> statusCol = new TableColumn<>("Durum");
        statusCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getStatus()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(WorkspaceStatus status, boolean empty) {
                super.updateItem(status, empty);
                setGraphic(empty || status == null ? null : BadgeFactory.forWorkspaceStatus(status));
            }
        });

        TableColumn<Workspace, Workspace> actionCol = new TableColumn<>("Bakım Durumu");
        actionCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        actionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Workspace ws, boolean empty) {
                super.updateItem(ws, empty);
                if (empty || ws == null) {
                    setGraphic(null);
                    return;
                }
                boolean isActive = ws.getStatus() == WorkspaceStatus.ACTIVE;
                Button toggleBtn = new Button(isActive ? "Bakıma Al" : "Aktifleştir");
                toggleBtn.getStyleClass().addAll(isActive ? "btn-warning" : "btn-success", "btn-sm");
                toggleBtn.setOnAction(e -> handleToggleMaintenance(ws));
                setGraphic(toggleBtn);
            }
        });

        wsTable.getColumns().addAll(List.of(codeCol, nameCol, typeCol, floorCol, capCol, statusCol, actionCol));
        card.getChildren().addAll(toolbar, wsTable);
        root.getChildren().add(card);
        return root;
    }

    private VBox buildBookingsTab() {
        VBox root = new VBox(12);
        root.setPadding(new Insets(12, 0, 0, 0));

        VBox card = new VBox(12);
        card.getStyleClass().add("card");
        VBox.setVgrow(card, Priority.ALWAYS);

        bookingStatusCombo.getItems().add("Tüm Durumlar");
        bookingStatusCombo.getItems().addAll((Object[]) BookingStatus.values());
        bookingStatusCombo.getSelectionModel().selectFirst();
        bookingStatusCombo.setOnAction(e -> loadBookings());

        bookingDateFilter.setPromptText("Tarih filtresi (opsiyonel)");
        bookingDateFilter.setOnAction(e -> loadBookings());

        Button clearFilterBtn = new Button("Filtreyi Temizle");
        clearFilterBtn.getStyleClass().add("btn-secondary");
        clearFilterBtn.setOnAction(e -> {
            bookingStatusCombo.getSelectionModel().selectFirst();
            bookingDateFilter.setValue(null);
            loadBookings();
        });

        Button noShowBtn = new Button("Gelmeyenleri Kontrol Et");
        noShowBtn.setGraphic(IconFactory.create(IconFactory.Icon.CLOCK, 13));
        noShowBtn.getStyleClass().add("btn-warning");
        noShowBtn.setOnAction(e -> AsyncTaskUtil.runAsync(
                workspaceService::processNoShows,
                updated -> {
                    ToastManager.showInfo("Kontrol Tamamlandı",
                            updated > 0
                                    ? updated + " adet check-in yapılmamış randevu 'Gelmedi' olarak işaretlendi."
                                    : "Süresi geçmiş check-in yapılmamış randevu bulunamadı.");
                    loadBookings();
                },
                ex -> AlertUtil.showError("Kontrol Hatası", ex.getMessage())
        ));

        HBox toolbar = new HBox(10, bookingStatusCombo, bookingDateFilter, clearFilterBtn, noShowBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        TableView<WorkspaceBooking> table = new TableView<>(bookingItems);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(470);
        table.setPlaceholder(new Label("Randevu kaydı bulunamadı."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<WorkspaceBooking, String> dateCol = new TableColumn<>("Tarih");
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.formatDate(c.getValue().getBookingDate())));
        dateCol.setMaxWidth(100);

        TableColumn<WorkspaceBooking, String> timeCol = new TableColumn<>("Saat");
        timeCol.setCellValueFactory(c -> new SimpleStringProperty(
                DateTimeUtil.formatTime(c.getValue().getStartTime()) + " - " + DateTimeUtil.formatTime(c.getValue().getEndTime())));
        timeCol.setMaxWidth(115);

        TableColumn<WorkspaceBooking, String> wsCol = new TableColumn<>("Alan");
        wsCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getWorkspaceCode() + " - " + c.getValue().getWorkspaceName()));

        TableColumn<WorkspaceBooking, String> userCol = new TableColumn<>("Üye");
        userCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUserName()));

        TableColumn<WorkspaceBooking, BookingStatus> statusCol = new TableColumn<>("Durum");
        statusCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getStatus()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BookingStatus status, boolean empty) {
                super.updateItem(status, empty);
                setGraphic(empty || status == null ? null : BadgeFactory.forBookingStatus(status));
            }
        });

        TableColumn<WorkspaceBooking, WorkspaceBooking> actionCol = new TableColumn<>("İşlem");
        actionCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        actionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(WorkspaceBooking b, boolean empty) {
                super.updateItem(b, empty);
                if (empty || b == null || b.getStatus() != BookingStatus.BOOKED) {
                    setGraphic(null);
                    return;
                }
                User admin = SessionManager.getInstance().getCurrentUser();
                Button checkInBtn = new Button("Check-in");
                checkInBtn.getStyleClass().addAll("btn-success", "btn-sm");
                checkInBtn.setOnAction(e -> AsyncTaskUtil.runAsyncVoid(
                        () -> workspaceService.checkIn(b.getId(), admin),
                        () -> {
                            ToastManager.showSuccess("Check-in Onaylandı",
                                    b.getWorkspaceCode() + " randevusu için check-in kaydedildi.");
                            loadBookings();
                        },
                        ex -> {
                            if (ex instanceof LibraryException) {
                                AlertUtil.showWarning("Check-in Uyarısı", ex.getMessage());
                            } else {
                                AlertUtil.showError("Check-in Hatası", ex.getMessage());
                            }
                            loadBookings();
                        }
                ));

                Button cancelBtn = new Button("İptal");
                cancelBtn.getStyleClass().addAll("btn-danger", "btn-sm");
                cancelBtn.setOnAction(e -> {
                    if (!AlertUtil.showConfirm("Randevu İptali Onayı",
                            b.getUserName() + " kullanıcısının " + b.getWorkspaceCode() + " ("
                                    + DateTimeUtil.formatDate(b.getBookingDate()) + " "
                                    + DateTimeUtil.formatTime(b.getStartTime()) + ") randevusunu iptal etmek istiyor musunuz?")) {
                        return;
                    }
                    AsyncTaskUtil.runAsyncVoid(
                            () -> workspaceService.cancelBooking(b.getId(), admin),
                            () -> {
                                ToastManager.showInfo("İptal Edildi", b.getWorkspaceCode() + " randevusu iptal edildi.");
                                loadBookings();
                            },
                            ex -> AlertUtil.showError("İptal Hatası", ex.getMessage())
                    );
                });

                HBox box = new HBox(6, checkInBtn, cancelBtn);
                setGraphic(box);
            }
        });

        table.getColumns().addAll(List.of(dateCol, timeCol, wsCol, userCol, statusCol, actionCol));
        card.getChildren().addAll(toolbar, table);
        root.getChildren().add(card);
        return root;
    }

    private void loadWorkspaces() {
        AsyncTaskUtil.runAsync(
                workspaceService::getAllWorkspaces,
                wsItems::setAll,
                ex -> AlertUtil.showError("Çalışma Alanları Hatası", ex.getMessage())
        );
    }

    private void loadBookings() {
        Object sel = bookingStatusCombo.getValue();
        BookingStatus status = (sel instanceof BookingStatus bs) ? bs : null;
        LocalDate dateFilter = bookingDateFilter.getValue();
        AsyncTaskUtil.runAsync(
                () -> workspaceService.getAllBookings(status, dateFilter),
                bookingItems::setAll,
                ex -> AlertUtil.showError("Randevu Listesi Hatası", ex.getMessage())
        );
    }

    private void handleToggleMaintenance(Workspace ws) {
        if (ws.getStatus() == WorkspaceStatus.ACTIVE) {
            AsyncTaskUtil.runAsync(
                    () -> workspaceService.getBookedBookingsCountForWorkspace(ws.getId()),
                    bookedCount -> {
                        String msg = ws.getCode() + " - " + ws.getName() + " alanını bakıma almak istiyor musunuz?";
                        if (bookedCount > 0) {
                            msg += "\n\nUyarı: Bu alan için " + bookedCount
                                    + " adet yaklaşan randevu otomatik olarak iptal edilecektir.";
                        }
                        if (!AlertUtil.showConfirm("Bakıma Alma Onayı", msg)) {
                            return;
                        }
                        executeToggleMaintenance(ws);
                    },
                    ex -> AlertUtil.showError("Kontrol Hatası", ex.getMessage())
            );
        } else {
            if (!AlertUtil.showConfirm("Aktifleştirme Onayı",
                    ws.getCode() + " - " + ws.getName() + " alanını tekrar aktif etmek istiyor musunuz?")) {
                return;
            }
            executeToggleMaintenance(ws);
        }
    }

    private void executeToggleMaintenance(Workspace ws) {
        AsyncTaskUtil.runAsync(
                () -> workspaceService.toggleWorkspaceMaintenance(ws.getId(), ws.getStatus()),
                cancelledCount -> {
                    if (cancelledCount > 0) {
                        ToastManager.showInfo("Bakıma Alındı",
                                ws.getCode() + " bakıma alındı ve " + cancelledCount + " adet yaklaşan randevu iptal edildi.");
                    } else {
                        ToastManager.showSuccess("Durum Güncellendi", ws.getCode() + " çalışma alanı durumu güncellendi.");
                    }
                    loadWorkspaces();
                    loadBookings();
                },
                ex -> AlertUtil.showError("İşlem Hatası", ex.getMessage())
        );
    }

    private void handleDeleteWorkspace() {
        Workspace sel = wsTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            AlertUtil.showWarning("Seçim Gerekli", "Lütfen silmek için bir çalışma alanı seçin.");
            return;
        }
        if (!AlertUtil.showConfirm("Çalışma Alanı Silme Onayı",
                sel.getCode() + " - " + sel.getName() + " çalışma alanını silmek istediğinize emin misiniz?\n"
                        + "(Bu işlem geçmiş randevu kayıtlarını da siler.)")) {
            return;
        }
        AsyncTaskUtil.runAsyncVoid(
                () -> workspaceService.deleteWorkspace(sel.getId()),
                () -> {
                    ToastManager.showInfo("Silindi", sel.getCode() + " çalışma alanı silindi.");
                    loadWorkspaces();
                    loadBookings();
                },
                ex -> AlertUtil.showError("Silme Hatası", ex.getMessage())
        );
    }

    private void openWorkspaceDialog(Workspace existing) {
        Dialog<Workspace> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Yeni Çalışma Alanı Ekle" : "Çalışma Alanını Düzenle");
        ThemeManager.applyToDialog(dialog);
        ButtonType saveBtn = new ButtonType("Kaydet", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelBtn = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, cancelBtn);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField codeF = new TextField(existing != null ? existing.getCode() : "");
        codeF.setPromptText("Örn: PM-06");
        TextField nameF = new TextField(existing != null ? existing.getName() : "");
        ComboBox<WorkspaceType> typeC = new ComboBox<>();
        typeC.getItems().addAll(WorkspaceType.values());
        typeC.setValue(existing != null ? existing.getType() : WorkspaceType.POWER_DESK);

        TextField floorF = new TextField(existing != null ? existing.getFloor() : "1. Kat - Doğu");
        TextField capF = new TextField(existing != null ? String.valueOf(existing.getCapacity()) : "1");
        CheckBox powerChk = new CheckBox("Priz Mevcut");
        powerChk.setSelected(existing == null || existing.isHasPowerOutlet());
        CheckBox boardChk = new CheckBox("Akıllı Tahta Mevcut");
        boardChk.setSelected(existing != null && existing.isHasWhiteboard());
        TextField descF = new TextField(existing != null && existing.getDescription() != null ? existing.getDescription() : "");

        grid.addRow(0, new Label("Kod *:"), codeF);
        grid.addRow(1, new Label("Alan Adı *:"), nameF);
        grid.addRow(2, new Label("Alan Tipi *:"), typeC);
        grid.addRow(3, new Label("Kat / Konum *:"), floorF);
        grid.addRow(4, new Label("Kapasite *:"), capF);
        grid.addRow(5, new Label("Donanım:"), new HBox(12, powerChk, boardChk));
        grid.addRow(6, new Label("Açıklama:"), descF);

        dialog.getDialogPane().setContent(grid);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        okBtn.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                int cap = Integer.parseInt(capF.getText().trim());
                if (cap <= 0) {
                    event.consume();
                    AlertUtil.showError("Doğrulama Hatası", "Kapasite en az 1 olmalıdır.");
                }
            } catch (NumberFormatException ex) {
                event.consume();
                AlertUtil.showError("Doğrulama Hatası", "Kapasite geçerli bir tamsayı olmalıdır.");
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != saveBtn) {
                return null;
            }
            Workspace w = new Workspace();
            if (existing != null) {
                w.setId(existing.getId());
                w.setStatus(existing.getStatus());
            } else {
                w.setStatus(WorkspaceStatus.ACTIVE);
            }
            w.setCode(codeF.getText().trim().toUpperCase());
            w.setName(nameF.getText().trim());
            w.setType(typeC.getValue());
            w.setFloor(floorF.getText().trim());
            w.setHasPowerOutlet(powerChk.isSelected());
            w.setHasWhiteboard(boardChk.isSelected());
            w.setDescription(descF.getText().trim());
            w.setCapacity(Integer.parseInt(capF.getText().trim()));
            return w;
        });

        dialog.showAndWait().ifPresent(ws -> AsyncTaskUtil.runAsyncVoid(
                () -> {
                    if (existing == null) {
                        workspaceService.addWorkspace(ws);
                    } else {
                        workspaceService.updateWorkspace(ws);
                    }
                },
                () -> {
                    ToastManager.showSuccess("Başarılı",
                            existing == null ? "Yeni çalışma alanı eklendi." : "Çalışma alanı güncellendi.");
                    loadWorkspaces();
                },
                ex -> AlertUtil.showError("Kayıt Hatası", ex.getMessage())
        ));
    }
}
