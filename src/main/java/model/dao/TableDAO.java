package model.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;
import model.bean.RestaurantTable;
import util.DBContext;

public class TableDAO {

    private RestaurantTable mapRow(ResultSet rs) throws SQLException {
        RestaurantTable t = new RestaurantTable();
        t.setId(rs.getInt("id"));
        t.setTableCode(rs.getString("table_code"));
        t.setArea(rs.getString("area"));
        t.setCapacity(rs.getInt("capacity"));
        t.setStatus(rs.getString("status"));
        t.setActive(rs.getBoolean("is_active"));
        return t;
    }

    public RestaurantTable findById(int id) throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return findById(conn, id);
        }
    }

    public RestaurantTable findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT * FROM restaurant_tables WHERE id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public boolean existsByTableCode(String tableCode, Integer excludeId) throws SQLException {
        String sql = (excludeId == null)
                ? "SELECT 1 FROM restaurant_tables WHERE table_code = ? LIMIT 1"
                : "SELECT 1 FROM restaurant_tables WHERE table_code = ? AND id <> ? LIMIT 1";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableCode);
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public List<String> findAllAreas() throws SQLException {
        String sql = "SELECT DISTINCT area FROM restaurant_tables WHERE is_active = 1 ORDER BY area ASC";
        List<String> areas = new ArrayList<>();
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                areas.add(rs.getString("area"));
            }
        }
        return areas;
    }

    public List<RestaurantTable> search(String area, String status, Integer minCapacity, boolean activeOnly)
            throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM restaurant_tables WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (activeOnly) {
            sql.append(" AND is_active = 1");
        }
        if (area != null && !area.trim().isEmpty()) {
            sql.append(" AND area = ?");
            params.add(area.trim());
        }
        if (status != null && !status.trim().isEmpty()) {
            sql.append(" AND status = ?");
            params.add(status.trim().toUpperCase());
        }
        if (minCapacity != null && minCapacity > 0) {
            sql.append(" AND capacity >= ?");
            params.add(minCapacity);
        }
        sql.append(" ORDER BY area ASC, table_code ASC");

        List<RestaurantTable> list = new ArrayList<>();
        try (Connection conn = DBContext.getConnection();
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

    public List<RestaurantTable> findAvailableForReservation(Date date, Time startTime, int durationMinutes,
            int guestCount, Integer excludeReservationId)
            throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return findAvailableForReservation(conn, date, startTime, durationMinutes, guestCount,
                    excludeReservationId);
        }
    }

    public List<RestaurantTable> findAvailableForReservation(Connection conn, Date date, Time startTime,
            int durationMinutes, int guestCount,
            Integer excludeReservationId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT t.* FROM restaurant_tables t "
                        + "WHERE t.is_active = 1 AND t.status <> 'MAINTENANCE' AND t.capacity >= ? "
                        + "AND NOT (t.status = 'OCCUPIED' AND ? = CURDATE() AND ABS(TIME_TO_SEC(?) - TIME_TO_SEC(CURTIME())) < 7200) "
                        + "AND NOT EXISTS ( "
                        + "  SELECT 1 FROM reservations r "
                        + "  WHERE r.table_id = t.id "
                        + "    AND r.reservation_date = ? "
                        + "    AND r.status IN ('CONFIRMED', 'CHECKED_IN') "
                        + "    AND TIME_TO_SEC(r.reservation_time) < (TIME_TO_SEC(?) + (? * 60)) "
                        + "    AND TIME_TO_SEC(?) < (TIME_TO_SEC(r.reservation_time) + (r.duration_minutes * 60)) ");
        if (excludeReservationId != null) {
            sql.append("    AND r.id <> ? ");
        }
        sql.append(") ORDER BY t.capacity ASC, t.area ASC, t.table_code ASC");

        List<RestaurantTable> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            ps.setInt(idx++, guestCount);
            ps.setDate(idx++, date);
            ps.setTime(idx++, startTime);
            ps.setDate(idx++, date);
            ps.setTime(idx++, startTime);
            ps.setInt(idx++, durationMinutes);
            ps.setTime(idx++, startTime);
            if (excludeReservationId != null) {
                ps.setInt(idx, excludeReservationId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public boolean hasOpenUsage(int tableId) throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM orders WHERE table_id = ? AND status = 'OPEN') + "
                + "(SELECT COUNT(*) FROM reservations WHERE table_id = ? AND status IN ('CONFIRMED','CHECKED_IN'))";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tableId);
            ps.setInt(2, tableId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public int insert(RestaurantTable table) throws SQLException {
        String sql = "INSERT INTO restaurant_tables (table_code, area, capacity, status, is_active) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, table.getTableCode());
            ps.setString(2, table.getArea());
            ps.setInt(3, table.getCapacity());
            ps.setString(4, table.getStatus());
            ps.setBoolean(5, table.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    table.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public boolean update(RestaurantTable table) throws SQLException {
        String sql = "UPDATE restaurant_tables SET table_code = ?, area = ?, capacity = ?, status = ?, is_active = ? "
                + "WHERE id = ?";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, table.getTableCode());
            ps.setString(2, table.getArea());
            ps.setInt(3, table.getCapacity());
            ps.setString(4, table.getStatus());
            ps.setBoolean(5, table.isActive());
            ps.setInt(6, table.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateStatus(int tableId, String status) throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return updateStatus(conn, tableId, status);
        }
    }

    public boolean updateStatus(Connection conn, int tableId, String status) throws SQLException {
        String sql = "UPDATE restaurant_tables SET status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, tableId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM restaurant_tables WHERE id = ?";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }
}
