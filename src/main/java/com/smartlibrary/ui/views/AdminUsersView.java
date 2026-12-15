package com.smartlibrary.ui.views;

import com.smartlibrary.model.User;
import com.smartlibrary.model.enums.UserRole;
import com.smartlibrary.service.UserService;
import com.smartlibrary.ui.ThemeManager;
import com.smartlibrary.ui.components.BadgeFactory;
import com.smartlibrary.ui.components.IconFactory;
import com.smartlibrary.ui.components.ToastManager;
import com.smartlibrary.util.AlertUtil;
import com.smartlibrary.util.AsyncTaskUtil;
import com.smartlibrary.util.SessionManager;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

public class AdminUsersView extends VBox {

    private final UserService userService;
    private final TextField searchField = new TextField();
    private final ObservableList<User> items = FXCollections.observableArrayList();

    public AdminUsersView(UserService userService) {
        this.userService = userService;
        setSpacing(16);

        VBox filterCard = buildFilterCard();
        VBox tableCard = buildTableCard();
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        getChildren().addAll(filterCard, tableCard);
        loadUsers();
    }

    private VBox buildFilterCard() {
        VBox card = new VBox(10);
        card.getStyleClass().add("card");

        searchField.setPromptText("Ad soyad, e-posta veya üye numarası ile ara...");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setOnAction(e -> loadUsers());

        Button searchBtn = new Button("Ara");
        searchBtn.setGraphic(IconFactory.create(IconFactory.Icon.SEARCH, 13));
        searchBtn.getStyleClass().add("btn-primary");
        searchBtn.setOnAction(e -> loadUsers());

        Button refreshBtn = new Button("Yenile");
        refreshBtn.setGraphic(IconFactory.create(IconFactory.Icon.REFRESH, 13));
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> {
            searchField.clear();
            loadUsers();
        });

