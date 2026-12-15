package com.smartlibrary.dao;

import com.smartlibrary.config.DatabaseManager;
import com.smartlibrary.model.BookCopy;
import com.smartlibrary.model.enums.CopyStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BookCopyDao {

    private static final String BASE_SELECT = "SELECT bc.id, bc.book_id, bc.barcode, bc.status, bc.reserved_for_user_id, "
            + "bc.reserved_until, bc.condition_note, bc.created_at, "
            + "b.title AS book_title, u.full_name AS reserved_user_name "
            + "FROM book_copies bc "
            + "JOIN books b ON b.id = bc.book_id "
            + "LEFT JOIN users u ON u.id = bc.reserved_for_user_id ";

    public List<BookCopy> findByBookId(long bookId) throws SQLException {
        String sql = BASE_SELECT + "WHERE bc.book_id = ? ORDER BY bc.barcode ASC";
        List<BookCopy> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Optional<BookCopy> findByIdForUpdate(Connection conn, long copyId) throws SQLException {
        String sql = BASE_SELECT + "WHERE bc.id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, copyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Optional<BookCopy> findReservedCopyForUserForUpdate(Connection conn, long bookId, long userId) throws SQLException {
        String sql = BASE_SELECT
                + "WHERE bc.book_id = ? AND bc.status = 'RESERVED' AND bc.reserved_for_user_id = ? "
                + "AND (bc.reserved_until IS NULL OR bc.reserved_until >= NOW()) "
                + "LIMIT 1 FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Optional<BookCopy> findFirstAvailableCopyForUpdate(Connection conn, long bookId) throws SQLException {
        String sql = BASE_SELECT
                + "WHERE bc.book_id = ? AND bc.status = 'AVAILABLE' "
                + "ORDER BY bc.id ASC LIMIT 1 FOR UPDATE";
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

    public List<BookCopy> findExpiredReservationsForUpdate(Connection conn) throws SQLException {
        String sql = BASE_SELECT
                + "WHERE bc.status = 'RESERVED' AND bc.reserved_until IS NOT NULL AND bc.reserved_until < NOW() "
                + "ORDER BY bc.reserved_until ASC FOR UPDATE";
        List<BookCopy> expired = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                expired.add(mapRow(rs));
            }
        }
        return expired;
    }

    public void updateStatus(Connection conn, long copyId, CopyStatus status, Long reservedForUserId, LocalDateTime reservedUntil) throws SQLException {
        String sql = "UPDATE book_copies SET status = ?, reserved_for_user_id = ?, reserved_until = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            if (reservedForUserId != null) {
                ps.setLong(2, reservedForUserId);
            } else {
                ps.setNull(2, Types.BIGINT);
            }
            if (reservedUntil != null) {
                ps.setTimestamp(3, Timestamp.valueOf(reservedUntil));
            } else {
                ps.setNull(3, Types.TIMESTAMP);
            }
            ps.setLong(4, copyId);
            ps.executeUpdate();
        }
    }

    public void reserveCopy(Connection conn, long copyId, long userId, int holdHours) throws SQLException {
        String sql = "UPDATE book_copies SET status = 'RESERVED', reserved_for_user_id = ?, "
                + "reserved_until = DATE_ADD(NOW(), INTERVAL ? HOUR) WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setInt(2, holdHours);
            ps.setLong(3, copyId);
            ps.executeUpdate();
        }
    }

    public void updateStatusAndNote(Connection conn, long copyId, CopyStatus status, Long reservedForUserId,
                                    LocalDateTime reservedUntil, String conditionNote) throws SQLException {
        String sql = "UPDATE book_copies SET status = ?, reserved_for_user_id = ?, reserved_until = ?, condition_note = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            if (reservedForUserId != null) {
                ps.setLong(2, reservedForUserId);
            } else {
                ps.setNull(2, Types.BIGINT);
            }
            if (reservedUntil != null) {
                ps.setTimestamp(3, Timestamp.valueOf(reservedUntil));
            } else {
                ps.setNull(3, Types.TIMESTAMP);
            }
            ps.setString(4, conditionNote);
            ps.setLong(5, copyId);
            ps.executeUpdate();
        }
    }

    public boolean existsByBarcode(Connection conn, String barcode) throws SQLException {
        String sql = "SELECT 1 FROM book_copies WHERE barcode = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, barcode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public long insert(Connection conn, BookCopy copy) throws SQLException {
        String sql = "INSERT INTO book_copies (book_id, barcode, status, condition_note) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, copy.getBookId());
            ps.setString(2, copy.getBarcode());
            ps.setString(3, copy.getStatus().name());
            ps.setString(4, copy.getConditionNote());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    copy.setId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Kopya kaydı oluşturulamadı.");
    }

    public void delete(Connection conn, long copyId) throws SQLException {
        String sql = "DELETE FROM book_copies WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, copyId);
            ps.executeUpdate();
        }
    }

    private BookCopy mapRow(ResultSet rs) throws SQLException {
        BookCopy c = new BookCopy();
        c.setId(rs.getLong("id"));
        c.setBookId(rs.getLong("book_id"));
        c.setBarcode(rs.getString("barcode"));
        c.setStatus(CopyStatus.valueOf(rs.getString("status")));
        c.setReservedForUserId(DatabaseManager.getNullableLong(rs, "reserved_for_user_id"));
        Timestamp reservedUntil = rs.getTimestamp("reserved_until");
        c.setReservedUntil(reservedUntil != null ? reservedUntil.toLocalDateTime() : null);
        c.setConditionNote(rs.getString("condition_note"));
        Timestamp created = rs.getTimestamp("created_at");
        c.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        c.setBookTitle(rs.getString("book_title"));
        c.setReservedForUserName(rs.getString("reserved_user_name"));
        return c;
    }
}
