package com.smartlibrary.ui.views;

import com.smartlibrary.model.Loan;
import com.smartlibrary.model.User;
import com.smartlibrary.model.enums.LoanStatus;
import com.smartlibrary.service.LoanService;
import com.smartlibrary.service.PenaltyService;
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
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

public class AdminLoansView extends VBox {

    private final LoanService loanService;
    private final PenaltyService penaltyService;

    private final ComboBox<Object> statusCombo = new ComboBox<>();
    private final TextField searchField = new TextField();
    private final ObservableList<Loan> items = FXCollections.observableArrayList();

    public AdminLoansView(LoanService loanService, PenaltyService penaltyService) {
        this.loanService = loanService;
        this.penaltyService = penaltyService;
        setSpacing(16);

        statusCombo.getItems().add("Tüm Durumlar");
        statusCombo.getItems().addAll((Object[]) LoanStatus.values());
        statusCombo.getSelectionModel().selectFirst();
        statusCombo.setOnAction(e -> loadLoans());

        searchField.setPromptText("Üye adı, kitap adı veya barkod ile ara...");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setOnAction(e -> loadLoans());

        Button searchBtn = new Button("Filtrele");
        searchBtn.setGraphic(IconFactory.create(IconFactory.Icon.FILTER, 13));
        searchBtn.getStyleClass().add("btn-primary");
        searchBtn.setOnAction(e -> loadLoans());

        Button syncBtn = new Button("Gecikme Durumlarını Güncelle");
        syncBtn.setGraphic(IconFactory.create(IconFactory.Icon.REFRESH, 13));
        syncBtn.getStyleClass().add("btn-secondary");
        syncBtn.setOnAction(e -> AsyncTaskUtil.runAsyncVoid(
                penaltyService::syncOverduePenalties,
                () -> {
                    ToastManager.showInfo("Güncellendi", "Gecikme durumları ve cezalar güncellendi.");
                    loadLoans();
                },
                ex -> AlertUtil.showError("Güncelleme Hatası", ex.getMessage())
        ));

        VBox filterCard = new VBox(10);
        filterCard.getStyleClass().add("card");
        HBox filterRow = new HBox(10, statusCombo, searchField, searchBtn, syncBtn);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        filterCard.getChildren().add(filterRow);

        VBox tableCard = new VBox(12);
        tableCard.getStyleClass().add("card");
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        TableView<Loan> table = new TableView<>(items);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(500);
        table.setPlaceholder(new Label("Kayıt bulunamadı."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Loan, String> userCol = new TableColumn<>("Üye");
        userCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUserName()));

        TableColumn<Loan, String> bookCol = new TableColumn<>("Kitap");
        bookCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookTitle()));
        bookCol.setMinWidth(165);

        TableColumn<Loan, String> barcodeCol = new TableColumn<>("Barkod");
        barcodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBarcode()));
        barcodeCol.setMaxWidth(105);

        TableColumn<Loan, String> loanCol = new TableColumn<>("Ödünç Tarihi");
        loanCol.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.formatDateTime(c.getValue().getLoanDate())));

        TableColumn<Loan, String> dueCol = new TableColumn<>("Son İade");
        dueCol.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.formatDateTime(c.getValue().getDueDate())));

        TableColumn<Loan, LoanStatus> statusCol = new TableColumn<>("Durum");
        statusCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getStatus()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LoanStatus status, boolean empty) {
                super.updateItem(status, empty);
                setGraphic(empty || status == null ? null : BadgeFactory.forLoanStatus(status));
            }
        });

        TableColumn<Loan, String> penaltyCol = new TableColumn<>("Gecikme / Ceza");
        penaltyCol.setCellValueFactory(c -> {
            Loan l = c.getValue();
            return new SimpleStringProperty(l.getOverdueDays() > 0
                    ? l.getOverdueDays() + " gün (" + String.format("%.2f TL", l.getPenaltyAmount()) + ")"
                    : "-");
        });

        TableColumn<Loan, Loan> actionCol = new TableColumn<>("İşlem");
        actionCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        actionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Loan loan, boolean empty) {
                super.updateItem(loan, empty);
                if (empty || loan == null || loan.getStatus() == LoanStatus.RETURNED) {
                    setGraphic(null);
                    return;
                }
                Button returnBtn = new Button("İadeyi Onayla");
                returnBtn.getStyleClass().addAll("btn-success", "btn-sm");
                returnBtn.setOnAction(e -> handleApproveReturn(loan));
                setGraphic(returnBtn);
            }
        });

        table.getColumns().addAll(List.of(userCol, bookCol, barcodeCol, loanCol, dueCol, statusCol, penaltyCol, actionCol));
        tableCard.getChildren().add(table);

        getChildren().addAll(filterCard, tableCard);
        loadLoans();
    }

    private void loadLoans() {
        Object sel = statusCombo.getValue();
        LoanStatus filter = (sel instanceof LoanStatus ls) ? ls : null;
        String search = searchField.getText();
        AsyncTaskUtil.runAsync(
                () -> loanService.getAllLoans(filter, search),
                items::setAll,
                ex -> AlertUtil.showError("Ödünç Listesi Hatası", ex.getMessage())
        );
    }

    private void handleApproveReturn(Loan loan) {
        User admin = SessionManager.getInstance().getCurrentUser();
        if (admin == null) {
            return;
        }
        if (!AlertUtil.showConfirm("İade Onayı",
                "\"" + loan.getBookTitle() + "\" (" + loan.getBarcode() + ") kitabının "
                        + loan.getUserName() + " tarafından iadesini onaylıyor musunuz?")) {
            return;
        }
        AsyncTaskUtil.runAsync(
                () -> loanService.returnLoan(loan.getId(), admin.getId()),
                result -> {
                    StringBuilder msg = new StringBuilder();
                    msg.append(result.getBookTitle()).append(" (").append(result.getCopyBarcode()).append(")");
                    if (result.isReservedForWaitlist()) {
                        msg.append(" • Bekleme listesindeki ").append(result.getReservedUserName()).append(" için rezerve edildi.");
                    } else {
                        msg.append(" • Kopya tekrar müsait.");
                    }
                    if (result.getOverdueDays() > 0 && result.getPenaltyAmount().compareTo(BigDecimal.ZERO) > 0) {
                        msg.append(" • Ceza: ").append(result.getOverdueDays()).append(" gün (")
                           .append(String.format("%.2f TL", result.getPenaltyAmount())).append(")");
                    }
                    ToastManager.showSuccess("İade Onaylandı", msg.toString());
                    loadLoans();
                },
                ex -> AlertUtil.showError("İade Hatası", ex.getMessage())
        );
    }
}
