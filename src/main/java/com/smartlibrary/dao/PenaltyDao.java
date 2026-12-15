package com.smartlibrary.dao;

import com.smartlibrary.config.DatabaseManager;
import com.smartlibrary.model.Penalty;
import com.smartlibrary.model.enums.LoanStatus;
import com.smartlibrary.model.enums.PenaltyStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PenaltyDao {

    public void syncOverdueLoansAndPenalties(Connection conn, BigDecimal dailyRate) throws SQLException {
        String markOverdueSql = "UPDATE loans SET status = 'OVERDUE' WHERE status = 'ACTIVE' AND due_date < NOW()";
        try (PreparedStatement ps = conn.prepareStatement(markOverdueSql)) {
            ps.executeUpdate();
        }

        String upsertSql = "INSERT INTO penalties (loan_id, user_id, overdue_days, daily_rate, amount, status, calculated_at) "
                + "SELECT src.loan_id, src.user_id, src.overdue_days, src.daily_rate, src.amount, 'UNPAID', NOW() "
                + "FROM ("
                + "  SELECT l.id AS loan_id, l.user_id AS user_id, "
                + "         GREATEST(1, TIMESTAMPDIFF(DAY, l.due_date, NOW())) AS overdue_days, "
                + "         ? AS daily_rate, "
                + "         GREATEST(1, TIMESTAMPDIFF(DAY, l.due_date, NOW())) * ? AS amount "
                + "  FROM loans l "
                + "  WHERE l.status = 'OVERDUE' AND l.due_date < NOW()"
                + ") AS src "
                + "ON DUPLICATE KEY UPDATE "
                + "overdue_days = IF(penalties.status = 'UNPAID', src.overdue_days, penalties.overdue_days), "
                + "daily_rate = IF(penalties.status = 'UNPAID', src.daily_rate, penalties.daily_rate), "
                + "amount = IF(penalties.status = 'UNPAID', src.amount, penalties.amount), "
                + "calculated_at = IF(penalties.status = 'UNPAID', NOW(), penalties.calculated_at)";
        try (PreparedStatement ps = conn.prepareStatement(upsertSql)) {
            ps.setBigDecimal(1, dailyRate);
            ps.setBigDecimal(2, dailyRate);
            ps.executeUpdate();
        }
    }

    public void upsertPenaltyForLoan(Connection conn, long loanId, long userId, int overdueDays,
                                     BigDecimal dailyRate, BigDecimal amount) throws SQLException {
        String sql = "INSERT INTO penalties (loan_id, user_id, overdue_days, daily_rate, amount, status, calculated_at) "
                + "VALUES (?, ?, ?, ?, ?, 'UNPAID', NOW()) AS src "
                + "ON DUPLICATE KEY UPDATE "
                + "overdue_days = IF(penalties.status = 'UNPAID', src.overdue_days, penalties.overdue_days), "
                + "daily_rate = IF(penalties.status = 'UNPAID', src.daily_rate, penalties.daily_rate), "
                + "amount = IF(penalties.status = 'UNPAID', src.amount, penalties.amount), "
                + "calculated_at = IF(penalties.status = 'UNPAID', NOW(), penalties.calculated_at)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, loanId);
            ps.setLong(2, userId);
            ps.setInt(3, overdueDays);
            ps.setBigDecimal(4, dailyRate);
            ps.setBigDecimal(5, amount);
            ps.executeUpdate();
        }
    }

    public boolean hasUnpaidPenalties(Connection conn, long userId) throws SQLException {
        String sql = "SELECT 1 FROM penalties WHERE user_id = ? AND status = 'UNPAID' LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Optional<PenaltyStatus> findPenaltyStatusForLoan(Connection conn, long loanId) throws SQLException {
        String sql = "SELECT status FROM penalties WHERE loan_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, loanId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(PenaltyStatus.valueOf(rs.getString("status")));
                }
            }
        }
        return Optional.empty();
    }

    public Optional<PenaltyLoanInfo> findPenaltyInfoForUpdate(Connection conn, long penaltyId) throws SQLException {
        String sql = "SELECT p.status AS penalty_status, l.status AS loan_status "
                + "FROM penalties p "
                + "JOIN loans l ON l.id = p.loan_id "
                + "WHERE p.id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, penaltyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    PenaltyLoanInfo info = new PenaltyLoanInfo();
                    info.penaltyStatus = PenaltyStatus.valueOf(rs.getString("penalty_status"));
                    info.loanStatus = LoanStatus.valueOf(rs.getString("loan_status"));
                    return Optional.of(info);
                }
            }
        }
        return Optional.empty();
    }

    public int markAsPaid(Connection conn, long penaltyId, long collectedBy) throws SQLException {
        return updateSettlementStatus(conn, penaltyId, PenaltyStatus.PAID, collectedBy);
    }

    public int markAsWaived(Connection conn, long penaltyId, long adminId) throws SQLException {
        return updateSettlementStatus(conn, penaltyId, PenaltyStatus.WAIVED, adminId);
    }

    private int updateSettlementStatus(Connection conn, long penaltyId, PenaltyStatus status, long adminId) throws SQLException {
        String sql = "UPDATE penalties SET status = ?, paid_at = NOW(), collected_by = ? "
                + "WHERE id = ? AND status = 'UNPAID'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, adminId);
            ps.setLong(3, penaltyId);
            return ps.executeUpdate();
        }
    }

    public List<Penalty> findByUserId(long userId) throws SQLException {
        String sql = baseSelectSql() + "WHERE p.user_id = ? ORDER BY FIELD(p.status, 'UNPAID', 'PAID', 'WAIVED'), p.calculated_at DESC";
        List<Penalty> list = new ArrayList<>();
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

    public List<Penalty> findAll(PenaltyStatus statusFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(baseSelectSql()).append("WHERE 1=1 ");
        if (statusFilter != null) {
            sql.append("AND p.status = ? ");
        }
        sql.append("ORDER BY FIELD(p.status, 'UNPAID', 'PAID', 'WAIVED'), p.calculated_at DESC");

        List<Penalty> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (statusFilter != null) {
                ps.setString(1, statusFilter.name());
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
        return "SELECT p.id, p.loan_id, p.user_id, p.overdue_days, p.daily_rate, p.amount, p.status, "
                + "p.calculated_at, p.paid_at, p.collected_by, "
                + "u.full_name AS user_name, u.email AS user_email, "
                + "b.title AS book_title, bc.barcode, l.due_date "
                + "FROM penalties p "
                + "JOIN users u ON u.id = p.user_id "
                + "JOIN loans l ON l.id = p.loan_id "
                + "JOIN book_copies bc ON bc.id = l.copy_id "
                + "JOIN books b ON b.id = bc.book_id ";
    }

    private Penalty mapRow(ResultSet rs) throws SQLException {
        Penalty p = new Penalty();
        p.setId(rs.getLong("id"));
        p.setLoanId(rs.getLong("loan_id"));
        p.setUserId(rs.getLong("user_id"));
        p.setOverdueDays(rs.getInt("overdue_days"));
        p.setDailyRate(rs.getBigDecimal("daily_rate"));
        p.setAmount(rs.getBigDecimal("amount"));
        p.setStatus(PenaltyStatus.valueOf(rs.getString("status")));
        Timestamp calc = rs.getTimestamp("calculated_at");
        p.setCalculatedAt(calc != null ? calc.toLocalDateTime() : null);
        Timestamp paid = rs.getTimestamp("paid_at");
        p.setPaidAt(paid != null ? paid.toLocalDateTime() : null);
        p.setCollectedBy(DatabaseManager.getNullableLong(rs, "collected_by"));
        p.setUserName(rs.getString("user_name"));
        p.setUserEmail(rs.getString("user_email"));
        p.setBookTitle(rs.getString("book_title"));
        p.setBarcode(rs.getString("barcode"));
        Timestamp due = rs.getTimestamp("due_date");
        p.setDueDate(due != null ? due.toLocalDateTime() : null);
        return p;
    }

    public static class PenaltyLoanInfo {
        public PenaltyStatus penaltyStatus;
        public LoanStatus loanStatus;
    }
}
