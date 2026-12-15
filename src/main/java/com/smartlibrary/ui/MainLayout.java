package com.smartlibrary.ui;

import com.smartlibrary.model.User;
import com.smartlibrary.service.BookService;
import com.smartlibrary.service.DashboardService;
import com.smartlibrary.service.LoanService;
import com.smartlibrary.service.PenaltyService;
import com.smartlibrary.service.UserService;
import com.smartlibrary.service.WorkspaceService;
import com.smartlibrary.ui.components.BadgeFactory;
import com.smartlibrary.ui.components.IconFactory;
import com.smartlibrary.ui.components.UiHelper;
import com.smartlibrary.ui.views.AdminBooksView;
import com.smartlibrary.ui.views.AdminDashboardView;
import com.smartlibrary.ui.views.AdminLoansView;
import com.smartlibrary.ui.views.AdminPenaltiesView;
import com.smartlibrary.ui.views.AdminUsersView;
import com.smartlibrary.ui.views.AdminWorkspacesView;
import com.smartlibrary.ui.views.BookCatalogView;
import com.smartlibrary.ui.views.MemberHomeView;
import com.smartlibrary.ui.views.MyLoansView;
import com.smartlibrary.ui.views.MyPenaltiesView;
import com.smartlibrary.ui.views.WorkspaceBookingView;
import com.smartlibrary.util.AsyncTaskUtil;
import com.smartlibrary.util.SessionManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public class MainLayout extends BorderPane {

    private final BookService bookService;
    private final LoanService loanService;
    private final PenaltyService penaltyService;
    private final WorkspaceService workspaceService;
    private final DashboardService dashboardService;
    private final UserService userService;
    private final Runnable onOpenCommandPalette;
    private final Runnable onLogout;

    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private final Label pageTitleLabel = new Label();
    private final Label pageSubtitleLabel = new Label();
    private final VBox contentContainer = new VBox();
    private final ProgressBar loadingBar = new ProgressBar(ProgressBar.INDETERMINATE_PROGRESS);
    private final Button themeToggleBtn = new Button();
    private final Consumer<Boolean> themeListener = this::updateThemeToggleIcon;

    public MainLayout(BookService bookService, LoanService loanService, PenaltyService penaltyService,
                      WorkspaceService workspaceService, DashboardService dashboardService,
                      UserService userService, Runnable onOpenCommandPalette, Runnable onLogout) {
        this.bookService = bookService;
        this.loanService = loanService;
        this.penaltyService = penaltyService;
        this.workspaceService = workspaceService;
        this.dashboardService = dashboardService;
        this.userService = userService;
        this.onOpenCommandPalette = onOpenCommandPalette;
        this.onLogout = onLogout;

        setLeft(buildSidebar());
        setTop(buildTopHeader());

        contentContainer.getStyleClass().add("content-container");
        ScrollPane scrollPane = new ScrollPane(contentContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("content-scroll");
        setCenter(scrollPane);

        ThemeManager.addListener(themeListener);
        updateThemeToggleIcon(ThemeManager.isDarkMode());

        AsyncTaskUtil.setLoadingListener(loading -> {
            loadingBar.setVisible(loading);
            loadingBar.setManaged(loading);
        });

        navigate(SessionManager.getInstance().isAdmin() ? "dashboard" : "home");
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox(4);
        sidebar.getStyleClass().add("sidebar");

        StackPane emblem = new StackPane(IconFactory.create(IconFactory.Icon.LIBRARY, 18, "icon-white"));
        emblem.getStyleClass().add("brand-emblem");
        emblem.setMinSize(36, 36);
        emblem.setPrefSize(36, 36);
        emblem.setMaxSize(36, 36);

        Label brandTitle = new Label("Akıllı Kütüphane");
        brandTitle.getStyleClass().add("brand-title");
        Label brandSub = new Label("Katalog & Alan Yönetimi");
        brandSub.getStyleClass().add("brand-subtitle");
        VBox brandTexts = new VBox(1, brandTitle, brandSub);

        HBox brandBox = new HBox(10, emblem, brandTexts);
        brandBox.setAlignment(Pos.CENTER_LEFT);
        brandBox.setPadding(new Insets(0, 6, 12, 6));
        sidebar.getChildren().add(brandBox);

        addSectionLabel(sidebar, "GENEL MENÜ");
        addNavButton(sidebar, "home", "Ana Sayfa", IconFactory.Icon.HOME);
        addNavButton(sidebar, "catalog", "Kitap Kataloğu", IconFactory.Icon.BOOK);
        addNavButton(sidebar, "myloans", "Ödünçlerim & Bekleme", IconFactory.Icon.BOOKMARK);
        addNavButton(sidebar, "workspaces", "Çalışma Alanları", IconFactory.Icon.DESK);
        addNavButton(sidebar, "mypenalties", "Cezalarım", IconFactory.Icon.RECEIPT);

        if (SessionManager.getInstance().isAdmin()) {
            addSectionLabel(sidebar, "YÖNETİM PANELİ");
            addNavButton(sidebar, "dashboard", "Yönetim Özeti", IconFactory.Icon.DASHBOARD);
            addNavButton(sidebar, "admin_books", "Kitap & Kopya Yönetimi", IconFactory.Icon.LIBRARY);
            addNavButton(sidebar, "admin_loans", "İade & Ödünç İşlemleri", IconFactory.Icon.SWAP);
            addNavButton(sidebar, "admin_penalties", "Ceza Tahsilatı", IconFactory.Icon.WALLET);
            addNavButton(sidebar, "admin_workspaces", "Alan Yönetimi", IconFactory.Icon.BUILDING);
            addNavButton(sidebar, "admin_users", "Üye Yönetimi", IconFactory.Icon.USERS);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        User current = SessionManager.getInstance().getCurrentUser();
        String fullName = current != null ? current.getFullName() : "-";
        String email = current != null ? current.getEmail() : "-";

        StackPane avatar = UiHelper.createAvatar(fullName, 36);
        Label nameLbl = new Label(fullName);
        nameLbl.getStyleClass().add("user-card-name");
        Label emailLbl = new Label(email);
        emailLbl.getStyleClass().add("user-card-email");
        VBox userInfo = new VBox(1, nameLbl, emailLbl);
        HBox.setHgrow(userInfo, Priority.ALWAYS);

        HBox userTop = new HBox(10, avatar, userInfo);
        userTop.setAlignment(Pos.CENTER_LEFT);

        Label roleBadge = BadgeFactory.forUserRole(current != null ? current.getRole() : null);

        Button logoutBtn = new Button("Çıkış Yap");
        logoutBtn.setGraphic(IconFactory.create(IconFactory.Icon.LOGOUT, 13));
        logoutBtn.getStyleClass().addAll("btn-secondary", "btn-sm");
        logoutBtn.setMaxWidth(Double.MAX_VALUE);
        logoutBtn.setOnAction(e -> {
            ThemeManager.removeListener(themeListener);
            SessionManager.getInstance().logout();
            onLogout.run();
        });

        VBox userCard = new VBox(8, userTop, roleBadge, logoutBtn);
        userCard.getStyleClass().add("user-card");
        sidebar.getChildren().addAll(spacer, userCard);
        return sidebar;
    }

    private void addSectionLabel(VBox sidebar, String text) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("sidebar-section-label");
        sidebar.getChildren().add(lbl);
    }

    private void addNavButton(VBox sidebar, String key, String label, IconFactory.Icon icon) {
        Button btn = new Button(label);
        btn.setGraphic(IconFactory.create(icon, 15));
        btn.getStyleClass().add("nav-btn");
        btn.setOnAction(e -> navigate(key));
        navButtons.put(key, btn);
        sidebar.getChildren().add(btn);
    }

    private VBox buildTopHeader() {
        HBox topbar = new HBox(12);
        topbar.getStyleClass().add("topbar");
        topbar.setAlignment(Pos.CENTER_LEFT);

        pageTitleLabel.getStyleClass().add("page-title");
        pageSubtitleLabel.getStyleClass().add("page-subtitle");
        VBox titles = new VBox(2, pageTitleLabel, pageSubtitleLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button quickSearchBtn = new Button();
        quickSearchBtn.getStyleClass().add("search-pill-btn");
        HBox searchContent = new HBox(8);
        searchContent.setAlignment(Pos.CENTER_LEFT);
        Label searchPrompt = new Label("Hızlı Ara...");
        searchPrompt.setStyle("-fx-text-fill: inherit; -fx-font-size: 12.5px;");
        Label kbd = new Label("Ctrl+K");
        kbd.getStyleClass().add("kbd-chip");
        searchContent.getChildren().addAll(IconFactory.create(IconFactory.Icon.SEARCH, 14), searchPrompt, kbd);
        quickSearchBtn.setGraphic(searchContent);
        quickSearchBtn.setOnAction(e -> {
            if (onOpenCommandPalette != null) {
                onOpenCommandPalette.run();
            }
        });

        themeToggleBtn.getStyleClass().add("icon-btn");
        themeToggleBtn.setTooltip(new Tooltip("Açık / Koyu Tema Değiştir"));
        themeToggleBtn.setOnAction(e -> ThemeManager.toggleTheme());

        topbar.getChildren().addAll(titles, spacer, quickSearchBtn, themeToggleBtn);

        loadingBar.getStyleClass().add("top-loading-bar");
        loadingBar.setMaxWidth(Double.MAX_VALUE);
        loadingBar.setVisible(false);
        loadingBar.setManaged(false);

        return new VBox(topbar, loadingBar);
    }

    private void updateThemeToggleIcon(boolean dark) {
        themeToggleBtn.setGraphic(IconFactory.create(
                dark ? IconFactory.Icon.SUN : IconFactory.Icon.MOON, 15));
    }

    public void navigate(String routeKey) {
        highlightNav(routeKey);

        Node view;
        switch (routeKey) {
            case "home" -> {
                setHeader("Ana Sayfa", "Kişisel ödünç, randevu ve ceza özetiniz");
                view = new MemberHomeView(loanService, penaltyService, workspaceService, this::navigate);
            }
            case "catalog" -> {
                setHeader("Kitap Kataloğu", "Kitap arayın, anlık kopya durumunu görün ve ödünç alın");
                view = new BookCatalogView(bookService, loanService);
            }
            case "myloans" -> {
                setHeader("Ödünçlerim & Bekleme Listem", "Aktif ödünçlerinizi ve rezerve edilen kitaplarınızı takip edin");
                view = new MyLoansView(loanService);
            }
            case "workspaces" -> {
                setHeader("Çalışma Masaları & Grup Odaları", "Kat haritasından müsait masa/oda seçin ve çakışmasız randevu alın");
                view = new WorkspaceBookingView(workspaceService);
            }
            case "mypenalties" -> {
                setHeader("Cezalarım", "Gecikme kaynaklı ceza kayıtlarınızı görüntüleyin");
                view = new MyPenaltiesView(penaltyService);
            }
            case "dashboard" -> {
                setHeader("Yönetim Özeti", "Anlık masa doluluk oranı, ödünç istatistikleri ve gecikmiş kitaplar");
                view = new AdminDashboardView(dashboardService);
            }
            case "admin_books" -> {
                setHeader("Kitap & Kopya Yönetimi", "Katalog kitaplarını ve fiziksel kopya barkodlarını yönetin");
                view = new AdminBooksView(bookService);
            }
            case "admin_loans" -> {
                setHeader("İade & Ödünç İşlemleri", "Ödünç kayıtlarını inceleyin ve iadeleri onaylayın");
                view = new AdminLoansView(loanService, penaltyService);
            }
            case "admin_penalties" -> {
                setHeader("Ceza Tahsilatı", "Gecikme cezalarını güncelleyin, tahsil edin veya affedin");
                view = new AdminPenaltiesView(penaltyService);
            }
            case "admin_workspaces" -> {
                setHeader("Çalışma Alanı & Randevu Yönetimi", "Masa/oda ekleyin, bakıma alın ve randevuları yönetin");
                view = new AdminWorkspacesView(workspaceService);
            }
            case "admin_users" -> {
                setHeader("Üye Yönetimi", "Kayıtlı kullanıcıları görüntüleyin, hesap durumunu ve rollerini yönetin");
                view = new AdminUsersView(userService);
            }
            default -> {
                setHeader("Ana Sayfa", "Kütüphane ve Çalışma Alanı Yönetim Sistemi");
                view = new MemberHomeView(loanService, penaltyService, workspaceService, this::navigate);
            }
        }

        contentContainer.getChildren().setAll(view);
        UiHelper.animateEntrance(view);
    }

    public void navigateToCatalogWithSearch(String query) {
        highlightNav("catalog");
        setHeader("Kitap Kataloğu", "Kitap arayın, anlık kopya durumunu görün ve ödünç alın");
        BookCatalogView catalogView = new BookCatalogView(bookService, loanService, query);
        contentContainer.getChildren().setAll(catalogView);
        UiHelper.animateEntrance(catalogView);
    }

    private void highlightNav(String routeKey) {
        for (Map.Entry<String, Button> entry : navButtons.entrySet()) {
            entry.getValue().getStyleClass().remove("nav-btn-active");
            if (entry.getKey().equals(routeKey)) {
                entry.getValue().getStyleClass().add("nav-btn-active");
            }
        }
    }

    private void setHeader(String title, String subtitle) {
        pageTitleLabel.setText(title);
        pageSubtitleLabel.setText(subtitle);
    }
}
