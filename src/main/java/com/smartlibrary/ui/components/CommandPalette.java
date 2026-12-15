package com.smartlibrary.ui.components;

import com.smartlibrary.model.Book;
import com.smartlibrary.service.BookService;
import com.smartlibrary.util.AsyncTaskUtil;
import com.smartlibrary.util.SessionManager;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * Ctrl+K veya üst arama çubuğu ile açılan Spotlight tarzı hızlı gezinme ve kitap arama penceresi.
 */
public class CommandPalette extends StackPane {

    private record PaletteEntry(String title, String subtitle, IconFactory.Icon icon, Runnable action) {
    }

    private record RouteDef(String key, String title, String subtitle, IconFactory.Icon icon, boolean adminOnly) {
    }

    private static final List<RouteDef> ROUTES = List.of(
            new RouteDef("home", "Ana Sayfa", "Kişisel özet ve hızlı işlemler", IconFactory.Icon.HOME, false),
            new RouteDef("catalog", "Kitap Kataloğu", "Kitap ara, detay gör ve ödünç al", IconFactory.Icon.BOOK, false),
            new RouteDef("myloans", "Ödünçlerim & Bekleme Listem", "Aktif ödünçler ve ayrılan kopyalar", IconFactory.Icon.BOOKMARK, false),
            new RouteDef("workspaces", "Çalışma Alanları", "Masa & grup odası randevuları", IconFactory.Icon.DESK, false),
            new RouteDef("mypenalties", "Cezalarım", "Gecikme cezası kayıtları", IconFactory.Icon.RECEIPT, false),
            new RouteDef("dashboard", "Yönetim Özeti", "Anlık doluluk, grafikler ve gecikmişler", IconFactory.Icon.DASHBOARD, true),
            new RouteDef("admin_books", "Kitap & Kopya Yönetimi", "Katalog ve barkod yönetimi", IconFactory.Icon.LIBRARY, true),
            new RouteDef("admin_loans", "İade & Ödünç İşlemleri", "Ödünç takibi ve iade onayı", IconFactory.Icon.SWAP, true),
            new RouteDef("admin_penalties", "Ceza Tahsilatı", "Ceza tahsilat ve affetme", IconFactory.Icon.WALLET, true),
            new RouteDef("admin_workspaces", "Alan Yönetimi", "Çalışma alanları ve randevu takibi", IconFactory.Icon.BUILDING, true),
            new RouteDef("admin_users", "Üye Yönetimi", "Üyeler, roller ve hesap durumları", IconFactory.Icon.USERS, true)
    );

    private final BookService bookService;
    private final Consumer<String> onNavigateRoute;
    private final Consumer<String> onOpenBookSearch;

    private final TextField searchInput = new TextField();
    private final VBox resultsBox = new VBox(4);
    private final List<PaletteEntry> renderedEntries = new ArrayList<>();
    private final List<HBox> renderedRows = new ArrayList<>();
    private final AtomicLong searchSeq = new AtomicLong(0);
    private int selectedIndex = 0;

    public CommandPalette(BookService bookService,
                          Consumer<String> onNavigateRoute,
                          Consumer<String> onOpenBookSearch) {
        this.bookService = bookService;
        this.onNavigateRoute = onNavigateRoute;
        this.onOpenBookSearch = onOpenBookSearch;

        getStyleClass().add("palette-backdrop");
        setAlignment(Pos.TOP_CENTER);
        setPadding(new Insets(72, 24, 24, 24));
        setVisible(false);
        setManaged(false);

        VBox card = new VBox(10);
        card.getStyleClass().add("palette-card");
        card.setMaxWidth(560);
        card.setPrefWidth(560);
        card.setMaxHeight(460);

        HBox searchRow = new HBox(10);
        searchRow.setAlignment(Pos.CENTER_LEFT);
        searchRow.setPadding(new Insets(2, 6, 2, 6));

        Region searchIcon = IconFactory.create(IconFactory.Icon.SEARCH, 16);
        searchInput.getStyleClass().add("palette-input");
        searchInput.setPromptText("Sayfa adı veya kitap başlığı / yazar / ISBN yazın...");
        HBox.setHgrow(searchInput, Priority.ALWAYS);

        Label escChip = new Label("ESC");
        escChip.getStyleClass().add("kbd-chip");
        searchRow.getChildren().addAll(searchIcon, searchInput, escChip);

        ScrollPane scroll = new ScrollPane(resultsBox);
        scroll.setFitToWidth(true);
        scroll.setMaxHeight(360);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent;");

        card.getChildren().addAll(searchRow, new Separator(), scroll);
        getChildren().add(card);

        setOnMouseClicked(e -> {
            if (e.getTarget() == this) {
                close();
            }
        });
        card.setOnMouseClicked(javafx.event.Event::consume);

        searchInput.textProperty().addListener((obs, oldVal, newVal) -> refreshResults(newVal));
        addEventFilter(KeyEvent.KEY_PRESSED, this::handleKeyPress);
    }

    public void open() {
        setVisible(true);
        setManaged(true);
        searchInput.clear();
        refreshResults("");
        Platform.runLater(() -> {
            searchInput.requestFocus();
            searchInput.selectAll();
        });
    }

    public void close() {
        setVisible(false);
        setManaged(false);
    }

