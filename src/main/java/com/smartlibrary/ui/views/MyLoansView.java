package com.smartlibrary.ui.views;

import com.smartlibrary.model.Loan;
import com.smartlibrary.model.User;
import com.smartlibrary.model.WaitlistEntry;
import com.smartlibrary.model.enums.LoanStatus;
import com.smartlibrary.model.enums.WaitlistStatus;
import com.smartlibrary.service.LoanService;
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
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

public class MyLoansView extends VBox {

    private final LoanService loanService;
    private final ObservableList<Loan> loanItems = FXCollections.observableArrayList();
    private final ObservableList<WaitlistEntry> waitlistItems = FXCollections.observableArrayList();

    public MyLoansView(LoanService loanService) {
        this.loanService = loanService;
        setSpacing(16);

        HBox headerRow = new HBox(10);
        headerRow.setAlignment(Pos.CENTER_RIGHT);
        Button refreshBtn = new Button("Listeyi Yenile");
        refreshBtn.setGraphic(IconFactory.create(IconFactory.Icon.REFRESH, 13));
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> refreshData());
        headerRow.getChildren().add(refreshBtn);

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        Tab loansTab = new Tab("Ödünç Geçmişim", buildLoansTab());
        Tab waitlistTab = new Tab("Bekleme Listem", buildWaitlistTab());
        tabPane.getTabs().addAll(loansTab, waitlistTab);

