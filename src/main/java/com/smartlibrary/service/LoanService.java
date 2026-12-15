package com.smartlibrary.service;

import com.smartlibrary.config.AppConfig;
import com.smartlibrary.dao.BookCopyDao;
import com.smartlibrary.dao.LoanDao;
import com.smartlibrary.dao.PenaltyDao;
import com.smartlibrary.dao.WaitlistDao;
import com.smartlibrary.exception.LibraryException;
import com.smartlibrary.exception.NoAvailableCopyException;
import com.smartlibrary.exception.UnauthorizedException;
import com.smartlibrary.model.BookCopy;
import com.smartlibrary.model.Loan;
import com.smartlibrary.model.ReturnResult;
import com.smartlibrary.model.WaitlistEntry;
import com.smartlibrary.model.enums.CopyStatus;
import com.smartlibrary.model.enums.LoanStatus;
import com.smartlibrary.model.enums.PenaltyStatus;
import com.smartlibrary.model.enums.WaitlistStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class LoanService {

    private static final String ADMIN_MSG = "Bu işlem için yönetici yetkisi gereklidir.";

    private final BookCopyDao copyDao = new BookCopyDao();
    private final LoanDao loanDao = new LoanDao();
    private final WaitlistDao waitlistDao = new WaitlistDao();
    private final PenaltyDao penaltyDao = new PenaltyDao();

    public Loan borrowBook(long userId, long bookId) {
        return ServiceSupport.inTransaction(conn -> {
            processExpiredReservationsInTx(conn);

            if (loanDao.hasActiveLoanForBook(conn, userId, bookId)) {
                throw new LibraryException("Bu kitaba ait aktif bir ödünç kaydınız zaten bulunmaktadır.");
            }
            if (loanDao.hasOverdueLoans(conn, userId)) {
                throw new LibraryException("Gecikmiş ödünç kitabınız bulunduğu için yeni kitap ödünç alamazsınız. Lütfen önce gecikmiş kitapları iade edin.");
            }
            if (penaltyDao.hasUnpaidPenalties(conn, userId)) {
                throw new LibraryException("Ödenmemiş gecikme cezanız bulunduğu için yeni kitap ödünç alamazsınız.");
            }

            int maxLoans = AppConfig.getMaxActiveLoans();
            if (loanDao.countActiveLoans(conn, userId) >= maxLoans) {
                throw new LibraryException("Aynı anda en fazla " + maxLoans + " adet kitap ödünç alabilirsiniz.");
            }

            Optional<BookCopy> reservedCopy = copyDao.findReservedCopyForUserForUpdate(conn, bookId, userId);
            BookCopy targetCopy;
            boolean wasReserved = false;

            if (reservedCopy.isPresent()) {
                targetCopy = reservedCopy.get();
                wasReserved = true;
            } else {
                targetCopy = copyDao.findFirstAvailableCopyForUpdate(conn, bookId)
                        .orElseThrow(() -> new NoAvailableCopyException(
                                "Bu kitabın şu anda müsait kopyası bulunmamaktadır. İsterseniz bekleme listesine katılabilirsiniz."));
            }

            copyDao.updateStatus(conn, targetCopy.getId(), CopyStatus.LOANED, null, null);

            Loan loan = loanDao.insert(conn, targetCopy.getId(), userId, AppConfig.getLoanDays(),
                    wasReserved ? "Bekleme listesi rezervasyonundan teslim alındı" : "Standart ödünç alma");
            loan.setBarcode(targetCopy.getBarcode());
            loan.setBookTitle(targetCopy.getBookTitle());

            if (wasReserved) {
                waitlistDao.markFulfilledForUserAndBook(conn, userId, bookId);
            }
            return loan;
        }, "Ödünç alma işlemi sırasında veritabanı hatası");
    }

    public void joinWaitlist(long userId, long bookId) {
        ServiceSupport.inTransactionVoid(conn -> {
            processExpiredReservationsInTx(conn);

            if (loanDao.hasActiveLoanForBook(conn, userId, bookId)) {
                throw new LibraryException("Bu kitabı zaten ödünç almış durumdasınız.");
            }
            if (waitlistDao.existsActiveEntry(conn, bookId, userId)) {
                throw new LibraryException("Bu kitap için zaten aktif bir bekleme listesi kaydınız var.");
            }
            if (copyDao.findFirstAvailableCopyForUpdate(conn, bookId).isPresent()) {
                throw new LibraryException("Kitabın şu anda müsait kopyası bulunuyor, doğrudan ödünç alabilirsiniz.");
            }
            waitlistDao.insert(conn, bookId, userId);
        }, "Bekleme listesine eklenirken hata oluştu");
    }

    public void cancelWaitlist(long waitlistId, long userId) {
        ServiceSupport.inTransactionVoid(conn -> {
            WaitlistEntry entry = waitlistDao.findByIdForUpdate(conn, waitlistId)
                    .orElseThrow(() -> new LibraryException("Bekleme listesi kaydı bulunamadı."));

            if (entry.getUserId() != userId) {
                throw new UnauthorizedException("Yalnızca kendi bekleme listesi talebinizi iptal edebilirsiniz.");
            }
            if (entry.getStatus() != WaitlistStatus.WAITING && entry.getStatus() != WaitlistStatus.NOTIFIED) {
                throw new LibraryException("Yalnızca sırada veya kopyası ayrılmış talepler iptal edilebilir.");
            }

            boolean wasNotified = entry.getStatus() == WaitlistStatus.NOTIFIED;
            waitlistDao.updateStatus(conn, waitlistId, WaitlistStatus.CANCELLED);

            if (wasNotified && entry.getAssignedCopyId() != null) {
                Optional<BookCopy> copyOpt = copyDao.findByIdForUpdate(conn, entry.getAssignedCopyId());
                if (copyOpt.isPresent()) {
                    BookCopy copy = copyOpt.get();
                    if (copy.getStatus() == CopyStatus.RESERVED
                            && Long.valueOf(userId).equals(copy.getReservedForUserId())) {
                        ServiceSupport.assignCopyToNextWaitlistOrMakeAvailable(
                                conn, copyDao, waitlistDao, entry.getBookId(), copy.getId());
                    }
                }
            }
        }, "Bekleme listesi iptali başarısız");
    }

    public int processExpiredReservations() {
        return ServiceSupport.inTransaction(
                this::processExpiredReservationsInTx,
                "Süresi dolan rezervasyonlar güncellenirken hata oluştu");
    }

    private int processExpiredReservationsInTx(Connection conn) throws SQLException {
        List<BookCopy> expired = copyDao.findExpiredReservationsForUpdate(conn);
        for (BookCopy copy : expired) {
            waitlistDao.markExpiredForCopy(conn, copy.getId());
            ServiceSupport.assignCopyToNextWaitlistOrMakeAvailable(
                    conn, copyDao, waitlistDao, copy.getBookId(), copy.getId());
        }
        return expired.size();
    }

    public ReturnResult returnLoan(long loanId, long adminUserId) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        return ServiceSupport.inTransaction(conn -> {
            LoanDao.LoanRecord rec = loanDao.findByIdForUpdate(conn, loanId)
                    .orElseThrow(() -> new LibraryException("Ödünç kaydı bulunamadı."));

            if (rec.status == LoanStatus.RETURNED) {
                throw new LibraryException("Bu ödünç kaydı zaten iade edilmiş.");
            }

            loanDao.markReturned(conn, loanId, adminUserId);

            ReturnResult result = new ReturnResult();
            result.setLoanId(loanId);
            result.setCopyBarcode(rec.barcode);
            result.setBookTitle(rec.bookTitle);

            if (rec.currentOverdueDays > 0) {
                BigDecimal dailyRate = AppConfig.getDailyPenaltyRate();
                BigDecimal amount = dailyRate.multiply(BigDecimal.valueOf(rec.currentOverdueDays));
                penaltyDao.upsertPenaltyForLoan(conn, loanId, rec.userId, rec.currentOverdueDays, dailyRate, amount);
                Optional<PenaltyStatus> penaltyStatus = penaltyDao.findPenaltyStatusForLoan(conn, loanId);
                if (penaltyStatus.isEmpty() || penaltyStatus.get() == PenaltyStatus.UNPAID) {
                    result.setOverdueDays(rec.currentOverdueDays);
                    result.setPenaltyAmount(amount);
                }
            }

            Optional<WaitlistEntry> nextWaiting = ServiceSupport.assignCopyToNextWaitlistOrMakeAvailable(
                    conn, copyDao, waitlistDao, rec.bookId, rec.copyId);
            if (nextWaiting.isPresent()) {
                result.setReservedForWaitlist(true);
                result.setReservedUserName(nextWaiting.get().getUserName());
            } else {
                result.setReservedForWaitlist(false);
            }
            return result;
        }, "İade işlemi sırasında veritabanı hatası");
    }

    public List<Loan> getUserLoans(long userId) {
        try {
            return loanDao.findByUserId(userId);
        } catch (SQLException e) {
            throw new LibraryException("Ödünç geçmişi yüklenemedi: " + e.getMessage(), e);
        }
    }

    public List<WaitlistEntry> getUserWaitlist(long userId) {
        processExpiredReservations();
        try {
            return waitlistDao.findByUserId(userId);
        } catch (SQLException e) {
            throw new LibraryException("Bekleme listesi yüklenemedi: " + e.getMessage(), e);
        }
    }

    public List<Loan> getAllLoans(LoanStatus statusFilter, String search) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        try {
            return loanDao.findAll(statusFilter, search);
        } catch (SQLException e) {
            throw new LibraryException("Tüm ödünç kayıtları yüklenemedi: " + e.getMessage(), e);
        }
    }
}
