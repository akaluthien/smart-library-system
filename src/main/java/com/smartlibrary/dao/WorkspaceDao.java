package com.smartlibrary.dao;

import com.smartlibrary.config.DatabaseManager;
import com.smartlibrary.model.Workspace;
import com.smartlibrary.model.enums.WorkspaceStatus;
import com.smartlibrary.model.enums.WorkspaceType;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WorkspaceDao {

    public List<Workspace> findAll() throws SQLException {
        String sql = "SELECT id, code, name, type, floor, capacity, has_power_outlet, has_whiteboard, status, description "
                + "FROM workspaces ORDER BY code ASC";
        List<Workspace> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Workspace> findAvailableForSlot(LocalDate date, LocalTime startTime, LocalTime endTime, WorkspaceType typeFilter) throws SQLException {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT w.id, w.code, w.name, w.type, w.floor, w.capacity, ")
           .append("w.has_power_outlet, w.has_whiteboard, w.status, w.description ")
           .append("FROM workspaces w ")
           .append("WHERE w.status = 'ACTIVE' ");

        List<Object> params = new ArrayList<>();
        if (typeFilter != null) {
            sql.append("AND w.type = ? ");
            params.add(typeFilter.name());
        }

        sql.append("AND NOT EXISTS (")
           .append("SELECT 1 FROM workspace_bookings wb ")
           .append("WHERE wb.workspace_id = w.id ")
           .append("AND wb.booking_date = ? ")
           .append("AND wb.status IN ('BOOKED', 'CHECKED_IN') ")
           .append("AND wb.start_time < ? AND wb.end_time > ?")
           .append(") ORDER BY w.code ASC");

        params.add(Date.valueOf(date));
        params.add(Time.valueOf(endTime));
        params.add(Time.valueOf(startTime));

        List<Workspace> list = new ArrayList<>();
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

    public Optional<WorkspaceStatus> findStatusForUpdate(Connection conn, long workspaceId) throws SQLException {
        String sql = "SELECT status FROM workspaces WHERE id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, workspaceId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(WorkspaceStatus.valueOf(rs.getString("status")));
                }
            }
        }
        return Optional.empty();
    }

    public boolean existsByCode(String code, Long excludeId) throws SQLException {
        String sql = excludeId == null
                ? "SELECT 1 FROM workspaces WHERE code = ?"
                : "SELECT 1 FROM workspaces WHERE code = ? AND id <> ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            if (excludeId != null) {
                ps.setLong(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public long insert(Workspace ws) throws SQLException {
        String sql = "INSERT INTO workspaces (code, name, type, floor, capacity, has_power_outlet, has_whiteboard, status, description) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, ws.getCode());
            ps.setString(2, ws.getName());
            ps.setString(3, ws.getType().name());
            ps.setString(4, ws.getFloor());
            ps.setInt(5, ws.getCapacity());
            ps.setBoolean(6, ws.isHasPowerOutlet());
            ps.setBoolean(7, ws.isHasWhiteboard());
            ps.setString(8, ws.getStatus().name());
            ps.setString(9, ws.getDescription());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    ws.setId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Çalışma alanı kaydı oluşturulamadı.");
    }

    public void update(Workspace ws) throws SQLException {
        String sql = "UPDATE workspaces SET code = ?, name = ?, type = ?, floor = ?, capacity = ?, "
                + "has_power_outlet = ?, has_whiteboard = ?, status = ?, description = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ws.getCode());
            ps.setString(2, ws.getName());
            ps.setString(3, ws.getType().name());
            ps.setString(4, ws.getFloor());
            ps.setInt(5, ws.getCapacity());
            ps.setBoolean(6, ws.isHasPowerOutlet());
            ps.setBoolean(7, ws.isHasWhiteboard());
            ps.setString(8, ws.getStatus().name());
            ps.setString(9, ws.getDescription());
            ps.setLong(10, ws.getId());
            ps.executeUpdate();
        }
    }

    public void updateStatus(Connection conn, long workspaceId, WorkspaceStatus status) throws SQLException {
        String sql = "UPDATE workspaces SET status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, workspaceId);
            ps.executeUpdate();
        }
    }

    public void delete(Connection conn, long workspaceId) throws SQLException {
        String sql = "DELETE FROM workspaces WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, workspaceId);
            ps.executeUpdate();
        }
    }

    private Workspace mapRow(ResultSet rs) throws SQLException {
        Workspace w = new Workspace();
        w.setId(rs.getLong("id"));
        w.setCode(rs.getString("code"));
        w.setName(rs.getString("name"));
        w.setType(WorkspaceType.valueOf(rs.getString("type")));
        w.setFloor(rs.getString("floor"));
        w.setCapacity(rs.getInt("capacity"));
        w.setHasPowerOutlet(rs.getBoolean("has_power_outlet"));
        w.setHasWhiteboard(rs.getBoolean("has_whiteboard"));
        w.setStatus(WorkspaceStatus.valueOf(rs.getString("status")));
        w.setDescription(rs.getString("description"));
        return w;
    }
}
