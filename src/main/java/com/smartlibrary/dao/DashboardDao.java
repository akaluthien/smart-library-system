package com.smartlibrary.dao;

import com.smartlibrary.config.DatabaseManager;
import com.smartlibrary.model.DashboardStats;
import com.smartlibrary.model.PopularBookStat;
import com.smartlibrary.model.enums.LoanStatus;
import com.smartlibrary.model.enums.WorkspaceType;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class DashboardDao {

    private final LoanDao loanDao = new LoanDao();

    public DashboardStats loadDashboardStats() throws SQLException {
        DashboardStats stats = new DashboardStats();

        try (Connection conn = DatabaseManager.getConnection()) {

            int activeWs = querySingleInt(conn, "SELECT COUNT(*) FROM workspaces WHERE status = 'ACTIVE'");
            int occupiedWs = querySingleInt(conn,
                    "SELECT COUNT(DISTINCT wb.workspace_id) "
                            + "FROM workspace_bookings wb "
                            + "JOIN workspaces w ON w.id = wb.workspace_id "
                            + "WHERE w.status = 'ACTIVE' "
                            + "AND wb.booking_date = CURDATE() "
                            + "AND wb.status IN ('CHECKED_IN', 'BOOKED') "
                            + "AND CURTIME() >= wb.start_time AND CURTIME() < wb.end_time");
            stats.setActiveWorkspaces(activeWs);
            stats.setOccupiedWorkspaces(occupiedWs);
            stats.setOccupancyRate(activeWs > 0 ? (occupiedWs * 100.0) / activeWs : 0.0);

            stats.setActiveLoansCount(querySingleInt(conn,
                    "SELECT COUNT(*) FROM loans WHERE status IN ('ACTIVE', 'OVERDUE')"));
            stats.setOverdueLoansCount(querySingleInt(conn,
                    "SELECT COUNT(*) FROM loans WHERE status = 'OVERDUE'"));

            stats.setTotalBooksCount(querySingleInt(conn, "SELECT COUNT(*) FROM books"));
            stats.setTotalCopiesCount(querySingleInt(conn, "SELECT COUNT(*) FROM book_copies"));
            stats.setAvailableCopiesCount(querySingleInt(conn,
                    "SELECT COUNT(*) FROM book_copies WHERE status = 'AVAILABLE'"));

            String penaltySql = "SELECT COUNT(*), COALESCE(SUM(amount), 0) FROM penalties WHERE status = 'UNPAID'";
            try (PreparedStatement ps = conn.prepareStatement(penaltySql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.setUnpaidPenaltyCount(rs.getInt(1));
                    BigDecimal sum = rs.getBigDecimal(2);
                    stats.setUnpaidPenaltyTotal(sum != null ? sum : BigDecimal.ZERO);
                }
            }

            stats.setActiveWaitlistCount(querySingleInt(conn,
                    "SELECT COUNT(*) FROM waitlist WHERE status IN ('WAITING', 'NOTIFIED')"));

            List<PopularBookStat> topBooks = new ArrayList<>();
            String topSql = "SELECT b.title, b.author, COUNT(l.id) AS loan_count "
                    + "FROM books b "
                    + "JOIN book_copies bc ON bc.book_id = b.id "
                    + "JOIN loans l ON l.copy_id = bc.id "
                    + "GROUP BY b.id, b.title, b.author "
                    + "ORDER BY loan_count DESC, b.title ASC LIMIT 7";
            try (PreparedStatement ps = conn.prepareStatement(topSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    topBooks.add(new PopularBookStat(
                            rs.getString("title"),
                            rs.getString("author"),
                            rs.getInt("loan_count")
                    ));
                }
            }
            stats.setTopBooks(topBooks);

            Map<WorkspaceType, Integer> byType = new EnumMap<>(WorkspaceType.class);
            for (WorkspaceType t : WorkspaceType.values()) {
                byType.put(t, 0);
            }
            String typeSql = "SELECT w.type, COUNT(wb.id) AS cnt "
                    + "FROM workspaces w "
                    + "LEFT JOIN workspace_bookings wb ON wb.workspace_id = w.id AND wb.status <> 'CANCELLED' "
                    + "GROUP BY w.type";
            try (PreparedStatement ps = conn.prepareStatement(typeSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    WorkspaceType type = WorkspaceType.valueOf(rs.getString("type"));
                    byType.put(type, rs.getInt("cnt"));
                }
            }
            stats.setBookingsByType(byType);
        }

        stats.setOverdueLoans(loanDao.findAll(LoanStatus.OVERDUE, null));

        return stats;
    }

    private int querySingleInt(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
