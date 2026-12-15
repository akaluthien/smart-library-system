package com.smartlibrary.ui.views;

import com.smartlibrary.model.Penalty;
import com.smartlibrary.model.User;
import com.smartlibrary.model.enums.PenaltyStatus;
import com.smartlibrary.service.PenaltyService;
import com.smartlibrary.ui.components.BadgeFactory;
import com.smartlibrary.ui.components.IconFactory;
import com.smartlibrary.ui.components.StatCard;
import com.smartlibrary.ui.components.ToastManager;
import com.smartlibrary.util.AlertUtil;
import com.smartlibrary.util.AsyncTaskUtil;
import com.smartlibrary.util.DateTimeUtil;
import com.smartlibrary.util.SessionManager;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

public class AdminPenaltiesView extends VBox {

    private final PenaltyService penaltyService;
    private final StatCard unpaidCard = new StatCard("Bekleyen Tahsilat", "0,00 TL", "0 ödenmemiş ceza", "#C44536", IconFactory.Icon.RECEIPT);
    private final StatCard paidCard = new StatCard("Tahsil Edilen", "0,00 TL", "0 ödenmiş ceza", "#1E6B4B", IconFactory.Icon.WALLET);

    private final ComboBox<Object> statusCombo = new ComboBox<>();
    private final ObservableList<Penalty> items = FXCollections.observableArrayList();
    private List<Penalty> allPenalties = List.of();

    public AdminPenaltiesView(PenaltyService penaltyService) {
        this.penaltyService = penaltyService;
        setSpacing(16);

        HBox cardsRow = new HBox(14, unpaidCard, paidCard);

        VBox tableCard = new VBox(12);
        tableCard.getStyleClass().add("card");
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        statusCombo.getItems().add("Tüm Durumlar");
        statusCombo.getItems().addAll((Object[]) PenaltyStatus.values());
        statusCombo.getSelectionModel().selectFirst();
        statusCombo.setOnAction(e -> applyFilter());

        Button calcBtn = new Button("Gecikme Cezalarını Hesapla");
        calcBtn.setGraphic(IconFactory.create(IconFactory.Icon.REFRESH, 13));
        calcBtn.getStyleClass().add("btn-primary");
        calcBtn.setOnAction(e -> loadPenalties(true));

        HBox toolbar = new HBox(10, statusCombo, calcBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        TableView<Penalty> table = new TableView<>(items);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(450);
        table.setPlaceholder(new Label("Ceza kaydı bulunamadı."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Penalty, String> userCol = new TableColumn<>("Üye");
        userCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUserName()));

        TableColumn<Penalty, String> bookCol = new TableColumn<>("Kitap");
        bookCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookTitle()));
        bookCol.setMinWidth(155);

