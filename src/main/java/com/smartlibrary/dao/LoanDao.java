package com.smartlibrary.dao;

import com.smartlibrary.config.DatabaseManager;
import com.smartlibrary.model.Loan;
import com.smartlibrary.model.enums.LoanStatus;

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

public class LoanDao {

    public Loan insert(Connection conn, long copyId, long userId, int loanDays, String notes) throws SQLException {
        String sql = "INSERT INTO loans (copy_id, user_id, loan_date, due_date, status, notes) "
                + "VALUES (?, ?, NOW(), DATE_ADD(NOW(), INTERVAL ? DAY), 'ACTIVE', ?)";
        long loanId;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, copyId);
            ps.setLong(2, userId);
            ps.setInt(3, loanDays);
            ps.setString(4, notes);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    loanId = keys.getLong(1);
                } else {
                    throw new SQLException("Ödünç kaydı oluşturulamadı.");
                }
            }
        }

        Loan loan = new Loan();
        loan.setId(loanId);
        loan.setCopyId(copyId);
        loan.setUserId(userId);
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setNotes(notes);

        String fetchSql = "SELECT loan_date, due_date FROM loans WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(fetchSql)) {
            ps.setLong(1, loanId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Timestamp loanTs = rs.getTimestamp("loan_date");
                    Timestamp dueTs = rs.getTimestamp("due_date");
                    loan.setLoanDate(loanTs != null ? loanTs.toLocalDateTime() : null);
                    loan.setDueDate(dueTs != null ? dueTs.toLocalDateTime() : null);
                }
            }
        }
        return loan;
    }

    public boolean hasActiveLoanForBook(Connection conn, long userId, long bookId) throws SQLException {
        String sql = "SELECT 1 FROM loans l "
                + "JOIN book_copies bc ON bc.id = l.copy_id "
                + "WHERE l.user_id = ? AND bc.book_id = ? AND l.status IN ('ACTIVE', 'OVERDUE') LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int countActiveLoans(Connection conn, long userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM loans WHERE user_id = ? AND status IN ('ACTIVE', 'OVERDUE')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public boolean hasOverdueLoans(Connection conn, long userId) throws SQLException {
        String sql = "SELECT 1 FROM loans WHERE user_id = ? "
                + "AND (status = 'OVERDUE' OR (status = 'ACTIVE' AND due_date < NOW())) LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Optional<LoanRecord> findByIdForUpdate(Connection conn, long loanId) throws SQLException {
        String sql = "SELECT l.id, l.copy_id, l.user_id, l.loan_date, l.due_date, l.return_date, l.status, "
                + "bc.book_id, bc.barcode, b.title AS book_title, "
                + "CASE WHEN l.due_date < NOW() THEN GREATEST(1, TIMESTAMPDIFF(DAY, l.due_date, NOW())) ELSE 0 END AS current_overdue_days "
                + "FROM loans l "
                + "JOIN book_copies bc ON bc.id = l.copy_id "
                + "JOIN books b ON b.id = bc.book_id "
                + "WHERE l.id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, loanId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    LoanRecord rec = new LoanRecord();
                    rec.id = rs.getLong("id");
                    rec.copyId = rs.getLong("copy_id");
                    rec.userId = rs.getLong("user_id");
                    rec.bookId = rs.getLong("book_id");
                    rec.barcode = rs.getString("barcode");
                    rec.bookTitle = rs.getString("book_title");
                    rec.dueDate = rs.getTimestamp("due_date").toLocalDateTime();
                    rec.status = LoanStatus.valueOf(rs.getString("status"));
                    rec.currentOverdueDays = rs.getInt("current_overdue_days");
                    return Optional.of(rec);
                }
            }
        }
        return Optional.empty();
    }

    public void markReturned(Connection conn, long loanId, Long approvedBy) throws SQLException {
        String sql = "UPDATE loans SET status = 'RETURNED', return_date = NOW(), approved_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (approvedBy != null) {
                ps.setLong(1, approvedBy);
            } else {
                ps.setNull(1, Types.BIGINT);
            }
            ps.setLong(2, loanId);
            ps.executeUpdate();
        }
    }

    public List<Loan> findByUserId(long userId) throws SQLException {
        String sql = baseSelectSql() + "WHERE l.user_id = ? ORDER BY l.loan_date DESC";
        List<Loan> list = new ArrayList<>();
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

    public List<Loan> findAll(LoanStatus statusFilter, String search) throws SQLException {
        StringBuilder sql = new StringBuilder(baseSelectSql()).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (statusFilter != null) {
            sql.append("AND l.status = ? ");
            params.add(statusFilter.name());
        }
        if (search != null && !search.isBlank()) {
            String like = "%" + search.trim().toLowerCase() + "%";
            sql.append("AND (LOWER(b.title) LIKE ? OR LOWER(u.full_name) LIKE ? OR LOWER(bc.barcode) LIKE ?) ");
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append("ORDER BY FIELD(l.status, 'OVERDUE', 'ACTIVE', 'RETURNED'), l.due_date ASC");

        List<Loan> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private String baseSelectSql() {
        return "SELECT l.id, l.copy_id, l.user_id, l.loan_date, l.due_date, l.return_date, l.status, "
                + "l.approved_by, l.notes, b.title AS book_title, b.author AS book_author, "
                + "bc.barcode, u.full_name AS user_name, u.email AS user_email, "
                + "COALESCE(p.overdue_days, CASE WHEN l.due_date < COALESCE(l.return_date, NOW()) "
                + "THEN GREATEST(1, TIMESTAMPDIFF(DAY, l.due_date, COALESCE(l.return_date, NOW()))) ELSE 0 END) AS overdue_days, "
                + "COALESCE(p.amount, 0) AS penalty_amount "
                + "FROM loans l "
                + "JOIN book_copies bc ON bc.id = l.copy_id "
                + "JOIN books b ON b.id = bc.book_id "
                + "JOIN users u ON u.id = l.user_id "
                + "LEFT JOIN penalties p ON p.loan_id = l.id ";
    }

    private Loan mapRow(ResultSet rs) throws SQLException {
        Loan l = new Loan();
        l.setId(rs.getLong("id"));
        l.setCopyId(rs.getLong("copy_id"));
        l.setUserId(rs.getLong("user_id"));
        Timestamp loanDate = rs.getTimestamp("loan_date");
        l.setLoanDate(loanDate != null ? loanDate.toLocalDateTime() : null);
        Timestamp dueDate = rs.getTimestamp("due_date");
        l.setDueDate(dueDate != null ? dueDate.toLocalDateTime() : null);
        Timestamp returnDate = rs.getTimestamp("return_date");
        l.setReturnDate(returnDate != null ? returnDate.toLocalDateTime() : null);
        l.setStatus(LoanStatus.valueOf(rs.getString("status")));
        l.setApprovedBy(DatabaseManager.getNullableLong(rs, "approved_by"));
        l.setNotes(rs.getString("notes"));
        l.setBookTitle(rs.getString("book_title"));
        l.setBookAuthor(rs.getString("book_author"));
        l.setBarcode(rs.getString("barcode"));
        l.setUserName(rs.getString("user_name"));
        l.setUserEmail(rs.getString("user_email"));
        l.setOverdueDays(rs.getInt("overdue_days"));
        l.setPenaltyAmount(rs.getBigDecimal("penalty_amount"));
        return l;
    }

    public static class LoanRecord {
        public long id;
        public long copyId;
        public long userId;
        public long bookId;
        public String barcode;
        public String bookTitle;
        public LocalDateTime dueDate;
        public LoanStatus status;
        public int currentOverdueDays;
    }
}
