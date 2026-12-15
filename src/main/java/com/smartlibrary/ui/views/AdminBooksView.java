package com.smartlibrary.ui.views;

import com.smartlibrary.model.Book;
import com.smartlibrary.model.BookCopy;
import com.smartlibrary.model.enums.CopyStatus;
import com.smartlibrary.service.BookService;
import com.smartlibrary.ui.ThemeManager;
import com.smartlibrary.ui.components.BadgeFactory;
import com.smartlibrary.ui.components.IconFactory;
import com.smartlibrary.ui.components.ToastManager;
import com.smartlibrary.util.AlertUtil;
import com.smartlibrary.util.AsyncTaskUtil;
import com.smartlibrary.util.DateTimeUtil;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

public class AdminBooksView extends VBox {

    private final BookService bookService;

    private final TextField searchField = new TextField();
    private final TableView<Book> booksTable = new TableView<>();
    private final ObservableList<Book> bookItems = FXCollections.observableArrayList();

    private final TableView<BookCopy> copiesTable = new TableView<>();
    private final ObservableList<BookCopy> copyItems = FXCollections.observableArrayList();
    private final Label selectedBookLabel = new Label("Kopyalarını görmek için yukarıdan bir kitap seçin.");

    public AdminBooksView(BookService bookService) {
        this.bookService = bookService;
        setSpacing(16);

        getChildren().addAll(buildBooksCard(), buildCopiesCard());
        loadBooks();
    }

    private VBox buildBooksCard() {
        VBox card = new VBox(12);
        card.getStyleClass().add("card");

        HBox toolbar = new HBox(10);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        searchField.setPromptText("Kitap, yazar veya ISBN ara...");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setOnAction(e -> loadBooks());

        Button searchBtn = new Button("Ara");
        searchBtn.setGraphic(IconFactory.create(IconFactory.Icon.SEARCH, 13));
        searchBtn.getStyleClass().add("btn-secondary");
        searchBtn.setOnAction(e -> loadBooks());

        Button addBtn = new Button("Yeni Kitap Ekle");
        addBtn.setGraphic(IconFactory.create(IconFactory.Icon.PLUS, 13));
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> openBookDialog(null));

