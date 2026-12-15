package com.smartlibrary.dao;

import com.smartlibrary.config.DatabaseManager;
import com.smartlibrary.model.WaitlistEntry;
import com.smartlibrary.model.enums.WaitlistStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WaitlistDao {

    public boolean existsActiveEntry(Connection conn, long bookId, long userId) throws SQLException {
        String sql = "SELECT 1 FROM waitlist WHERE book_id = ? AND user_id = ? AND status IN ('WAITING', 'NOTIFIED') LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public long insert(Connection conn, long bookId, long userId) throws SQLException {
        String sql = "INSERT INTO waitlist (book_id, user_id, requested_at, status) VALUES (?, ?, NOW(), 'WAITING')";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, bookId);
            ps.setLong(2, userId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("Bekleme listesi kaydı oluşturulamadı.");
    }

    public Optional<WaitlistEntry> findByIdForUpdate(Connection conn, long waitlistId) throws SQLException {
        String sql = "SELECT w.id, w.book_id, w.user_id, w.requested_at, w.status, w.assigned_copy_id, w.notified_at, "
                + "b.title AS book_title, b.author AS book_author, u.full_name AS user_name, "
                + "bc.barcode AS assigned_barcode, bc.reserved_until AS reserved_until, 0 AS queue_pos "
                + "FROM waitlist w "
                + "JOIN books b ON b.id = w.book_id "
                + "JOIN users u ON u.id = w.user_id "
                + "LEFT JOIN book_copies bc ON bc.id = w.assigned_copy_id "
                + "WHERE w.id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, waitlistId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Optional<WaitlistEntry> findFirstWaitingForBookForUpdate(Connection conn, long bookId) throws SQLException {
        String sql = "SELECT w.id, w.book_id, w.user_id, w.requested_at, w.status, w.assigned_copy_id, w.notified_at, "
                + "b.title AS book_title, b.author AS book_author, u.full_name AS user_name, "
                + "NULL AS assigned_barcode, NULL AS reserved_until, 1 AS queue_pos "
                + "FROM waitlist w "
                + "JOIN books b ON b.id = w.book_id "
                + "JOIN users u ON u.id = w.user_id "
                + "WHERE w.book_id = ? AND w.status = 'WAITING' "
                + "ORDER BY w.requested_at ASC, w.id ASC LIMIT 1 FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public void markNotified(Connection conn, long waitlistId, long copyId) throws SQLException {
        String sql = "UPDATE waitlist SET status = 'NOTIFIED', assigned_copy_id = ?, notified_at = NOW() WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, copyId);
            ps.setLong(2, waitlistId);
            ps.executeUpdate();
        }
    }

    public void markFulfilledForUserAndBook(Connection conn, long userId, long bookId) throws SQLException {
        String sql = "UPDATE waitlist SET status = 'FULFILLED' WHERE user_id = ? AND book_id = ? AND status IN ('WAITING', 'NOTIFIED')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, bookId);
            ps.executeUpdate();
        }
    }

    public void updateStatus(Connection conn, long waitlistId, WaitlistStatus status) throws SQLException {
        String sql = "UPDATE waitlist SET status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, waitlistId);
            ps.executeUpdate();
        }
    }

    public void markExpiredForCopy(Connection conn, long copyId) throws SQLException {
        String sql = "UPDATE waitlist SET status = 'EXPIRED' WHERE assigned_copy_id = ? AND status = 'NOTIFIED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, copyId);
            ps.executeUpdate();
        }
    }

    public void revertNotifiedToWaitingForCopy(Connection conn, long copyId) throws SQLException {
        String sql = "UPDATE waitlist SET status = 'WAITING', assigned_copy_id = NULL, notified_at = NULL "
                + "WHERE assigned_copy_id = ? AND status = 'NOTIFIED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, copyId);
            ps.executeUpdate();
        }
    }

    public void markCancelledForCopy(Connection conn, long copyId) throws SQLException {
        String sql = "UPDATE waitlist SET status = 'CANCELLED' WHERE assigned_copy_id = ? AND status = 'NOTIFIED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, copyId);
            ps.executeUpdate();
        }
    }

    public List<WaitlistEntry> findByUserId(long userId) throws SQLException {
        String sql = "SELECT w.id, w.book_id, w.user_id, w.requested_at, w.status, w.assigned_copy_id, w.notified_at, "
                + "b.title AS book_title, b.author AS book_author, u.full_name AS user_name, "
                + "bc.barcode AS assigned_barcode, bc.reserved_until AS reserved_until, "
                + "(SELECT COUNT(*) FROM waitlist w2 "
                + " WHERE w2.book_id = w.book_id AND w2.status = 'WAITING' "
                + " AND (w2.requested_at < w.requested_at OR (w2.requested_at = w.requested_at AND w2.id <= w.id))) AS queue_pos "
                + "FROM waitlist w "
                + "JOIN books b ON b.id = w.book_id "
                + "JOIN users u ON u.id = w.user_id "
                + "LEFT JOIN book_copies bc ON bc.id = w.assigned_copy_id "
                + "WHERE w.user_id = ? "
                + "ORDER BY w.requested_at DESC";
        List<WaitlistEntry> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private WaitlistEntry mapRow(ResultSet rs) throws SQLException {
        WaitlistEntry w = new WaitlistEntry();
        w.setId(rs.getLong("id"));
        w.setBookId(rs.getLong("book_id"));
        w.setUserId(rs.getLong("user_id"));
        Timestamp reqAt = rs.getTimestamp("requested_at");
        w.setRequestedAt(reqAt != null ? reqAt.toLocalDateTime() : null);
        w.setStatus(WaitlistStatus.valueOf(rs.getString("status")));
        w.setAssignedCopyId(DatabaseManager.getNullableLong(rs, "assigned_copy_id"));
        Timestamp notAt = rs.getTimestamp("notified_at");
        w.setNotifiedAt(notAt != null ? notAt.toLocalDateTime() : null);
        w.setBookTitle(rs.getString("book_title"));
        w.setBookAuthor(rs.getString("book_author"));
        w.setUserName(rs.getString("user_name"));
        w.setAssignedBarcode(rs.getString("assigned_barcode"));
        Timestamp reservedUntil = rs.getTimestamp("reserved_until");
        w.setReservedUntil(reservedUntil != null ? reservedUntil.toLocalDateTime() : null);
        w.setQueuePosition(rs.getInt("queue_pos"));
        return w;
    }
}
