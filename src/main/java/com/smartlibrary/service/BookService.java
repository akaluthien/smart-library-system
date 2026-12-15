package com.smartlibrary.service;

import com.smartlibrary.dao.BookCopyDao;
import com.smartlibrary.dao.BookDao;
import com.smartlibrary.dao.WaitlistDao;
import com.smartlibrary.exception.LibraryException;
import com.smartlibrary.model.Book;
import com.smartlibrary.model.BookCopy;
import com.smartlibrary.model.User;
import com.smartlibrary.model.WaitlistEntry;
import com.smartlibrary.model.enums.CopyStatus;
import com.smartlibrary.util.SessionManager;
import com.smartlibrary.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class BookService {

    private static final String ADMIN_MSG = "Bu işlem için yönetici yetkisi gereklidir.";

    private final BookDao bookDao = new BookDao();
    private final BookCopyDao copyDao = new BookCopyDao();
    private final WaitlistDao waitlistDao = new WaitlistDao();

    public List<Book> searchBooks(String keyword, String category, boolean onlyAvailable) {
        User current = SessionManager.getInstance().getCurrentUser();
        Long userId = current != null ? current.getId() : null;
        try {
            return bookDao.searchBooks(keyword, category, onlyAvailable, userId);
        } catch (SQLException e) {
            throw new LibraryException("Kitaplar listelenirken hata oluştu: " + e.getMessage(), e);
        }
    }

    public Book getBookById(long bookId) {
        try {
            return bookDao.findById(bookId)
                    .orElseThrow(() -> new LibraryException("Kitap bulunamadı."));
        } catch (SQLException e) {
            throw new LibraryException("Kitap detayları yüklenemedi: " + e.getMessage(), e);
        }
    }

    public List<String> getCategories() {
        try {
            return bookDao.findAllCategories();
        } catch (SQLException e) {
            throw new LibraryException("Kategoriler yüklenemedi: " + e.getMessage(), e);
        }
    }

    public List<BookCopy> getCopiesByBook(long bookId) {
        try {
            return copyDao.findByBookId(bookId);
        } catch (SQLException e) {
            throw new LibraryException("Kitap kopyaları yüklenemedi: " + e.getMessage(), e);
        }
    }

    public long addBook(Book book) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        validateBook(book);
        try {
            if (bookDao.existsByIsbn(book.getIsbn().trim(), null)) {
                throw new LibraryException("Bu ISBN numarasına sahip bir kitap zaten mevcut.");
            }
            return bookDao.insert(book);
        } catch (SQLException e) {
            throw new LibraryException("Kitap eklenirken veritabanı hatası oluştu: " + e.getMessage(), e);
        }
    }

    public void updateBook(Book book) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        validateBook(book);
        try {
            if (bookDao.existsByIsbn(book.getIsbn().trim(), book.getId())) {
                throw new LibraryException("Bu ISBN numarası başka bir kitap tarafından kullanılıyor.");
            }
            bookDao.update(book);
        } catch (SQLException e) {
            throw new LibraryException("Kitap güncellenirken hata oluştu: " + e.getMessage(), e);
        }
    }

    public void deleteBook(long bookId) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        try {
            bookDao.delete(bookId);
        } catch (SQLException e) {
            throw new LibraryException("Kitap silinemedi. Aktif veya geçmiş ödünç kayıtları bağlı olabilir.", e);
        }
    }

    public BookCopy addCopy(long bookId, String barcode, String conditionNote) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        String cleanBarcode = ValidationUtil.requireNotBlank(barcode, "Kopya barkodu").toUpperCase();
        ValidationUtil.requireMaxLength(cleanBarcode, 40, "Barkod");
        String cleanNote = conditionNote != null ? conditionNote.trim() : "Yeni kopya";
        ValidationUtil.requireMaxLength(cleanNote, 255, "Durum Notu");

        return ServiceSupport.inTransaction(conn -> {
            if (copyDao.existsByBarcode(conn, cleanBarcode)) {
                throw new LibraryException("Bu barkod numarası zaten kullanılıyor: " + cleanBarcode);
            }
            BookCopy copy = new BookCopy();
            copy.setBookId(bookId);
            copy.setBarcode(cleanBarcode);
            copy.setStatus(CopyStatus.AVAILABLE);
            copy.setConditionNote(cleanNote);
            long copyId = copyDao.insert(conn, copy);

            Optional<WaitlistEntry> assigned = ServiceSupport.assignCopyToNextWaitlistOrMakeAvailable(
                    conn, copyDao, waitlistDao, bookId, copyId);
            if (assigned.isPresent()) {
                copy.setStatus(CopyStatus.RESERVED);
                copy.setReservedForUserId(assigned.get().getUserId());
                copy.setReservedForUserName(assigned.get().getUserName());
            }
            return copy;
        }, "Kopya eklenirken hata oluştu");
    }

    public void updateCopyStatus(long copyId, CopyStatus newStatus, String conditionNote) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        if (newStatus == null) {
            throw new LibraryException("Yeni kopya durumu seçilmelidir.");
        }
        if (newStatus == CopyStatus.LOANED || newStatus == CopyStatus.RESERVED) {
            throw new LibraryException("Kopya durumu manuel olarak Ödünçte veya Rezerve yapılamaz.");
        }
        String cleanNote = conditionNote != null ? conditionNote.trim() : "";
        ValidationUtil.requireMaxLength(cleanNote, 255, "Durum Notu");

        ServiceSupport.inTransactionVoid(conn -> {
            BookCopy existing = copyDao.findByIdForUpdate(conn, copyId)
                    .orElseThrow(() -> new LibraryException("Kopya bulunamadı."));
            if (existing.getStatus() == CopyStatus.LOANED) {
                throw new LibraryException("Ödünçteki bir kopyanın durumu iade alınmadan değiştirilemez.");
            }

            if (existing.getStatus() == CopyStatus.RESERVED) {
                if (newStatus == CopyStatus.MAINTENANCE || newStatus == CopyStatus.LOST) {
                    // Kopya hasarlı/kayıp olduysa üyenin bekleme sırası korunur.
                    waitlistDao.revertNotifiedToWaitingForCopy(conn, copyId);
                    copyDao.updateStatusAndNote(conn, copyId, newStatus, null, null, cleanNote);
                } else {
                    waitlistDao.markCancelledForCopy(conn, copyId);
                    copyDao.updateStatusAndNote(conn, copyId, CopyStatus.AVAILABLE, null, null, cleanNote);
                    ServiceSupport.assignCopyToNextWaitlistOrMakeAvailable(
                            conn, copyDao, waitlistDao, existing.getBookId(), copyId);
                }
                return;
            }

            if ((existing.getStatus() == CopyStatus.MAINTENANCE || existing.getStatus() == CopyStatus.LOST)
                    && newStatus == CopyStatus.AVAILABLE) {
                copyDao.updateStatusAndNote(conn, copyId, CopyStatus.AVAILABLE, null, null, cleanNote);
                ServiceSupport.assignCopyToNextWaitlistOrMakeAvailable(
                        conn, copyDao, waitlistDao, existing.getBookId(), copyId);
                return;
            }

            copyDao.updateStatusAndNote(conn, copyId, newStatus, null, null, cleanNote);
        }, "Kopya durumu güncellenemedi");
    }

    public void deleteCopy(long copyId) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        ServiceSupport.inTransactionVoid(conn -> {
            BookCopy existing = copyDao.findByIdForUpdate(conn, copyId)
                    .orElseThrow(() -> new LibraryException("Kopya bulunamadı."));
            if (existing.getStatus() == CopyStatus.LOANED || existing.getStatus() == CopyStatus.RESERVED) {
                throw new LibraryException("Ödünçte veya rezerve edilmiş bir kopya silinemez.");
            }
            try {
                copyDao.delete(conn, copyId);
            } catch (SQLException e) {
                throw new LibraryException("Kopya silinemedi. Bu kopyaya ait geçmiş ödünç kayıtları bulunuyor olabilir.", e);
            }
        }, "Kopya silinemedi");
    }

    private void validateBook(Book book) {
        if (book == null) {
            throw new LibraryException("Kitap bilgisi eksik.");
        }
        ValidationUtil.requireNotBlank(book.getIsbn(), "ISBN");
        ValidationUtil.requireMaxLength(book.getIsbn(), 20, "ISBN");

        ValidationUtil.requireNotBlank(book.getTitle(), "Kitap başlığı");
        ValidationUtil.requireMaxLength(book.getTitle(), 200, "Kitap başlığı");

        ValidationUtil.requireNotBlank(book.getAuthor(), "Yazar adı");
        ValidationUtil.requireMaxLength(book.getAuthor(), 150, "Yazar adı");

        ValidationUtil.requireNotBlank(book.getCategory(), "Kategori");
        ValidationUtil.requireMaxLength(book.getCategory(), 80, "Kategori");

        ValidationUtil.requireMaxLength(book.getPublisher(), 120, "Yayınevi");
        ValidationUtil.requireMaxLength(book.getShelfLocation(), 50, "Raf konumu");

        if (book.getPublishYear() != null && (book.getPublishYear() < 1000 || book.getPublishYear() > 2100)) {
            throw new LibraryException("Basım yılı 1000 ile 2100 arasında olmalıdır.");
        }
    }
}