        HBox row = new HBox(10, searchField, searchBtn, refreshBtn);
        row.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().add(row);
        return card;
    }

    private VBox buildTableCard() {
        VBox card = new VBox(12);
        card.getStyleClass().add("card");

        TableView<User> table = new TableView<>(items);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(500);
        table.setPlaceholder(new Label("Kayıtlı kullanıcı bulunamadı."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<User, String> memberCol = new TableColumn<>("Üye No");
        memberCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getMemberNo() != null ? c.getValue().getMemberNo() : "-"));
        memberCol.setMaxWidth(135);

        TableColumn<User, String> nameCol = new TableColumn<>("Ad Soyad");
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        nameCol.setMinWidth(145);

        TableColumn<User, String> emailCol = new TableColumn<>("E-posta");
        emailCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        emailCol.setMinWidth(180);

        TableColumn<User, String> phoneCol = new TableColumn<>("Telefon");
        phoneCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getPhone() != null && !c.getValue().getPhone().isBlank() ? c.getValue().getPhone() : "-"));

        TableColumn<User, UserRole> roleCol = new TableColumn<>("Rol");
        roleCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getRole()));
        roleCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(UserRole role, boolean empty) {
                super.updateItem(role, empty);
                setGraphic(empty || role == null ? null : BadgeFactory.forUserRole(role));
            }
        });
        roleCol.setMaxWidth(110);

        TableColumn<User, Boolean> statusCol = new TableColumn<>("Durum");
        statusCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().isActive()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean active, boolean empty) {
                super.updateItem(active, empty);
                if (empty || active == null) {
                    setGraphic(null);
                } else {
                    setGraphic(active
                            ? BadgeFactory.create("Aktif", "badge-success")
                            : BadgeFactory.create("Pasif", "badge-danger"));
                }
            }
        });
        statusCol.setMaxWidth(95);

        TableColumn<User, User> actionCol = new TableColumn<>("İşlemler");
        actionCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        actionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(User user, boolean empty) {
                super.updateItem(user, empty);
                if (empty || user == null) {
                    setGraphic(null);
                    return;
                }
                User currentAdmin = SessionManager.getInstance().getCurrentUser();
                boolean isSelf = currentAdmin != null && currentAdmin.getId() == user.getId();

                Button activeBtn = new Button(user.isActive() ? "Pasife Al" : "Aktifleştir");
                activeBtn.getStyleClass().addAll(user.isActive() ? "btn-warning" : "btn-success", "btn-sm");
                activeBtn.setDisable(isSelf);
                activeBtn.setOnAction(e -> handleToggleActive(user));

                Button roleBtn = new Button("Rol Değiştir");
                roleBtn.getStyleClass().addAll("btn-secondary", "btn-sm");
                roleBtn.setDisable(isSelf);
                roleBtn.setOnAction(e -> handleToggleRole(user));

                Button resetPassBtn = new Button("Şifre Sıfırla");
                resetPassBtn.getStyleClass().addAll("btn-primary", "btn-sm");
                resetPassBtn.setOnAction(e -> handleResetPassword(user));

                HBox box = new HBox(6, activeBtn, roleBtn, resetPassBtn);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
            }
        });
        actionCol.setMinWidth(270);

        table.getColumns().addAll(List.of(memberCol, nameCol, emailCol, phoneCol, roleCol, statusCol, actionCol));
        card.getChildren().add(table);
        return card;
    }

    private void loadUsers() {
        String keyword = searchField.getText();
        AsyncTaskUtil.runAsync(
                () -> userService.getAllUsers(keyword),
                items::setAll,
                ex -> AlertUtil.showError("Üye Listesi Hatası", ex.getMessage())
        );
    }

    private void handleToggleActive(User user) {
        String actionText = user.isActive() ? "pasif duruma almak" : "aktifleştirmek";
        if (!AlertUtil.showConfirm("Hesap Durumu Onayı",
                user.getFullName() + " (" + user.getEmail() + ") kullanıcısını " + actionText + " istiyor musunuz?")) {
            return;
        }
        AsyncTaskUtil.runAsync(
                () -> userService.toggleUserActive(user.getId()),
                nextState -> {
                    ToastManager.showSuccess("Güncellendi",
                            user.getFullName() + " hesabı " + (nextState ? "Aktif" : "Pasif") + " olarak güncellendi.");
                    loadUsers();
                },
                ex -> AlertUtil.showError("İşlem Hatası", ex.getMessage())
        );
    }

    private void handleToggleRole(User user) {
        UserRole targetRole = (user.getRole() == UserRole.ADMIN) ? UserRole.MEMBER : UserRole.ADMIN;
        if (!AlertUtil.showConfirm("Rol Değişikliği Onayı",
                user.getFullName() + " kullanıcısının rolünü \"" + targetRole.getLabel() + "\" olarak değiştirmek istiyor musunuz?")) {
            return;
        }
        AsyncTaskUtil.runAsync(
                () -> userService.toggleUserRole(user.getId()),
                newRole -> {
                    ToastManager.showSuccess("Rol Güncellendi",
                            user.getFullName() + " artık " + newRole.getLabel() + " rolüne sahip.");
                    loadUsers();
                },
                ex -> AlertUtil.showError("Rol Hatası", ex.getMessage())
        );
    }

    private void handleResetPassword(User user) {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Şifre Sıfırla: " + user.getFullName());
        ThemeManager.applyToDialog(dialog);
        ButtonType saveBtn = new ButtonType("Kaydet", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelBtn = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, cancelBtn);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        PasswordField passF = new PasswordField();
        passF.setPromptText("En az 6 karakter");
        PasswordField confirmF = new PasswordField();
        confirmF.setPromptText("Şifre tekrar");

        grid.addRow(0, new Label("Kullanıcı:"), new Label(user.getEmail()));
        grid.addRow(1, new Label("Yeni Şifre *:"), passF);
        grid.addRow(2, new Label("Şifre Tekrar *:"), confirmF);
        dialog.getDialogPane().setContent(grid);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            String p1 = passF.getText();
            String p2 = confirmF.getText();
            if (p1 == null || p1.length() < 6) {
                event.consume();
                AlertUtil.showError("Doğrulama Hatası", "Şifre en az 6 karakter olmalıdır.");
            } else if (!p1.equals(p2)) {
                event.consume();
                AlertUtil.showError("Doğrulama Hatası", "Şifre ve tekrarı eşleşmiyor.");
            }
        });

        dialog.setResultConverter(btn -> btn == saveBtn ? passF.getText() : null);

        dialog.showAndWait().ifPresent(newPassword -> AsyncTaskUtil.runAsyncVoid(
                () -> userService.resetUserPassword(user.getId(), newPassword),
                () -> ToastManager.showSuccess("Şifre Sıfırlandı",
                        user.getFullName() + " kullanıcısının şifresi güncellendi."),
                ex -> AlertUtil.showError("Şifre Sıfırlama Hatası", ex.getMessage())
        ));
    }
}
