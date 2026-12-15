package com.smartlibrary.ui.views;

import com.smartlibrary.exception.LibraryException;
import com.smartlibrary.exception.NoAvailableCopyException;
import com.smartlibrary.model.Book;
import com.smartlibrary.model.User;
import com.smartlibrary.service.BookService;
import com.smartlibrary.service.LoanService;
import com.smartlibrary.ui.ThemeManager;
import com.smartlibrary.ui.components.BadgeFactory;
import com.smartlibrary.ui.components.IconFactory;
import com.smartlibrary.ui.components.ToastManager;
import com.smartlibrary.ui.components.UiHelper;
import com.smartlibrary.util.AlertUtil;
import com.smartlibrary.util.AsyncTaskUtil;
import com.smartlibrary.util.DateTimeUtil;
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
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

public class BookCatalogView extends VBox {

    private final BookService bookService;
    private final LoanService loanService;

    private final TextField searchField = new TextField();
    private final ComboBox<String> categoryCombo = new ComboBox<>();
    private final CheckBox onlyAvailableCheck = new CheckBox("Yalnızca Müsaitler");

    private final Button cardModeBtn = new Button("Kart");
    private final Button tableModeBtn = new Button("Tablo");
    private boolean cardMode = true;

    private final FlowPane cardGrid = new FlowPane(14, 14);
    private final TableView<Book> table = new TableView<>();
    private final StackPane contentContainer = new StackPane();
    private final ObservableList<Book> items = FXCollections.observableArrayList();

    public BookCatalogView(BookService bookService, LoanService loanService) {
        this(bookService, loanService, null);
    }

    public BookCatalogView(BookService bookService, LoanService loanService, String initialQuery) {
        this.bookService = bookService;
        this.loanService = loanService;

        setSpacing(16);
        if (initialQuery != null && !initialQuery.isBlank()) {
            searchField.setText(initialQuery.trim());
        }

        VBox filterCard = buildFilterCard();
        VBox catalogCard = buildCatalogContainer();
        VBox.setVgrow(catalogCard, Priority.ALWAYS);

        getChildren().addAll(filterCard, catalogCard);

        loadCategories();
        loadBooks();
    }