        TableColumn<Penalty, String> barcodeCol = new TableColumn<>("Barkod");
        barcodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBarcode()));
        barcodeCol.setMaxWidth(100);

        TableColumn<Penalty, String> daysCol = new TableColumn<>("Gecikme");
        daysCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOverdueDays() + " gün"));
        daysCol.setMaxWidth(90);

        TableColumn<Penalty, String> amountCol = new TableColumn<>("Tutar");
        amountCol.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f TL", c.getValue().getAmount())));
        amountCol.setMaxWidth(100);

        TableColumn<Penalty, PenaltyStatus> statusCol = new TableColumn<>("Durum");
        statusCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getStatus()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(PenaltyStatus status, boolean empty) {
                super.updateItem(status, empty);
                setGraphic(empty || status == null ? null : BadgeFactory.forPenaltyStatus(status));
            }
        });
        statusCol.setMaxWidth(105);

        TableColumn<Penalty, String> paidAtCol = new TableColumn<>("İşlem Tarihi");
        paidAtCol.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.formatDateTime(c.getValue().getPaidAt())));

        TableColumn<Penalty, Penalty> actionCol = new TableColumn<>("Tahsilat / İşlem");
        actionCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        actionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Penalty penalty, boolean empty) {
                super.updateItem(penalty, empty);
                if (empty || penalty == null || penalty.getStatus() != PenaltyStatus.UNPAID) {
                    setGraphic(null);
                    return;
                }
                Button payBtn = new Button("Ödendi İşaretle");
                payBtn.getStyleClass().addAll("btn-success", "btn-sm");
                payBtn.setOnAction(e -> handleMarkPaid(penalty));

                Button waiveBtn = new Button("Affet");
                waiveBtn.getStyleClass().addAll("btn-warning", "btn-sm");
                waiveBtn.setOnAction(e -> handleWaive(penalty));

                HBox box = new HBox(6, payBtn, waiveBtn);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
            }
        });
        actionCol.setMinWidth(175);

        table.getColumns().addAll(List.of(userCol, bookCol, barcodeCol, daysCol, amountCol, statusCol, paidAtCol, actionCol));
        tableCard.getChildren().addAll(toolbar, table);

        getChildren().addAll(cardsRow, tableCard);
        loadPenalties(false);
    }

    private void loadPenalties(boolean showConfirmation) {
        AsyncTaskUtil.runAsync(
                () -> penaltyService.getAllPenalties(null),
                all -> {
                    this.allPenalties = all;
                    updateSummaryCards(all);
                    applyFilter();
                    if (showConfirmation) {
                        ToastManager.showSuccess("Güncellendi",
                                "İade tarihi geçmiş tüm ödünçler için günlük gecikme cezaları hesaplandı.");
                    }
                },
                ex -> AlertUtil.showError("Ceza Listesi Hatası", ex.getMessage())
        );
    }

    private void updateSummaryCards(List<Penalty> all) {
        BigDecimal unpaidSum = all.stream()
                .filter(p -> p.getStatus() == PenaltyStatus.UNPAID)
                .map(Penalty::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long unpaidCount = all.stream().filter(p -> p.getStatus() == PenaltyStatus.UNPAID).count();

        BigDecimal paidSum = all.stream()
                .filter(p -> p.getStatus() == PenaltyStatus.PAID)
                .map(Penalty::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long paidCount = all.stream().filter(p -> p.getStatus() == PenaltyStatus.PAID).count();

        unpaidCard.update(String.format("%.2f TL", unpaidSum), unpaidCount + " adet ödenmemiş ceza");
        paidCard.update(String.format("%.2f TL", paidSum), paidCount + " adet tahsil edilmiş ceza");
    }

    private void applyFilter() {
        Object sel = statusCombo.getValue();
        if (sel instanceof PenaltyStatus ps) {
            items.setAll(allPenalties.stream().filter(p -> p.getStatus() == ps).toList());
        } else {
            items.setAll(allPenalties);
        }
    }

    private void handleMarkPaid(Penalty penalty) {
        User admin = SessionManager.getInstance().getCurrentUser();
        if (admin == null) {
            return;
        }
        if (!AlertUtil.showConfirm("Ceza Tahsilatı",
                penalty.getUserName() + " kullanıcısının " + String.format("%.2f TL", penalty.getAmount())
                        + " tutarındaki cezasını ödendi olarak işaretlemek istiyor musunuz?")) {
            return;
        }
        AsyncTaskUtil.runAsyncVoid(
                () -> penaltyService.markPenaltyPaid(penalty.getId(), admin.getId()),
                () -> {
                    ToastManager.showSuccess("Tahsilat Kaydedildi",
                            penalty.getUserName() + " cezası 'Ödendi' olarak işaretlendi.");
                    loadPenalties(false);
                },
                ex -> AlertUtil.showError("Tahsilat Hatası", ex.getMessage())
        );
    }

    private void handleWaive(Penalty penalty) {
        User admin = SessionManager.getInstance().getCurrentUser();
        if (admin == null) {
            return;
        }
        if (!AlertUtil.showConfirm("Ceza Affı Onayı",
                penalty.getUserName() + " kullanıcısının " + String.format("%.2f TL", penalty.getAmount())
                        + " tutarındaki cezasını affetmek istiyor musunuz?")) {
            return;
        }
        AsyncTaskUtil.runAsyncVoid(
                () -> penaltyService.waivePenalty(penalty.getId(), admin.getId()),
                () -> {
                    ToastManager.showInfo("Ceza Affedildi",
                            penalty.getUserName() + " cezası 'Affedildi' olarak işaretlendi.");
                    loadPenalties(false);
                },
                ex -> AlertUtil.showError("İşlem Hatası", ex.getMessage())
        );
    }
}
