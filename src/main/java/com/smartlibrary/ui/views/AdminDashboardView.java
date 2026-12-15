package com.smartlibrary.ui.views;

import com.smartlibrary.exception.LibraryException;
import com.smartlibrary.model.Loan;
import com.smartlibrary.model.PopularBookStat;
import com.smartlibrary.model.enums.WorkspaceType;
import com.smartlibrary.service.DashboardService;
import com.smartlibrary.ui.components.BadgeFactory;
import com.smartlibrary.ui.components.IconFactory;
import com.smartlibrary.ui.components.OccupancyRing;
import com.smartlibrary.ui.components.StatCard;
import com.smartlibrary.ui.components.ToastManager;
import com.smartlibrary.util.AlertUtil;
import com.smartlibrary.util.AsyncTaskUtil;
import com.smartlibrary.util.DateTimeUtil;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Map;

public class AdminDashboardView extends VBox {

    private final DashboardService dashboardService;

    private final StatCard occupancyCard = new StatCard("Anlık Masa Doluluk Oranı", "%0", "Yükleniyor...", "#1E4D3B", IconFactory.Icon.DESK);
    private final StatCard loansCard = new StatCard("Aktif Ödünç Sayısı", "0", "Yükleniyor...", "#1E6B4B", IconFactory.Icon.BOOK);
    private final StatCard overdueCard = new StatCard("Gecikmiş Kitaplar", "0", "Yükleniyor...", "#C44536", IconFactory.Icon.RECEIPT);
    private final StatCard catalogCard = new StatCard("Katalog & Müsaitlik", "0 Kitap", "Yükleniyor...", "#C67D30", IconFactory.Icon.LIBRARY);

    private final OccupancyRing occupancyRing = new OccupancyRing();
    private final BarChart<String, Number> topBooksChart;
    private final PieChart workspacePieChart;
    private final ObservableList<Loan> overdueItems = FXCollections.observableArrayList();

    public AdminDashboardView(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
        setSpacing(18);

        HBox actionRow = new HBox(10);
        actionRow.setAlignment(Pos.CENTER_RIGHT);
        Button refreshBtn = new Button("Verileri & Cezaları Güncelle");
        refreshBtn.setGraphic(IconFactory.create(IconFactory.Icon.REFRESH, 13));
        refreshBtn.getStyleClass().add("btn-primary");
        refreshBtn.setOnAction(e -> loadStats(true));
        actionRow.getChildren().add(refreshBtn);

        HBox kpiRow = new HBox(14, occupancyCard, loansCard, overdueCard, catalogCard);

        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Kitap");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Ödünç Sayısı");
        yAxis.setTickUnit(1);
        yAxis.setMinorTickVisible(false);

        topBooksChart = new BarChart<>(xAxis, yAxis);
        topBooksChart.setTitle("En Çok Okunan Kitaplar");
        topBooksChart.setLegendVisible(false);
        topBooksChart.setAnimated(false);
        topBooksChart.setPrefHeight(360);

        VBox barCard = new VBox(topBooksChart);
        barCard.getStyleClass().add("card");
        HBox.setHgrow(barCard, Priority.ALWAYS);

        VBox ringCard = new VBox(8);
        ringCard.getStyleClass().add("card");
        ringCard.setAlignment(Pos.CENTER);
        Label ringTitle = new Label("Anlık Alan Doluluğu");
        ringTitle.getStyleClass().add("card-title");
        ringCard.getChildren().addAll(ringTitle, occupancyRing);

        workspacePieChart = new PieChart();
        workspacePieChart.setTitle("Alan Tipine Göre Randevular");
        workspacePieChart.setAnimated(false);
        workspacePieChart.setPrefHeight(220);
        workspacePieChart.setPrefWidth(360);

        VBox pieCard = new VBox(workspacePieChart);
        pieCard.getStyleClass().add("card");

        VBox rightColumn = new VBox(14, ringCard, pieCard);
        rightColumn.setPrefWidth(360);
        rightColumn.setMinWidth(330);

        HBox chartsRow = new HBox(14, barCard, rightColumn);

        VBox overdueCardBox = new VBox(10);
        overdueCardBox.getStyleClass().add("card");
        Label overdueTitle = new Label("Gecikmiş Kitaplar Listesi");
        overdueTitle.getStyleClass().add("card-title");