    private VBox buildFilterCard() {
        VBox card = new VBox(10);
        card.getStyleClass().add("card");

        HBox topRow = new HBox(10);
        topRow.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Kitap Kataloğu Arama");
        title.getStyleClass().add("card-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        cardModeBtn.setGraphic(IconFactory.create(IconFactory.Icon.GRID, 13));
        cardModeBtn.getStyleClass().addAll("segmented-btn", "segmented-btn-active");
        cardModeBtn.setOnAction(e -> switchViewMode(true));

        tableModeBtn.setGraphic(IconFactory.create(IconFactory.Icon.LIST, 13));
        tableModeBtn.getStyleClass().add("segmented-btn");
        tableModeBtn.setOnAction(e -> switchViewMode(false));

        HBox viewToggle = new HBox(4, cardModeBtn, tableModeBtn);
        viewToggle.getStyleClass().add("segmented-bar");

        topRow.getChildren().addAll(title, spacer, viewToggle);

        searchField.setPromptText("Başlık, yazar, kategori veya ISBN ile arayın...");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setOnAction(e -> loadBooks());

        categoryCombo.setPrefWidth(190);
        categoryCombo.setOnAction(e -> loadBooks());

        onlyAvailableCheck.setOnAction(e -> loadBooks());

        Button searchBtn = new Button("Ara");
        searchBtn.setGraphic(IconFactory.create(IconFactory.Icon.SEARCH, 13));
        searchBtn.getStyleClass().add("btn-primary");
        searchBtn.setOnAction(e -> loadBooks());

        Button resetBtn = new Button("Temizle");
        resetBtn.getStyleClass().add("btn-secondary");
        resetBtn.setOnAction(e -> {
            searchField.clear();
            if (!categoryCombo.getItems().isEmpty()) {
                categoryCombo.getSelectionModel().selectFirst();
            }
            onlyAvailableCheck.setSelected(false);
            loadBooks();
        });

        HBox row = new HBox(10, searchField, categoryCombo, onlyAvailableCheck, searchBtn, resetBtn);
        row.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(topRow, row);
        return card;
    }

    private VBox buildCatalogContainer() {
        VBox card = new VBox(12);
        card.getStyleClass().add("card");

        configureTable();
        cardGrid.setAlignment(Pos.TOP_LEFT);

        contentContainer.getChildren().setAll(cardGrid);
        VBox.setVgrow(contentContainer, Priority.ALWAYS);

        HBox infoStrip = new HBox(8);
        infoStrip.getStyleClass().add("info-strip");
        infoStrip.setAlignment(Pos.CENTER_LEFT);
        Label info = new Label("İpucu: Müsait kitapları tek tıkla ödünç alabilir, tükenenler için bekleme listesine katılabilirsiniz. Detaylar için kitap kartına tıklayın.");
        info.getStyleClass().add("info-strip-text");
        info.setWrapText(true);
        infoStrip.getChildren().addAll(IconFactory.create(IconFactory.Icon.INFO, 15, "icon-accent"), info);

        card.getChildren().addAll(infoStrip, contentContainer);
        return card;
    }

    private void configureTable() {
        table.setItems(items);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Arama kriterlerine uygun kitap bulunamadı."));
        table.setPrefHeight(500);

        table.setRowFactory(tv -> {
            TableRow<Book> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    openBookDetail(row.getItem());
                }
            });
            return row;
        });

        TableColumn<Book, String> isbnCol = new TableColumn<>("ISBN");
        isbnCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getIsbn()));
        isbnCol.setMaxWidth(135);
        isbnCol.setMinWidth(115);

        TableColumn<Book, String> titleCol = new TableColumn<>("Kitap Adı");
        titleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        titleCol.setMinWidth(170);

        TableColumn<Book, String> authorCol = new TableColumn<>("Yazar");
        authorCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAuthor()));
        authorCol.setMinWidth(135);

        TableColumn<Book, String> catCol = new TableColumn<>("Kategori");
        catCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory()));
        catCol.setMinWidth(125);

        TableColumn<Book, String> shelfCol = new TableColumn<>("Raf");
        shelfCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getShelfLocation() != null ? c.getValue().getShelfLocation() : "-"));
        shelfCol.setMaxWidth(85);
        shelfCol.setMinWidth(70);

        TableColumn<Book, String> copyCol = new TableColumn<>("Müsait / Toplam");
        copyCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getAvailableCopies() + " / " + c.getValue().getTotalCopies()));
        copyCol.setMaxWidth(120);
        copyCol.setMinWidth(105);

        TableColumn<Book, Book> statusCol = new TableColumn<>("Durum");
        statusCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Book book, boolean empty) {
                super.updateItem(book, empty);
                if (empty || book == null) {
                    setGraphic(null);
                    return;
                }
                setGraphic(createBookStatusBadge(book));
            }
        });
        statusCol.setMaxWidth(125);
        statusCol.setMinWidth(110);

        TableColumn<Book, Book> actionCol = new TableColumn<>("İşlem");
        actionCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        actionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Book book, boolean empty) {
                super.updateItem(book, empty);
                if (empty || book == null) {
                    setGraphic(null);
                    return;
                }
                Button primaryBtn = createPrimaryActionButton(book);
                Button detailBtn = new Button("Detay");
                detailBtn.getStyleClass().addAll("btn-secondary", "btn-sm");
                detailBtn.setOnAction(e -> openBookDetail(book));

                HBox box = new HBox(6, primaryBtn, detailBtn);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
            }
        });
        actionCol.setMinWidth(235);

        table.getColumns().addAll(List.of(isbnCol, titleCol, authorCol, catCol, shelfCol, copyCol, statusCol, actionCol));
    }

    private void switchViewMode(boolean toCardMode) {
        this.cardMode = toCardMode;
        cardModeBtn.getStyleClass().remove("segmented-btn-active");
        tableModeBtn.getStyleClass().remove("segmented-btn-active");
        if (toCardMode) {
            cardModeBtn.getStyleClass().add("segmented-btn-active");
            contentContainer.getChildren().setAll(cardGrid);
            renderCardGrid();
        } else {
            tableModeBtn.getStyleClass().add("segmented-btn-active");
            contentContainer.getChildren().setAll(table);
        }
    }

    private void renderCardGrid() {
        cardGrid.getChildren().clear();
        if (items.isEmpty()) {
            Label empty = new Label("Arama kriterlerine uygun kitap bulunamadı.");
            empty.getStyleClass().add("page-subtitle");
            empty.setPadding(new Insets(24));
            cardGrid.getChildren().add(empty);
            return;
        }
        for (Book book : items) {
            cardGrid.getChildren().add(buildBookCard(book));
        }
    }

    private VBox buildBookCard(Book book) {
        VBox card = new VBox(10);
        card.getStyleClass().add("book-card");
        card.setPrefWidth(300);
        card.setMinWidth(280);
        card.setMaxWidth(320);

        String accent = UiHelper.categoryAccentColor(book.getCategory());
        VBox spine = new VBox(4);
        spine.getStyleClass().add("book-spine-box");
        spine.setStyle("-fx-background-color: " + accent + ";");
        spine.setMinWidth(58);
        spine.setPrefWidth(58);
        spine.setAlignment(Pos.CENTER);

        Label initials = new Label(UiHelper.extractInitials(book.getTitle()));
        initials.getStyleClass().add("book-spine-initials");
        Label shelf = new Label(nullOrDash(book.getShelfLocation()));
        shelf.getStyleClass().add("book-spine-shelf");
        spine.getChildren().addAll(initials, shelf);

        Label titleLbl = new Label(book.getTitle());
        titleLbl.getStyleClass().add("book-card-title");
        titleLbl.setWrapText(true);
        titleLbl.setMaxHeight(40);

        Label authorLbl = new Label(book.getAuthor());
        authorLbl.getStyleClass().add("book-card-author");

        Label catBadge = BadgeFactory.create(book.getCategory(), "badge-neutral");
        Label statusBadge = createBookStatusBadge(book);
        HBox badgeRow = new HBox(6, catBadge, statusBadge);
        badgeRow.setAlignment(Pos.CENTER_LEFT);

        Label copyInfo = new Label(book.getAvailableCopies() + " / " + book.getTotalCopies() + " kopya müsait  •  ISBN: " + book.getIsbn());
        copyInfo.getStyleClass().add("stat-subtitle");

        VBox metaCol = new VBox(5, titleLbl, authorLbl, badgeRow, copyInfo);
        HBox.setHgrow(metaCol, Priority.ALWAYS);

        HBox body = new HBox(12, spine, metaCol);
        body.setAlignment(Pos.CENTER_LEFT);
        body.setStyle("-fx-cursor: hand;");
        body.setOnMouseClicked(e -> openBookDetail(book));

        Button primaryBtn = createPrimaryActionButton(book);
        primaryBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(primaryBtn, Priority.ALWAYS);

        Button detailBtn = new Button();
        detailBtn.setGraphic(IconFactory.create(IconFactory.Icon.EYE, 14));
        detailBtn.getStyleClass().addAll("btn-secondary", "btn-sm");
        detailBtn.setOnAction(e -> openBookDetail(book));

        HBox actions = new HBox(8, primaryBtn, detailBtn);
        actions.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(body, actions);
        return card;
    }

    private Label createBookStatusBadge(Book book) {
        if (book.isLoanedByCurrentUser()) {
            return BadgeFactory.create("Sizde Ödünçte", "badge-info");
        } else if (book.isReservedForCurrentUser()) {
            return BadgeFactory.create("Size Rezerve", "badge-purple");
        } else if (book.getAvailableCopies() > 0) {
            return BadgeFactory.create("Müsait", "badge-success");
        } else if (book.isOnWaitlistForCurrentUser()) {
            return BadgeFactory.create("Bekleme Listesinde", "badge-warning");
        } else {
            return BadgeFactory.create("Tükendi", "badge-danger");
        }
    }

    private Button createPrimaryActionButton(Book book) {
        Button btn;
        if (book.isLoanedByCurrentUser()) {
            btn = new Button("Zaten Ödünçte");
            btn.getStyleClass().addAll("btn-secondary", "btn-sm");
            btn.setDisable(true);
        } else if (book.isReservedForCurrentUser()) {
            btn = new Button("Rezerveyi Al");
            btn.getStyleClass().addAll("btn-primary", "btn-sm");
            btn.setOnAction(e -> handleBorrow(book));
        } else if (book.getAvailableCopies() > 0) {
            btn = new Button("Ödünç Al");
            btn.getStyleClass().addAll("btn-success", "btn-sm");
            btn.setOnAction(e -> handleBorrow(book));
        } else if (book.isOnWaitlistForCurrentUser()) {
            btn = new Button("Bekleme Listesinden Ayrıl");
            btn.getStyleClass().addAll("btn-danger", "btn-sm");
            btn.setOnAction(e -> handleLeaveWaitlist(book));
        } else {
            btn = new Button("Bekleme Listesine Katıl");
            btn.getStyleClass().addAll("btn-warning", "btn-sm");
            btn.setOnAction(e -> handleJoinWaitlist(book));
        }
        return btn;
    }

    private void loadCategories() {
        AsyncTaskUtil.runAsync(
                bookService::getCategories,
                categories -> {
                    categoryCombo.getItems().clear();
                    categoryCombo.getItems().add("Tümü");
                    categoryCombo.getItems().addAll(categories);
                    categoryCombo.getSelectionModel().selectFirst();
                },
                ex -> AlertUtil.showError("Kategori Hatası", ex.getMessage())
        );
    }

    private void loadBooks() {
        String keyword = searchField.getText();
        String cat = categoryCombo.getValue();
        boolean onlyAvail = onlyAvailableCheck.isSelected();
        AsyncTaskUtil.runAsync(
                () -> bookService.searchBooks(keyword, cat, onlyAvail),
                books -> {
                    items.setAll(books);
                    if (cardMode) {
                        renderCardGrid();
                    }
                },
                ex -> {
                    if (ex instanceof LibraryException) {
                        AlertUtil.showError("Katalog Yükleme Hatası", ex.getMessage());
                    } else {
                        AlertUtil.showError("Beklenmeyen Hata", ex.getMessage());
                    }
                }
        );
    }

    private void openBookDetail(Book selected) {
        AsyncTaskUtil.runAsync(
                () -> bookService.getBookById(selected.getId()),
                book -> {
                    Dialog<Void> dialog = new Dialog<>();
                    dialog.setTitle("Kitap Detayları: " + book.getTitle());
                    ThemeManager.applyToDialog(dialog);
                    dialog.getDialogPane().getButtonTypes().add(new ButtonType("Kapat", ButtonBar.ButtonData.CANCEL_CLOSE));

                    GridPane grid = new GridPane();
                    grid.setHgap(12);
                    grid.setVgap(8);
                    grid.setPadding(new Insets(16));

                    grid.addRow(0, boldLabel("ISBN:"), new Label(book.getIsbn()));
                    grid.addRow(1, boldLabel("Başlık:"), new Label(book.getTitle()));
                    grid.addRow(2, boldLabel("Yazar:"), new Label(book.getAuthor()));
                    grid.addRow(3, boldLabel("Kategori:"), new Label(book.getCategory()));
                    grid.addRow(4, boldLabel("Yayınevi:"), new Label(nullOrDash(book.getPublisher())));
                    grid.addRow(5, boldLabel("Basım Yılı:"), new Label(book.getPublishYear() != null ? String.valueOf(book.getPublishYear()) : "-"));
                    grid.addRow(6, boldLabel("Raf Konumu:"), new Label(nullOrDash(book.getShelfLocation())));
                    grid.addRow(7, boldLabel("Kopya Durumu:"), new Label(book.getAvailableCopies() + " müsait / " + book.getTotalCopies() + " toplam"));

                    TextArea descArea = new TextArea(nullOrDash(book.getDescription()));
                    descArea.setEditable(false);
                    descArea.setWrapText(true);
                    descArea.setPrefRowCount(4);
                    descArea.setPrefWidth(340);
                    grid.addRow(8, boldLabel("Açıklama:"), descArea);

                    dialog.getDialogPane().setContent(grid);
                    dialog.showAndWait();
                },
                ex -> AlertUtil.showError("Kitap Detayı Hatası", ex.getMessage())
        );
    }

    private Label boldLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        return l;
    }

    private String nullOrDash(String text) {
        return (text == null || text.isBlank()) ? "-" : text;
    }

    private void handleBorrow(Book book) {
        User current = SessionManager.getInstance().getCurrentUser();
        if (current == null) {
            return;
        }
        if (!AlertUtil.showConfirm("Ödünç Alma Onayı",
                "\"" + book.getTitle() + "\" kitabını ödünç almak istediğinize emin misiniz?")) {
            return;
        }
        AsyncTaskUtil.runAsync(
                () -> loanService.borrowBook(current.getId(), book.getId()),
                loan -> {
                    ToastManager.showSuccess("Ödünç İşlemi Başarılı",
                            book.getTitle() + " (" + loan.getBarcode() + ") • Son İade: "
                                    + DateTimeUtil.formatDateTime(loan.getDueDate()));
                    loadBooks();
                },
                ex -> {
                    if (ex instanceof NoAvailableCopyException) {
                        if (AlertUtil.showConfirm("Müsait Kopya Kalmadı",
                                ex.getMessage() + "\n\nŞimdi bekleme listesine katılmak ister misiniz?")) {
                            handleJoinWaitlist(book);
                        } else {
                            loadBooks();
                        }
                    } else if (ex instanceof LibraryException) {
                        AlertUtil.showWarning("Ödünç Alınamadı", ex.getMessage());
                        loadBooks();
                    } else {
                        AlertUtil.showError("Sistem Hatası", ex.getMessage());
                    }
                }
        );
    }

    private void handleJoinWaitlist(Book book) {
        User current = SessionManager.getInstance().getCurrentUser();
        if (current == null) {
            return;
        }
        AsyncTaskUtil.runAsyncVoid(
                () -> loanService.joinWaitlist(current.getId(), book.getId()),
                () -> {
                    ToastManager.showInfo("Bekleme Listesine Eklendiniz",
                            "\"" + book.getTitle() + "\" için sıraya alındınız. Kopya boşa çıktığında sizin için ayrılacaktır.");
                    loadBooks();
                },
                ex -> {
                    if (ex instanceof LibraryException) {
                        AlertUtil.showWarning("Bekleme Listesi Uyarısı", ex.getMessage());
                    } else {
                        AlertUtil.showError("Sistem Hatası", ex.getMessage());
                    }
                }
        );
    }

    private void handleLeaveWaitlist(Book book) {
        User current = SessionManager.getInstance().getCurrentUser();
        Long waitlistId = book.getCurrentUserWaitlistId();
        if (current == null || waitlistId == null) {
            return;
        }
        if (!AlertUtil.showConfirm("Bekleme Listesinden Ayrıl",
                "\"" + book.getTitle() + "\" kitabı için bekleme listesinden ayrılmak istiyor musunuz?")) {
            return;
        }
        AsyncTaskUtil.runAsyncVoid(
                () -> loanService.cancelWaitlist(waitlistId, current.getId()),
                () -> {
                    ToastManager.showInfo("Bekleme Listesinden Ayrıldınız",
                            "\"" + book.getTitle() + "\" için bekleme talebiniz iptal edildi.");
                    loadBooks();
                },
                ex -> AlertUtil.showError("İşlem Hatası", ex.getMessage())
        );
    }
}