    private void handleKeyPress(KeyEvent event) {
        if (event.getCode() == KeyCode.ESCAPE) {
            close();
            event.consume();
        } else if (event.getCode() == KeyCode.DOWN) {
            moveSelection(1);
            event.consume();
        } else if (event.getCode() == KeyCode.UP) {
            moveSelection(-1);
            event.consume();
        } else if (event.getCode() == KeyCode.ENTER) {
            if (!renderedEntries.isEmpty() && selectedIndex >= 0 && selectedIndex < renderedEntries.size()) {
                Runnable action = renderedEntries.get(selectedIndex).action();
                close();
                action.run();
            }
            event.consume();
        }
    }

    private void moveSelection(int delta) {
        if (renderedRows.isEmpty()) {
            return;
        }
        selectedIndex = Math.floorMod(selectedIndex + delta, renderedRows.size());
        updateSelectionStyles();
    }

    private void updateSelectionStyles() {
        for (int i = 0; i < renderedRows.size(); i++) {
            HBox row = renderedRows.get(i);
            row.getStyleClass().remove("palette-item-active");
            if (i == selectedIndex) {
                row.getStyleClass().add("palette-item-active");
            }
        }
    }

    private void refreshResults(String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.trim();
        String lower = query.toLowerCase(new Locale("tr", "TR"));
        boolean isAdmin = SessionManager.getInstance().isAdmin();

        List<PaletteEntry> routeMatches = new ArrayList<>();
        for (RouteDef r : ROUTES) {
            if (r.adminOnly && !isAdmin) {
                continue;
            }
            if (lower.isEmpty()
                    || r.title.toLowerCase(new Locale("tr", "TR")).contains(lower)
                    || r.subtitle.toLowerCase(new Locale("tr", "TR")).contains(lower)) {
                routeMatches.add(new PaletteEntry(r.title, r.subtitle, r.icon, () -> onNavigateRoute.accept(r.key)));
            }
        }

        render(routeMatches, List.of(), query.length() >= 2);

        long seq = searchSeq.incrementAndGet();
        if (query.length() >= 2) {
            AsyncTaskUtil.runAsync(
                    () -> bookService.searchBooks(query, null, false),
                    books -> {
                        if (searchSeq.get() != seq || !isVisible()) {
                            return;
                        }
                        List<PaletteEntry> bookMatches = new ArrayList<>();
                        int limit = Math.min(6, books.size());
                        for (int i = 0; i < limit; i++) {
                            Book b = books.get(i);
                            String avail = b.getAvailableCopies() + "/" + b.getTotalCopies() + " müsait";
                            String sub = b.getAuthor() + "  •  " + b.getCategory() + "  •  " + avail;
                            bookMatches.add(new PaletteEntry(
                                    b.getTitle(),
                                    sub,
                                    IconFactory.Icon.BOOK,
                                    () -> onOpenBookSearch.accept(b.getTitle())
                            ));
                        }
                        render(routeMatches, bookMatches, false);
                    },
                    ex -> {
                        if (searchSeq.get() == seq) {
                            render(routeMatches, List.of(), false);
                        }
                    }
            );
        }
    }

    private void render(List<PaletteEntry> routeMatches, List<PaletteEntry> bookMatches, boolean loadingBooks) {
        resultsBox.getChildren().clear();
        renderedEntries.clear();
        renderedRows.clear();
        selectedIndex = 0;

        if (!routeMatches.isEmpty()) {
            Label sec = new Label("SAYFALAR");
            sec.getStyleClass().add("palette-section-label");
            resultsBox.getChildren().add(sec);
            for (PaletteEntry entry : routeMatches) {
                addRow(entry);
            }
        }

        if (loadingBooks) {
            Label loading = new Label("Kitap kataloğu aranıyor...");
            loading.getStyleClass().add("palette-section-label");
            resultsBox.getChildren().add(loading);
        } else if (!bookMatches.isEmpty()) {
            Label sec = new Label("KİTAP KATALOĞU");
            sec.getStyleClass().add("palette-section-label");
            resultsBox.getChildren().add(sec);
            for (PaletteEntry entry : bookMatches) {
                addRow(entry);
            }
        }

        if (renderedEntries.isEmpty() && !loadingBooks) {
            Label empty = new Label("Eşleşen sayfa veya kitap bulunamadı.");
            empty.getStyleClass().add("page-subtitle");
            empty.setPadding(new Insets(12));
            resultsBox.getChildren().add(empty);
        } else {
            updateSelectionStyles();
        }
    }

    private void addRow(PaletteEntry entry) {
        int idx = renderedEntries.size();
        renderedEntries.add(entry);

        HBox row = new HBox(10);
        row.getStyleClass().add("palette-item");
        row.setAlignment(Pos.CENTER_LEFT);

        Region icon = IconFactory.create(entry.icon(), 15);
        VBox text = new VBox(1);
        HBox.setHgrow(text, Priority.ALWAYS);
        Label title = new Label(entry.title());
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        Label sub = new Label(entry.subtitle());
        sub.getStyleClass().add("page-subtitle");
        text.getChildren().addAll(title, sub);

        row.getChildren().addAll(icon, text);
        row.setOnMouseEntered(e -> {
            selectedIndex = idx;
            updateSelectionStyles();
        });
        row.setOnMouseClicked(e -> {
            close();
            entry.action().run();
        });

        renderedRows.add(row);
        resultsBox.getChildren().add(row);
    }
}
