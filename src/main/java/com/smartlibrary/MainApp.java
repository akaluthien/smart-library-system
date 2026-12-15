package com.smartlibrary;

import com.smartlibrary.config.AppConfig;
import com.smartlibrary.config.DatabaseManager;
import com.smartlibrary.service.AuthService;
import com.smartlibrary.service.BookService;
import com.smartlibrary.service.DashboardService;
import com.smartlibrary.service.LoanService;
import com.smartlibrary.service.PenaltyService;
import com.smartlibrary.service.UserService;
import com.smartlibrary.service.WorkspaceService;
import com.smartlibrary.ui.MainLayout;
import com.smartlibrary.ui.ThemeManager;
import com.smartlibrary.ui.components.CommandPalette;
import com.smartlibrary.ui.components.ToastManager;
import com.smartlibrary.ui.views.AuthView;
import com.smartlibrary.util.AlertUtil;
import com.smartlibrary.util.AsyncTaskUtil;
import com.smartlibrary.util.BackgroundJobManager;
import com.smartlibrary.util.SessionManager;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.sql.SQLException;

public class MainApp extends Application {

    private final AuthService authService = new AuthService();
    private final UserService userService = new UserService();
    private final BookService bookService = new BookService();
    private final LoanService loanService = new LoanService();
    private final PenaltyService penaltyService = new PenaltyService();
    private final WorkspaceService workspaceService = new WorkspaceService();
    private final DashboardService dashboardService = new DashboardService(penaltyService, workspaceService, loanService);
    private final BackgroundJobManager backgroundJobManager = new BackgroundJobManager(workspaceService, penaltyService, loanService);

    private final StackPane contentLayer = new StackPane();
    private final StackPane overlayLayer = new StackPane();
    private final VBox toastLayer = new VBox(10);

    private CommandPalette activePalette;

    @Override
    public void start(Stage stage) {
        stage.setTitle("Akıllı Kütüphane ve Çalışma Alanı Yönetim Sistemi");
        stage.setMinWidth(1080);
        stage.setMinHeight(720);

        verifyDatabaseConnectionAsync();
        backgroundJobManager.start();

        overlayLayer.setPickOnBounds(false);

        toastLayer.setAlignment(Pos.BOTTOM_RIGHT);
        toastLayer.setPadding(new Insets(20));
        toastLayer.setPickOnBounds(false);
        ToastManager.init(toastLayer);

        StackPane appRoot = new StackPane(contentLayer, overlayLayer, toastLayer);
        Scene mainScene = new Scene(appRoot, 1260, 800);
        ThemeManager.applyToScene(mainScene);

        KeyCombination ctrlK = new KeyCodeCombination(KeyCode.K, KeyCombination.CONTROL_DOWN);
        mainScene.getAccelerators().put(ctrlK, () -> {
            if (activePalette != null && SessionManager.getInstance().isLoggedIn()) {
                activePalette.open();
            }
        });

        showAuthView();

        stage.setScene(mainScene);
        stage.show();
    }

    private AuthView createAuthView() {
        return new AuthView(authService, user -> showMainLayout());
    }

    private void showMainLayout() {
        final MainLayout[] layoutRef = new MainLayout[1];
        CommandPalette palette = new CommandPalette(
                bookService,
                route -> layoutRef[0].navigate(route),
                query -> layoutRef[0].navigateToCatalogWithSearch(query)
        );
        MainLayout layout = new MainLayout(
                bookService,
                loanService,
                penaltyService,
                workspaceService,
                dashboardService,
                userService,
                palette::open,
                this::showAuthView
        );
        layoutRef[0] = layout;
        activePalette = palette;
        overlayLayer.getChildren().setAll(palette);
        setContent(layout);
    }

    private void showAuthView() {
        AsyncTaskUtil.setLoadingListener(null);
        activePalette = null;
        overlayLayer.getChildren().clear();
        setContent(createAuthView());
    }

    private void setContent(Parent root) {
        contentLayer.getChildren().setAll(root);
    }

    private void verifyDatabaseConnectionAsync() {
        AsyncTaskUtil.runAsyncVoid(() -> {
            try {
                DatabaseManager.testConnection();
            } catch (SQLException ex) {
                throw new RuntimeException(ex);
            }
        }, null, err -> {
            Throwable cause = err.getCause() != null ? err.getCause() : err;
            AlertUtil.showError("Veritabanı Bağlantı Hatası",
                    "MySQL veritabanına bağlanılamadı.\n\n"
                            + "Lütfen aşağıdakileri kontrol edin:\n"
                            + "1. MySQL sunucusunun çalıştığından emin olun.\n"
                            + "2. sql/schema.sql ve sql/seed.sql dosyalarını çalıştırın.\n"
                            + "3. config.properties (" + AppConfig.getActiveSource() + ") içindeki url, username ve password değerlerini kontrol edin.\n\n"
                            + "Detay: " + cause.getMessage());
        });
    }

    @Override
    public void stop() {
        backgroundJobManager.stop();
        AsyncTaskUtil.shutdown();
        DatabaseManager.shutdown();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