        TableView<Loan> overdueTable = new TableView<>(overdueItems);
        overdueTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        overdueTable.setPlaceholder(new Label("Şu anda gecikmiş kitap bulunmamaktadır."));
        overdueTable.setPrefHeight(250);

        TableColumn<Loan, String> userCol = new TableColumn<>("Üye");
        userCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUserName()));

        TableColumn<Loan, String> bookCol = new TableColumn<>("Kitap");
        bookCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookTitle()));
        bookCol.setMinWidth(180);

        TableColumn<Loan, String> barcodeCol = new TableColumn<>("Barkod");
        barcodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBarcode()));
        barcodeCol.setMaxWidth(110);

        TableColumn<Loan, String> dueCol = new TableColumn<>("Son İade");
        dueCol.setCellValueFactory(c -> new SimpleStringProperty(DateTimeUtil.formatDateTime(c.getValue().getDueDate())));

        TableColumn<Loan, String> daysCol = new TableColumn<>("Gecikme");
        daysCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOverdueDays() + " gün"));

        TableColumn<Loan, String> amountCol = new TableColumn<>("Güncel Ceza");
        amountCol.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f TL", c.getValue().getPenaltyAmount())));

        TableColumn<Loan, Loan> badgeCol = new TableColumn<>("Durum");
        badgeCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        badgeCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Loan item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : BadgeFactory.forLoanStatus(item.getStatus()));
            }
        });

        overdueTable.getColumns().addAll(List.of(userCol, bookCol, barcodeCol, dueCol, daysCol, amountCol, badgeCol));
        overdueCardBox.getChildren().addAll(overdueTitle, overdueTable);

        getChildren().addAll(actionRow, kpiRow, chartsRow, overdueCardBox);
        loadStats(false);
    }

    private void loadStats(boolean notify) {
        AsyncTaskUtil.runAsync(
                dashboardService::getDashboardStats,
                s -> {
                    occupancyCard.update(
                            String.format("%%%.0f", s.getOccupancyRate()),
                            s.getOccupiedWorkspaces() + " / " + s.getActiveWorkspaces() + " aktif çalışma alanı şu an dolu"
                    );
                    occupancyRing.update(s.getOccupancyRate(), s.getOccupiedWorkspaces(), s.getActiveWorkspaces());
                    loansCard.update(
                            String.valueOf(s.getActiveLoansCount()),
                            s.getActiveWaitlistCount() + " aktif bekleme listesi talebi"
                    );
                    overdueCard.update(
                            String.valueOf(s.getOverdueLoansCount()),
                            s.getUnpaidPenaltyCount() + " ödenmemiş ceza (" + String.format("%.2f TL", s.getUnpaidPenaltyTotal()) + ")"
                    );
                    catalogCard.update(
                            s.getTotalBooksCount() + " Kitap",
                            s.getAvailableCopiesCount() + " / " + s.getTotalCopiesCount() + " fiziksel kopya müsait"
                    );

                    XYChart.Series<String, Number> series = new XYChart.Series<>();
                    for (PopularBookStat b : s.getTopBooks()) {
                        String shortTitle = b.getTitle().length() > 18 ? b.getTitle().substring(0, 16) + ".." : b.getTitle();
                        series.getData().add(new XYChart.Data<>(shortTitle, b.getLoanCount()));
                    }
                    topBooksChart.getData().setAll(List.of(series));

                    ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
                    for (Map.Entry<WorkspaceType, Integer> entry : s.getBookingsByType().entrySet()) {
                        pieData.add(new PieChart.Data(entry.getKey().getLabel() + " (" + entry.getValue() + ")",
                                Math.max(0, entry.getValue())));
                    }
                    workspacePieChart.setData(pieData);

                    overdueItems.setAll(s.getOverdueLoans());
                    if (notify) {
                        ToastManager.showSuccess("Özet Güncellendi", "İstatistikler ve gecikme kayıtları senkronize edildi.");
                    }
                },
                ex -> {
                    if (ex instanceof LibraryException) {
                        AlertUtil.showError("Özet Hatası", ex.getMessage());
                    } else {
                        AlertUtil.showError("Sistem Hatası", ex.getMessage());
                    }
                }
        );
    }
}