        Button editBtn = new Button("Düzenle");
        editBtn.setGraphic(IconFactory.create(IconFactory.Icon.EDIT, 13));
        editBtn.getStyleClass().add("btn-secondary");
        editBtn.setOnAction(e -> {
            Book sel = booksTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                AlertUtil.showWarning("Seçim Gerekli", "Lütfen düzenlemek için bir kitap seçin.");
                return;
            }
            openBookDialog(sel);
        });

        Button deleteBtn = new Button("Sil");
        deleteBtn.setGraphic(IconFactory.create(IconFactory.Icon.TRASH, 13));
        deleteBtn.getStyleClass().add("btn-danger");
        deleteBtn.setOnAction(e -> handleDeleteBook());

        toolbar.getChildren().addAll(searchField, searchBtn, addBtn, editBtn, deleteBtn);

        booksTable.setItems(bookItems);
        booksTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        booksTable.setPrefHeight(270);
        booksTable.setPlaceholder(new Label("Kitap bulunamadı."));

        TableColumn<Book, String> isbnCol = new TableColumn<>("ISBN");
        isbnCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getIsbn()));
        isbnCol.setMaxWidth(135);

        TableColumn<Book, String> titleCol = new TableColumn<>("Başlık");
        titleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        titleCol.setMinWidth(180);

        TableColumn<Book, String> authorCol = new TableColumn<>("Yazar");
        authorCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAuthor()));

        TableColumn<Book, String> catCol = new TableColumn<>("Kategori");
        catCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory()));

        TableColumn<Book, String> shelfCol = new TableColumn<>("Raf");
        shelfCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getShelfLocation()));
        shelfCol.setMaxWidth(85);

        TableColumn<Book, String> copiesCol = new TableColumn<>("Müsait / Toplam");
        copiesCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getAvailableCopies() + " / " + c.getValue().getTotalCopies()));
        copiesCol.setMaxWidth(120);

        booksTable.getColumns().addAll(List.of(isbnCol, titleCol, authorCol, catCol, shelfCol, copiesCol));
        booksTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> loadCopies(newVal));

        card.getChildren().addAll(toolbar, booksTable);
        return card;
    }

    private VBox buildCopiesCard() {
        VBox card = new VBox(12);
        card.getStyleClass().add("card");

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        selectedBookLabel.getStyleClass().add("card-title");
        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addCopyBtn = new Button("Kopya Ekle");
        addCopyBtn.setGraphic(IconFactory.create(IconFactory.Icon.PLUS, 13));
        addCopyBtn.getStyleClass().add("btn-success");
        addCopyBtn.setOnAction(e -> openAddCopyDialog());

        header.getChildren().addAll(selectedBookLabel, spacer, addCopyBtn);

        copiesTable.setItems(copyItems);
        copiesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        copiesTable.setPrefHeight(220);
        copiesTable.setPlaceholder(new Label("Seçili kitaba ait fiziksel kopya yok."));

        TableColumn<BookCopy, String> barcodeCol = new TableColumn<>("Barkod");
        barcodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBarcode()));
        barcodeCol.setMaxWidth(120);

        TableColumn<BookCopy, CopyStatus> statusCol = new TableColumn<>("Durum");
        statusCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getStatus()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(CopyStatus status, boolean empty) {
                super.updateItem(status, empty);
                setGraphic(empty || status == null ? null : BadgeFactory.forCopyStatus(status));
            }
        });
        statusCol.setMaxWidth(115);

        TableColumn<BookCopy, String> reservedCol = new TableColumn<>("Rezerve Kişi");
        reservedCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getReservedForUserName() != null ? c.getValue().getReservedForUserName() : "-"));

        TableColumn<BookCopy, String> reservedUntilCol = new TableColumn<>("Rezervasyon Bitiş");
        reservedUntilCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getStatus() == CopyStatus.RESERVED
                        ? DateTimeUtil.formatDateTime(c.getValue().getReservedUntil())
                        : "-"));

        TableColumn<BookCopy, String> noteCol = new TableColumn<>("Durum Notu");
        noteCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getConditionNote() != null ? c.getValue().getConditionNote() : "-"));

        TableColumn<BookCopy, BookCopy> actionCol = new TableColumn<>("Kopya İşlemi");
        actionCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        actionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BookCopy copy, boolean empty) {
                super.updateItem(copy, empty);
                if (empty || copy == null || copy.getStatus() == CopyStatus.LOANED) {
                    setGraphic(null);
                    return;
                }
                Button statusBtn = new Button("Durum Değiştir");
                statusBtn.getStyleClass().addAll("btn-secondary", "btn-sm");
                statusBtn.setOnAction(e -> openCopyStatusDialog(copy));

                HBox box = new HBox(6, statusBtn);
                box.setAlignment(Pos.CENTER_LEFT);
                if (copy.getStatus() != CopyStatus.RESERVED) {
                    Button deleteCopyBtn = new Button("Sil");
                    deleteCopyBtn.getStyleClass().addAll("btn-danger", "btn-sm");
                    deleteCopyBtn.setOnAction(e -> handleDeleteCopy(copy));
                    box.getChildren().add(deleteCopyBtn);
                }
                setGraphic(box);
            }
        });
        actionCol.setMinWidth(165);

        copiesTable.getColumns().addAll(List.of(barcodeCol, statusCol, reservedCol, reservedUntilCol, noteCol, actionCol));
        card.getChildren().addAll(header, copiesTable);
        return card;
    }

    private void loadBooks() {
        Book previouslySelected = booksTable.getSelectionModel().getSelectedItem();
        String keyword = searchField.getText();
        AsyncTaskUtil.runAsync(
                () -> bookService.searchBooks(keyword, null, false),
                books -> {
                    bookItems.setAll(books);
                    if (previouslySelected != null) {
                        bookItems.stream()
                                .filter(b -> b.getId() == previouslySelected.getId())
                                .findFirst()
                                .ifPresentOrElse(
                                        b -> booksTable.getSelectionModel().select(b),
                                        () -> {
                                            if (!bookItems.isEmpty()) {
                                                booksTable.getSelectionModel().selectFirst();
                                            }
                                        }
                                );
                    } else if (!bookItems.isEmpty()) {
                        booksTable.getSelectionModel().selectFirst();
                    }
                },
                ex -> AlertUtil.showError("Kitap Listesi Hatası", ex.getMessage())
        );
    }

    private void loadCopies(Book selected) {
        if (selected == null) {
            selectedBookLabel.setText("Kopyalarını görmek için yukarıdan bir kitap seçin.");
            copyItems.clear();
            return;
        }
        selectedBookLabel.setText("Fiziksel Kopyalar: " + selected.getTitle());
        long bookId = selected.getId();
        AsyncTaskUtil.runAsync(
                () -> bookService.getCopiesByBook(bookId),
                copyItems::setAll,
                ex -> AlertUtil.showError("Kopya Yükleme Hatası", ex.getMessage())
        );
    }

    private void openBookDialog(Book existing) {
        Dialog<Book> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Yeni Kitap Ekle" : "Kitap Bilgilerini Düzenle");
        ThemeManager.applyToDialog(dialog);
        ButtonType saveBtn = new ButtonType("Kaydet", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelBtn = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, cancelBtn);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField isbnF = new TextField(existing != null ? existing.getIsbn() : "");
        TextField titleF = new TextField(existing != null ? existing.getTitle() : "");
        TextField authorF = new TextField(existing != null ? existing.getAuthor() : "");
        TextField catF = new TextField(existing != null ? existing.getCategory() : "");
        TextField pubF = new TextField(existing != null && existing.getPublisher() != null ? existing.getPublisher() : "");
        TextField yearF = new TextField(existing != null && existing.getPublishYear() != null ? String.valueOf(existing.getPublishYear()) : "");
        TextField shelfF = new TextField(existing != null && existing.getShelfLocation() != null ? existing.getShelfLocation() : "");
        TextArea descA = new TextArea(existing != null && existing.getDescription() != null ? existing.getDescription() : "");
        descA.setPrefRowCount(3);
        descA.setPrefWidth(280);

        grid.addRow(0, new Label("ISBN *:"), isbnF);
        grid.addRow(1, new Label("Başlık *:"), titleF);
        grid.addRow(2, new Label("Yazar *:"), authorF);
        grid.addRow(3, new Label("Kategori *:"), catF);
        grid.addRow(4, new Label("Yayınevi:"), pubF);
        grid.addRow(5, new Label("Basım Yılı:"), yearF);
        grid.addRow(6, new Label("Raf Konumu:"), shelfF);
        grid.addRow(7, new Label("Açıklama:"), descA);

        dialog.getDialogPane().setContent(grid);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        okBtn.addEventFilter(ActionEvent.ACTION, event -> {
            String yText = yearF.getText().trim();
            if (!yText.isEmpty()) {
                try {
                    Integer.parseInt(yText);
                } catch (NumberFormatException ex) {
                    event.consume();
                    AlertUtil.showError("Doğrulama Hatası", "Basım yılı geçerli bir sayı olmalıdır.");
                }
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != saveBtn) {
                return null;
            }
            Book b = new Book();
            if (existing != null) {
                b.setId(existing.getId());
            }
            b.setIsbn(isbnF.getText().trim());
            b.setTitle(titleF.getText().trim());
            b.setAuthor(authorF.getText().trim());
            b.setCategory(catF.getText().trim());
            b.setPublisher(pubF.getText().trim());
            b.setShelfLocation(shelfF.getText().trim());
            b.setDescription(descA.getText().trim());
            String yText = yearF.getText().trim();
            b.setPublishYear(yText.isEmpty() ? null : Integer.parseInt(yText));
            return b;
        });

        dialog.showAndWait().ifPresent(book -> AsyncTaskUtil.runAsyncVoid(
                () -> {
                    if (existing == null) {
                        bookService.addBook(book);
                    } else {
                        bookService.updateBook(book);
                    }
                },
                () -> {
                    ToastManager.showSuccess("Başarılı",
                            existing == null ? "Yeni kitap kataloğa eklendi." : "Kitap bilgileri güncellendi.");
                    loadBooks();
                },
                ex -> AlertUtil.showError("Kayıt Hatası", ex.getMessage())
        ));
    }

    private void handleDeleteBook() {
        Book sel = booksTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            AlertUtil.showWarning("Seçim Gerekli", "Lütfen silmek için bir kitap seçin.");
            return;
        }
        if (!AlertUtil.showConfirm("Kitap Silme Onayı",
                "\"" + sel.getTitle() + "\" kitabını ve bağlı müsait kopyalarını silmek istediğinize emin misiniz?")) {
            return;
        }
        AsyncTaskUtil.runAsyncVoid(
                () -> bookService.deleteBook(sel.getId()),
                () -> {
                    ToastManager.showInfo("Silindi", "\"" + sel.getTitle() + "\" kitabı silindi.");
                    loadBooks();
                },
                ex -> AlertUtil.showError("Silme Hatası", ex.getMessage())
        );
    }

    private void openAddCopyDialog() {
        Book sel = booksTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            AlertUtil.showWarning("Seçim Gerekli", "Lütfen önce kopya eklenecek kitabı seçin.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Yeni Fiziksel Kopya Ekle");
        ThemeManager.applyToDialog(dialog);
        ButtonType saveBtn = new ButtonType("Kaydet", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelBtn = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, cancelBtn);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField barcodeF = new TextField();
        barcodeF.setPromptText("Örn: LIB-0099");
        TextField noteF = new TextField("Yeni kopya");

        grid.addRow(0, new Label("Kitap:"), new Label(sel.getTitle()));
        grid.addRow(1, new Label("Barkod *:"), barcodeF);
        grid.addRow(2, new Label("Durum Notu:"), noteF);

        dialog.getDialogPane().setContent(grid);
        dialog.showAndWait().ifPresent(btn -> {
            if (btn == saveBtn) {
                String barcode = barcodeF.getText();
                String note = noteF.getText();
                AsyncTaskUtil.runAsync(
                        () -> bookService.addCopy(sel.getId(), barcode, note),
                        created -> {
                            String msg = created.getStatus() == CopyStatus.RESERVED
                                    ? created.getBarcode() + " eklendi ve bekleme listesindeki ilk üye ("
                                    + created.getReservedForUserName() + ") için rezerve edildi."
                                    : created.getBarcode() + " fiziksel kopyası eklendi.";
                            ToastManager.showSuccess("Kopya Eklendi", msg);
                            loadBooks();
                        },
                        ex -> AlertUtil.showError("Kopya Ekleme Hatası", ex.getMessage())
                );
            }
        });
    }

    private void openCopyStatusDialog(BookCopy copy) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Kopya Durumu Güncelle (" + copy.getBarcode() + ")");
        ThemeManager.applyToDialog(dialog);
        ButtonType saveBtn = new ButtonType("Kaydet", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelBtn = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, cancelBtn);

        ComboBox<CopyStatus> statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll(CopyStatus.AVAILABLE, CopyStatus.MAINTENANCE, CopyStatus.LOST);
        statusCombo.setValue(copy.getStatus() == CopyStatus.RESERVED ? CopyStatus.AVAILABLE : copy.getStatus());

        TextField noteF = new TextField(copy.getConditionNote() != null ? copy.getConditionNote() : "");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.addRow(0, new Label("Yeni Durum:"), statusCombo);
        grid.addRow(1, new Label("Durum Notu:"), noteF);

        dialog.getDialogPane().setContent(grid);
        dialog.showAndWait().ifPresent(btn -> {
            if (btn == saveBtn) {
                CopyStatus newStatus = statusCombo.getValue();
                String note = noteF.getText();
                AsyncTaskUtil.runAsyncVoid(
                        () -> bookService.updateCopyStatus(copy.getId(), newStatus, note),
                        () -> {
                            ToastManager.showSuccess("Güncellendi", copy.getBarcode() + " kopya durumu güncellendi.");
                            loadBooks();
                        },
                        ex -> AlertUtil.showError("Güncelleme Hatası", ex.getMessage())
                );
            }
        });
    }

    private void handleDeleteCopy(BookCopy copy) {
        if (!AlertUtil.showConfirm("Kopya Silme Onayı",
                copy.getBarcode() + " barkodlu kopyayı silmek istediğinize emin misiniz?")) {
            return;
        }
        AsyncTaskUtil.runAsyncVoid(
                () -> bookService.deleteCopy(copy.getId()),
                () -> {
                    ToastManager.showInfo("Silindi", copy.getBarcode() + " kopyası silindi.");
                    loadBooks();
                },
                ex -> AlertUtil.showError("Kopya Silme Hatası", ex.getMessage())
        );
    }
}
