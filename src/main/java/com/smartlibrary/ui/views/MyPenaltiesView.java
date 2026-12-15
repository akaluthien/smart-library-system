package com.smartlibrary.ui.views;

import com.smartlibrary.model.Penalty;
import com.smartlibrary.model.User;
import com.smartlibrary.model.enums.PenaltyStatus;
import com.smartlibrary.service.PenaltyService;
import com.smartlibrary.ui.components.BadgeFactory;
import com.smartlibrary.ui.components.IconFactory;
import com.smartlibrary.ui.components.StatCard;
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
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

public class MyPenaltiesView extends VBox {

    private final PenaltyService penaltyService;
    private final StatCard unpaidCard = new StatCard("Ödenmemiş Ceza Toplamı", "0,00 TL", "Tahsilat bekleyen tutar", "#C44536", IconFactory.Icon.RECEIPT);
    private final StatCard paidCard = new StatCard("Ödenmiş Ceza Toplamı", "0,00 TL", "Geçmişte kapatılan tutar", "#1E6B4B", IconFactory.Icon.WALLET);
    private final ObservableList<Penalty> items = FXCollections.observableArrayList();

    public MyPenaltiesView(PenaltyService penaltyService) {
        this.penaltyService = penaltyService;
        setSpacing(16);

        HBox cardsRow = new HBox(14, unpaidCard, paidCard);

        VBox tableCard = new VBox(12);
        tableCard.getStyleClass().add("card");
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Gecikme Cezası Kayıtlarım");
        title.getStyleClass().add("card-title");
        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button refreshBtn = new Button("Yenile");
        refreshBtn.setGraphic(IconFactory.create(IconFactory.Icon.REFRESH, 13));
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> refresh());
        header.getChildren().addAll(title, spacer, refreshBtn);

        TableView<Penalty> table = new TableView<>(items);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Adınıza kayıtlı gecikme cezası bulunmamaktadır."));
        table.setPrefHeight(430);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Penalty, String> bookCol = new TableColumn<>("Kitap");
        bookCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookTitle()));
        bookCol.setMinWidth(180);

        TableColumn<Penalty, String> barcodeCol = new TableColumn<>("Barkod");
        barcodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBarcode()));

        TableColumn<Penalty, String> dueCol = new TableColumn<>("Son İade Tarihi");
        dueCol.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.formatDateTime(c.getValue().getDueDate())));

        TableColumn<Penalty, String> daysCol = new TableColumn<>("Gecikme (Gün)");
        daysCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOverdueDays() + " gün"));

        TableColumn<Penalty, String> amountCol = new TableColumn<>("Tutar");
        amountCol.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f TL", c.getValue().getAmount())));

        TableColumn<Penalty, PenaltyStatus> statusCol = new TableColumn<>("Durum");
        statusCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getStatus()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(PenaltyStatus status, boolean empty) {
                super.updateItem(status, empty);
                setGraphic(empty || status == null ? null : BadgeFactory.forPenaltyStatus(status));
            }
        });

        TableColumn<Penalty, String> paidCol = new TableColumn<>("İşlem Tarihi");
        paidCol.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.formatDateTime(c.getValue().getPaidAt())));

        table.getColumns().addAll(List.of(bookCol, barcodeCol, dueCol, daysCol, amountCol, statusCol, paidCol));
        tableCard.getChildren().addAll(header, table);

        getChildren().addAll(cardsRow, tableCard);
        refresh();
    }

    private void refresh() {
        User current = SessionManager.getInstance().getCurrentUser();
        if (current == null) {
            return;
        }
        long userId = current.getId();
        AsyncTaskUtil.runAsync(
                () -> penaltyService.getUserPenalties(userId),
                list -> {
                    items.setAll(list);

                    BigDecimal unpaid = list.stream()
                            .filter(p -> p.getStatus() == PenaltyStatus.UNPAID)
                            .map(Penalty::getAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    long unpaidCnt = list.stream().filter(p -> p.getStatus() == PenaltyStatus.UNPAID).count();

                    BigDecimal paid = list.stream()
                            .filter(p -> p.getStatus() == PenaltyStatus.PAID)
                            .map(Penalty::getAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    long paidCnt = list.stream().filter(p -> p.getStatus() == PenaltyStatus.PAID).count();

                    unpaidCard.update(String.format("%.2f TL", unpaid), unpaidCnt + " adet ödenmemiş kayıt");
                    paidCard.update(String.format("%.2f TL", paid), paidCnt + " adet ödenmiş kayıt");
                },
                ex -> AlertUtil.showError("Ceza Verisi Yüklenemedi", ex.getMessage())
        );
    }
}