        getChildren().addAll(headerRow, tabPane);
        refreshData();
    }

    private VBox buildLoansTab() {
        VBox card = new VBox(12);
        card.getStyleClass().add("card");

        TableView<Loan> table = new TableView<>(loanItems);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Henüz bir ödünç kaydınız bulunmuyor."));
        table.setPrefHeight(480);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Loan, String> bookCol = new TableColumn<>("Kitap");
        bookCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookTitle()));
        bookCol.setMinWidth(180);

        TableColumn<Loan, String> barcodeCol = new TableColumn<>("Barkod");
        barcodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBarcode()));
        barcodeCol.setMaxWidth(115);
        barcodeCol.setMinWidth(95);

        TableColumn<Loan, String> loanDateCol = new TableColumn<>("Ödünç Tarihi");
        loanDateCol.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.formatDateTime(c.getValue().getLoanDate())));

        TableColumn<Loan, String> dueDateCol = new TableColumn<>("Son İade Tarihi");
        dueDateCol.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.formatDateTime(c.getValue().getDueDate())));

        TableColumn<Loan, String> returnDateCol = new TableColumn<>("İade Tarihi");
        returnDateCol.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.formatDateTime(c.getValue().getReturnDate())));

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
            if (l.getOverdueDays() > 0) {
                return new SimpleStringProperty(l.getOverdueDays() + " gün (" + String.format("%.2f TL", l.getPenaltyAmount()) + ")");
            }
            return new SimpleStringProperty("-");
        });

        table.getColumns().addAll(List.of(bookCol, barcodeCol, loanDateCol, dueDateCol, returnDateCol, statusCol, penaltyCol));
        card.getChildren().add(table);
        return card;
    }

    private VBox buildWaitlistTab() {
        VBox card = new VBox(12);
        card.getStyleClass().add("card");

        HBox info = new HBox(8);
        info.getStyleClass().add("info-strip");
        info.setAlignment(Pos.CENTER_LEFT);
        Label infoLbl = new Label("Durumu 'Kopya Ayrıldı' olan kitapları 'Teslim Al' ile ödünç alabilir veya 'İptal Et' ile sıradaki üyeye devredebilirsiniz.");
        infoLbl.getStyleClass().add("info-strip-text");
        infoLbl.setWrapText(true);
        info.getChildren().addAll(IconFactory.create(IconFactory.Icon.INFO, 15, "icon-accent"), infoLbl);

        TableView<WaitlistEntry> table = new TableView<>(waitlistItems);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Bekleme listesinde aktif veya geçmiş kaydınız yok."));
        table.setPrefHeight(440);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<WaitlistEntry, String> bookCol = new TableColumn<>("Kitap");
        bookCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookTitle()));
        bookCol.setMinWidth(165);

        TableColumn<WaitlistEntry, String> reqCol = new TableColumn<>("Talep Tarihi");
        reqCol.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.formatDateTime(c.getValue().getRequestedAt())));

        TableColumn<WaitlistEntry, String> posCol = new TableColumn<>("Sıra No");
        posCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getStatus() == WaitlistStatus.WAITING ? "#" + c.getValue().getQueuePosition() : "-"));
        posCol.setMaxWidth(80);

        TableColumn<WaitlistEntry, String> barcodeCol = new TableColumn<>("Ayrılan Kopya");
        barcodeCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getAssignedBarcode() != null ? c.getValue().getAssignedBarcode() : "-"));

        TableColumn<WaitlistEntry, String> untilCol = new TableColumn<>("Rezervasyon Bitiş");
        untilCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getStatus() == WaitlistStatus.NOTIFIED
                        ? DateTimeUtil.formatDateTime(c.getValue().getReservedUntil())
                        : "-"));

        TableColumn<WaitlistEntry, WaitlistStatus> statusCol = new TableColumn<>("Durum");
        statusCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getStatus()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(WaitlistStatus status, boolean empty) {
                super.updateItem(status, empty);
                setGraphic(empty || status == null ? null : BadgeFactory.forWaitlistStatus(status));
            }
        });

        TableColumn<WaitlistEntry, WaitlistEntry> actionCol = new TableColumn<>("İşlem");
        actionCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        actionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(WaitlistEntry entry, boolean empty) {
                super.updateItem(entry, empty);
                if (empty || entry == null) {
                    setGraphic(null);
                    return;
                }
                if (entry.getStatus() == WaitlistStatus.NOTIFIED) {
                    Button claimBtn = new Button("Teslim Al");
                    claimBtn.getStyleClass().addAll("btn-success", "btn-sm");
                    claimBtn.setOnAction(e -> handleClaimReserved(entry));

                    Button cancelBtn = new Button("İptal Et");
                    cancelBtn.getStyleClass().addAll("btn-danger", "btn-sm");
                    cancelBtn.setOnAction(e -> handleCancelWaitlist(entry));

                    HBox box = new HBox(6, claimBtn, cancelBtn);
                    box.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(box);
                } else if (entry.getStatus() == WaitlistStatus.WAITING) {
                    Button cancelBtn = new Button("İptal Et");
                    cancelBtn.getStyleClass().addAll("btn-danger", "btn-sm");
                    cancelBtn.setOnAction(e -> handleCancelWaitlist(entry));
                    setGraphic(cancelBtn);
                } else {
                    setGraphic(null);
                }
            }
        });
        actionCol.setMinWidth(165);

        table.getColumns().addAll(List.of(bookCol, reqCol, posCol, barcodeCol, untilCol, statusCol, actionCol));
        card.getChildren().addAll(info, table);
        return card;
    }

    private void handleClaimReserved(WaitlistEntry entry) {
        User current = SessionManager.getInstance().getCurrentUser();
        if (current == null) {
            return;
        }
        AsyncTaskUtil.runAsync(
                () -> loanService.borrowBook(current.getId(), entry.getBookId()),
                loan -> {
                    ToastManager.showSuccess("Rezerve Kopya Teslim Alındı",
                            entry.getBookTitle() + " (" + loan.getBarcode() + ") • Son İade: "
                                    + DateTimeUtil.formatDateTime(loan.getDueDate()));
                    refreshData();
                },
                ex -> AlertUtil.showError("İşlem Hatası", ex.getMessage())
        );
    }

    private void handleCancelWaitlist(WaitlistEntry entry) {
        User current = SessionManager.getInstance().getCurrentUser();
        if (current == null) {
            return;
        }
        String extra = entry.getStatus() == WaitlistStatus.NOTIFIED
                ? "\nSize ayrılan kopya sıradaki üyeye devredilecektir."
                : "";
        if (!AlertUtil.showConfirm("Bekleme Listesi İptali",
                "\"" + entry.getBookTitle() + "\" için bekleme listesi talebinizi iptal etmek istiyor musunuz?" + extra)) {
            return;
        }
        AsyncTaskUtil.runAsyncVoid(
                () -> loanService.cancelWaitlist(entry.getId(), current.getId()),
                () -> {
                    ToastManager.showInfo("İptal Edildi", "Bekleme listesi talebiniz iptal edildi.");
                    refreshData();
                },
                ex -> AlertUtil.showError("İptal Hatası", ex.getMessage())
        );
    }

    private void refreshData() {
        User current = SessionManager.getInstance().getCurrentUser();
        if (current == null) {
            return;
        }
        long userId = current.getId();
        AsyncTaskUtil.runAsync(
                () -> new Object[]{loanService.getUserLoans(userId), loanService.getUserWaitlist(userId)},
                data -> {
                    @SuppressWarnings("unchecked")
                    List<Loan> loans = (List<Loan>) data[0];
                    @SuppressWarnings("unchecked")
                    List<WaitlistEntry> waitlist = (List<WaitlistEntry>) data[1];
                    loanItems.setAll(loans);
                    waitlistItems.setAll(waitlist);
                },
                ex -> AlertUtil.showError("Veri Yükleme Hatası", ex.getMessage())
        );
    }
}
