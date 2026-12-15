package com.smartlibrary.service;

import com.smartlibrary.config.AppConfig;
import com.smartlibrary.config.DatabaseManager;
import com.smartlibrary.dao.BookCopyDao;
import com.smartlibrary.dao.WaitlistDao;
import com.smartlibrary.exception.LibraryException;
import com.smartlibrary.exception.UnauthorizedException;
import com.smartlibrary.model.User;
import com.smartlibrary.model.WaitlistEntry;
import com.smartlibrary.model.enums.CopyStatus;
import com.smartlibrary.util.SessionManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Servis katmanı için ortak yetkilendirme, transaction yönetimi ve bekleme listesi devir yardımcıları.
 */
public final class ServiceSupport {

    @FunctionalInterface
    public interface SqlFunction<T, R> {
        R apply(T t) throws SQLException;
    }

    @FunctionalInterface
    public interface SqlConsumer<T> {
        void accept(T t) throws SQLException;
    }

    private ServiceSupport() {
    }

    public static User requireLoggedIn() {
        SessionManager session = SessionManager.getInstance();
        if (!session.isLoggedIn()) {
            throw new UnauthorizedException("Bu işlem için giriş yapmanız gereklidir.");
        }
        return session.getCurrentUser();
    }

    public static User requireAdmin(String message) {
        SessionManager session = SessionManager.getInstance();
        if (!session.isAdmin()) {
            throw new UnauthorizedException(message);
        }
        return session.getCurrentUser();
    }

    public static <T> T inTransaction(SqlFunction<Connection, T> action, String errorMessagePrefix) {
        Connection conn = null;
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);
            T result = action.apply(conn);
            conn.commit();
            return result;
        } catch (LibraryException e) {
            DatabaseManager.rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            DatabaseManager.rollbackQuietly(conn);
            throw new LibraryException(errorMessagePrefix + ": " + e.getMessage(), e);
        } finally {
            DatabaseManager.restoreAutoCommitQuietly(conn);
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    public static void inTransactionVoid(SqlConsumer<Connection> action, String errorMessagePrefix) {
        inTransaction(conn -> {
            action.accept(conn);
            return null;
        }, errorMessagePrefix);
    }

    public static Optional<WaitlistEntry> assignCopyToNextWaitlistOrMakeAvailable(
            Connection conn, BookCopyDao copyDao, WaitlistDao waitlistDao, long bookId, long copyId) throws SQLException {
        Optional<WaitlistEntry> nextWaiting = waitlistDao.findFirstWaitingForBookForUpdate(conn, bookId);
        if (nextWaiting.isPresent()) {
            WaitlistEntry entry = nextWaiting.get();
            copyDao.reserveCopy(conn, copyId, entry.getUserId(), AppConfig.getReservationHoldHours());
            waitlistDao.markNotified(conn, entry.getId(), copyId);
            return Optional.of(entry);
        }
        copyDao.updateStatus(conn, copyId, CopyStatus.AVAILABLE, null, null);
        return Optional.empty();
    }
}
