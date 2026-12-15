package com.smartlibrary.dao;

import com.smartlibrary.config.DatabaseManager;
import com.smartlibrary.model.WorkspaceBooking;
import com.smartlibrary.model.enums.BookingStatus;
import com.smartlibrary.model.enums.WorkspaceType;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BookingDao {

    public boolean hasOverlappingBookingForUpdate(Connection conn, long workspaceId, LocalDate date,
                                                  LocalTime startTime, LocalTime endTime) throws SQLException {
        String sql = "SELECT id FROM workspace_bookings "
                + "WHERE workspace_id = ? AND booking_date = ? "
                + "AND status IN ('BOOKED', 'CHECKED_IN') "
                + "AND start_time < ? AND end_time > ? "
                + "FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, workspaceId);
            ps.setDate(2, Date.valueOf(date));
            ps.setTime(3, Time.valueOf(endTime));
            ps.setTime(4, Time.valueOf(startTime));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean hasUserOverlappingBooking(Connection conn, long userId, LocalDate date,
                                             LocalTime startTime, LocalTime endTime) throws SQLException {
        String sql = "SELECT id FROM workspace_bookings "
                + "WHERE user_id = ? AND booking_date = ? "
                + "AND status IN ('BOOKED', 'CHECKED_IN') "
                + "AND start_time < ? AND end_time > ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setDate(2, Date.valueOf(date));
            ps.setTime(3, Time.valueOf(endTime));
            ps.setTime(4, Time.valueOf(startTime));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public long insert(Connection conn, long workspaceId, long userId, LocalDate date,
                       LocalTime startTime, LocalTime endTime, String notes) throws SQLException {
        String sql = "INSERT INTO workspace_bookings (workspace_id, user_id, booking_date, start_time, end_time, status, notes) "
                + "VALUES (?, ?, ?, ?, ?, 'BOOKED', ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, workspaceId);
            ps.setLong(2, userId);
            ps.setDate(3, Date.valueOf(date));
            ps.setTime(4, Time.valueOf(startTime));
            ps.setTime(5, Time.valueOf(endTime));
            ps.setString(6, notes);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("Randevu kaydı oluşturulamadı.");
    }

    public Optional<WorkspaceBooking> findByIdForUpdate(Connection conn, long bookingId) throws SQLException {
        String sql = baseSelectSql() + "WHERE wb.id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public void updateStatus(Connection conn, long bookingId, BookingStatus status, boolean setCheckedInAt) throws SQLException {
        String sql = setCheckedInAt
                ? "UPDATE workspace_bookings SET status = ?, checked_in_at = NOW() WHERE id = ?"
                : "UPDATE workspace_bookings SET status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, bookingId);
            ps.executeUpdate();
        }
    }

    public int markExpiredNoShows(Connection conn, int graceMinutes) throws SQLException {
        String sql = "UPDATE workspace_bookings SET status = 'NO_SHOW' "
                + "WHERE status = 'BOOKED' "
                + "AND TIMESTAMPADD(MINUTE, ?, TIMESTAMP(booking_date, start_time)) < NOW()";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, graceMinutes);
            return ps.executeUpdate();
        }
    }

    public int markCompletedBookings(Connection conn) throws SQLException {
        String sql = "UPDATE workspace_bookings SET status = 'COMPLETED' "
                + "WHERE status = 'CHECKED_IN' "
                + "AND TIMESTAMP(booking_date, end_time) < NOW()";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            return ps.executeUpdate();
        }
    }

    public int countActiveBookingsForWorkspace(Connection conn, long workspaceId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM workspace_bookings WHERE workspace_id = ? AND status IN ('BOOKED', 'CHECKED_IN')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, workspaceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countCheckedInBookingsForWorkspace(Connection conn, long workspaceId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM workspace_bookings WHERE workspace_id = ? AND status = 'CHECKED_IN'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, workspaceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countBookedBookingsForWorkspace(Connection conn, long workspaceId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM workspace_bookings WHERE workspace_id = ? AND status = 'BOOKED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, workspaceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int cancelBookedForWorkspace(Connection conn, long workspaceId) throws SQLException {
        String sql = "UPDATE workspace_bookings SET status = 'CANCELLED' WHERE workspace_id = ? AND status = 'BOOKED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, workspaceId);
            return ps.executeUpdate();
        }
    }

    public List<WorkspaceBooking> findByUserId(long userId) throws SQLException {
        String sql = baseSelectSql()
                + "WHERE wb.user_id = ? "
                + "ORDER BY wb.booking_date DESC, wb.start_time DESC";
        List<WorkspaceBooking> list = new ArrayList<>();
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

    public List<WorkspaceBooking> findAll(BookingStatus statusFilter, LocalDate dateFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(baseSelectSql()).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (statusFilter != null) {
            sql.append("AND wb.status = ? ");
            params.add(statusFilter.name());
        }
        if (dateFilter != null) {
            sql.append("AND wb.booking_date = ? ");
            params.add(Date.valueOf(dateFilter));
        }
        sql.append("ORDER BY wb.booking_date DESC, wb.start_time DESC");

        List<WorkspaceBooking> list = new ArrayList<>();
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
        return "SELECT wb.id, wb.workspace_id, wb.user_id, wb.booking_date, wb.start_time, wb.end_time, "
                + "wb.status, wb.checked_in_at, wb.created_at, wb.notes, "
                + "w.code AS workspace_code, w.name AS workspace_name, w.type AS workspace_type, w.floor, "
                + "u.full_name AS user_name, u.email AS user_email "
                + "FROM workspace_bookings wb "
                + "JOIN workspaces w ON w.id = wb.workspace_id "
                + "JOIN users u ON u.id = wb.user_id ";
    }

    private WorkspaceBooking mapRow(ResultSet rs) throws SQLException {
        WorkspaceBooking b = new WorkspaceBooking();
        b.setId(rs.getLong("id"));
        b.setWorkspaceId(rs.getLong("workspace_id"));
        b.setUserId(rs.getLong("user_id"));
        Date bookingDate = rs.getDate("booking_date");
        b.setBookingDate(bookingDate != null ? bookingDate.toLocalDate() : null);
        Time start = rs.getTime("start_time");
        b.setStartTime(start != null ? start.toLocalTime() : null);
        Time end = rs.getTime("end_time");
        b.setEndTime(end != null ? end.toLocalTime() : null);
        b.setStatus(BookingStatus.valueOf(rs.getString("status")));
        Timestamp checkedIn = rs.getTimestamp("checked_in_at");
        b.setCheckedInAt(checkedIn != null ? checkedIn.toLocalDateTime() : null);
        Timestamp created = rs.getTimestamp("created_at");
        b.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        b.setNotes(rs.getString("notes"));
        b.setWorkspaceCode(rs.getString("workspace_code"));
        b.setWorkspaceName(rs.getString("workspace_name"));
        b.setWorkspaceType(WorkspaceType.valueOf(rs.getString("workspace_type")));
        b.setFloor(rs.getString("floor"));
        b.setUserName(rs.getString("user_name"));
        b.setUserEmail(rs.getString("user_email"));
        return b;
    }
}
