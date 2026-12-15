package com.smartlibrary.ui.views;

import com.smartlibrary.exception.LibraryException;
import com.smartlibrary.model.User;
import com.smartlibrary.service.AuthService;
import com.smartlibrary.ui.ThemeManager;
import com.smartlibrary.ui.components.IconFactory;
import com.smartlibrary.ui.components.ToastManager;
import com.smartlibrary.util.AlertUtil;
import com.smartlibrary.util.AsyncTaskUtil;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class AuthView extends HBox {

    private final AuthService authService;
    private final Consumer<User> onLoginSuccess;

    private final StackPane formContainer = new StackPane();
    private final VBox loginForm;
    private final VBox registerForm;
    private final Button loginTabBtn = new Button("Giriş Yap");
    private final Button registerTabBtn = new Button("Yeni Üye");
    private final Button themeBtn = new Button();

    public AuthView(AuthService authService, Consumer<User> onLoginSuccess) {
        this.authService = authService;
        this.onLoginSuccess = onLoginSuccess;

        getStyleClass().add("auth-wrapper");
        setAlignment(Pos.CENTER);

        VBox heroPane = buildHeroPane();
        HBox.setHgrow(heroPane, Priority.ALWAYS);
        heroPane.setMaxWidth(520);
        heroPane.setMinWidth(380);

        loginForm = buildLoginForm();
        registerForm = buildRegisterForm();
        registerForm.setVisible(false);
        registerForm.setManaged(false);
        formContainer.getChildren().addAll(loginForm, registerForm);

        VBox card = new VBox(18);
        card.getStyleClass().add("auth-card");
        card.setMaxWidth(430);
        card.setMaxHeight(Region.USE_PREF_SIZE);

        HBox segmented = buildSegmentedTabs();
        card.getChildren().addAll(segmented, formContainer);

        themeBtn.getStyleClass().add("icon-btn");
        themeBtn.setTooltip(new Tooltip("Açık / Koyu Tema Değiştir"));
        updateThemeIcon(ThemeManager.isDarkMode());
        themeBtn.setOnAction(e -> {
            ThemeManager.toggleTheme();
            updateThemeIcon(ThemeManager.isDarkMode());
        });

        StackPane rightWrapper = new StackPane(card, themeBtn);
        StackPane.setAlignment(card, Pos.CENTER);
        StackPane.setAlignment(themeBtn, Pos.TOP_RIGHT);
        rightWrapper.setPadding(new Insets(28, 36, 28, 36));
        HBox.setHgrow(rightWrapper, Priority.ALWAYS);

        getChildren().addAll(heroPane, rightWrapper);
    }

    private void updateThemeIcon(boolean dark) {
        themeBtn.setGraphic(IconFactory.create(dark ? IconFactory.Icon.SUN : IconFactory.Icon.MOON, 15));
    }

    private VBox buildHeroPane() {
        VBox hero = new VBox(18);
        hero.getStyleClass().add("auth-hero");
        hero.setAlignment(Pos.CENTER_LEFT);

        StackPane emblem = new StackPane(IconFactory.create(IconFactory.Icon.LIBRARY, 24, "icon-white"));
        emblem.getStyleClass().add("auth-hero-emblem");
        emblem.setMinSize(50, 50);
        emblem.setPrefSize(50, 50);
        emblem.setMaxSize(50, 50);

        Label title = new Label("Akıllı Kütüphane ve\nÇalışma Alanı Sistemi");
        title.getStyleClass().add("auth-hero-title");
        title.setWrapText(true);

        Label subtitle = new Label("Kitap ödünç alma, otomatik bekleme listesi ve çakışma önlemeli çalışma alanı randevuları tek platformda.");
        subtitle.getStyleClass().add("auth-hero-subtitle");
        subtitle.setWrapText(true);

        VBox features = new VBox(10,
                featureTile(IconFactory.Icon.BOOK, "Anlık Katalog & Bekleme Sırası",
                        "İade veya yeni kopya anında sıradaki üyeye 48 saatlik otomatik rezervasyon."),
                featureTile(IconFactory.Icon.DESK, "Kat Haritalı Alan Randevusu",
                        "Prizli masa, sessiz alan ve grup odalarında çakışmasız saat seçimi."),
                featureTile(IconFactory.Icon.CLOCK, "Otomatik Check-in & Ceza Takibi",
                        "15 dakikalık geç kalma denetimi ve şeffaf günlük gecikme hesaplaması.")
        );
        features.setPadding(new Insets(8, 0, 0, 0));

        hero.getChildren().addAll(emblem, title, subtitle, features);
        return hero;
    }

    private HBox featureTile(IconFactory.Icon icon, String title, String desc) {
        Region glyph = IconFactory.create(icon, 16, "icon-white");
        VBox iconWrap = new VBox(glyph);
        iconWrap.setPadding(new Insets(2, 0, 0, 0));

        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("auth-feature-title");

        Label descLbl = new Label(desc);
        descLbl.getStyleClass().add("auth-feature-desc");
        descLbl.setWrapText(true);

        VBox text = new VBox(2, titleLbl, descLbl);
        HBox.setHgrow(text, Priority.ALWAYS);

        HBox tile = new HBox(12, iconWrap, text);
        tile.getStyleClass().add("auth-feature-tile");
        tile.setAlignment(Pos.TOP_LEFT);
        return tile;
    }

    private HBox buildSegmentedTabs() {
        loginTabBtn.getStyleClass().addAll("segmented-btn", "segmented-btn-active");
        loginTabBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(loginTabBtn, Priority.ALWAYS);
        loginTabBtn.setOnAction(e -> showLogin());

        registerTabBtn.getStyleClass().add("segmented-btn");
        registerTabBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(registerTabBtn, Priority.ALWAYS);
        registerTabBtn.setOnAction(e -> showRegister());

        HBox bar = new HBox(4, loginTabBtn, registerTabBtn);
        bar.getStyleClass().add("segmented-bar");
        return bar;
    }

    private VBox buildLoginForm() {
        VBox box = new VBox(14);

        Label heading = new Label("Hoş Geldiniz");
        heading.getStyleClass().add("page-title");

        Label sub = new Label("Hesabınızla giriş yaparak kütüphane ve çalışma alanlarına erişin.");
        sub.getStyleClass().add("page-subtitle");
        sub.setWrapText(true);

        TextField emailField = new TextField();
        emailField.setPromptText("ornek@kutuphane.edu");

        PasswordField passField = new PasswordField();
        passField.setPromptText("Şifrenizi giriniz");

        Button loginBtn = new Button("Giriş Yap");
        loginBtn.getStyleClass().add("btn-primary");
        loginBtn.setMaxWidth(Double.MAX_VALUE);
        loginBtn.setDefaultButton(true);

        Runnable handleLogin = () -> {
            String email = emailField.getText();
            String pass = passField.getText();
            loginBtn.setDisable(true);
            AsyncTaskUtil.runAsync(
                    () -> authService.login(email, pass),
                    user -> {
                        loginBtn.setDisable(false);
                        onLoginSuccess.accept(user);
                    },
                    ex -> {
                        loginBtn.setDisable(false);
                        if (ex instanceof LibraryException) {
                            AlertUtil.showError("Giriş Başarısız", ex.getMessage());
                        } else {
                            AlertUtil.showError("Sistem Hatası", "Giriş sırasında beklenmeyen bir hata oluştu: " + ex.getMessage());
                        }
                    }
            );
        };
        loginBtn.setOnAction(e -> handleLogin.run());
        passField.setOnAction(e -> handleLogin.run());

        box.getChildren().addAll(
                heading, sub,
                labeled("E-posta Adresi", emailField),
                labeled("Şifre", passField),
                loginBtn
        );
        return box;
    }

    private VBox buildRegisterForm() {
        VBox box = new VBox(11);

        Label heading = new Label("Yeni Üye Kaydı");
        heading.getStyleClass().add("page-title");

        Label sub = new Label("Bilgilerinizi girerek kütüphane üye hesabı oluşturun.");
        sub.getStyleClass().add("page-subtitle");
        sub.setWrapText(true);

        TextField nameField = new TextField();
        nameField.setPromptText("Ad Soyad");

        TextField emailField = new TextField();
        emailField.setPromptText("E-posta adresi");

        HBox extraRow = new HBox(10);
        TextField memberNoField = new TextField();
        memberNoField.setPromptText("Öğrenci/Üye No (opsiyonel)");
        HBox.setHgrow(memberNoField, Priority.ALWAYS);

        TextField phoneField = new TextField();
        phoneField.setPromptText("Telefon (opsiyonel)");
        HBox.setHgrow(phoneField, Priority.ALWAYS);
        extraRow.getChildren().addAll(memberNoField, phoneField);

        PasswordField passField = new PasswordField();
        passField.setPromptText("Şifre (en az 6 karakter)");

        PasswordField confirmField = new PasswordField();
        confirmField.setPromptText("Şifre tekrar");

        Button registerBtn = new Button("Kayıt Ol");
        registerBtn.getStyleClass().add("btn-primary");
        registerBtn.setMaxWidth(Double.MAX_VALUE);

        registerBtn.setOnAction(e -> {
            String fullName = nameField.getText();
            String email = emailField.getText();
            String pass = passField.getText();
            String confirm = confirmField.getText();
            String memberNo = memberNoField.getText();
            String phone = phoneField.getText();

            registerBtn.setDisable(true);
            AsyncTaskUtil.runAsync(
                    () -> authService.register(fullName, email, pass, confirm, memberNo, phone),
                    created -> {
                        registerBtn.setDisable(false);
                        ToastManager.showSuccess("Kayıt Başarılı",
                                "Hoş geldiniz " + created.getFullName() + " (" + created.getMemberNo() + "). Şimdi giriş yapabilirsiniz.");
                        nameField.clear();
                        emailField.clear();
                        memberNoField.clear();
                        phoneField.clear();
                        passField.clear();
                        confirmField.clear();
                        showLogin();
                    },
                    ex -> {
                        registerBtn.setDisable(false);
                        if (ex instanceof LibraryException) {
                            AlertUtil.showError("Kayıt Hatası", ex.getMessage());
                        } else {
                            AlertUtil.showError("Sistem Hatası", "Kayıt sırasında beklenmeyen hata: " + ex.getMessage());
                        }
                    }
            );
        });

        box.getChildren().addAll(
                heading, sub,
                labeled("Ad Soyad *", nameField),
                labeled("E-posta *", emailField),
                labeled("Üye No / Telefon", extraRow),
                labeled("Şifre *", passField),
                labeled("Şifre Tekrar *", confirmField),
                registerBtn
        );
        return box;
    }

    private VBox labeled(String text, Node control) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("field-label");
        return new VBox(4, lbl, control);
    }

    private void showLogin() {
        registerForm.setVisible(false);
        registerForm.setManaged(false);
        loginForm.setVisible(true);
        loginForm.setManaged(true);

        registerTabBtn.getStyleClass().remove("segmented-btn-active");
        if (!loginTabBtn.getStyleClass().contains("segmented-btn-active")) {
            loginTabBtn.getStyleClass().add("segmented-btn-active");
        }
    }

    private void showRegister() {
        loginForm.setVisible(false);
        loginForm.setManaged(false);
        registerForm.setVisible(true);
        registerForm.setManaged(true);

        loginTabBtn.getStyleClass().remove("segmented-btn-active");
        if (!registerTabBtn.getStyleClass().contains("segmented-btn-active")) {
            registerTabBtn.getStyleClass().add("segmented-btn-active");
        }
    }
}
