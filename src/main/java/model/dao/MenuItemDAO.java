package model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import model.bean.MenuItem;
import util.DBContext;

/**
 * Truy vấn bảng menu_items (FR-04, FR-05, FR-21).
 */
public class MenuItemDAO {

    private MenuItem mapRow(ResultSet rs) throws SQLException {
        MenuItem m = new MenuItem();
        m.setId(rs.getInt("id"));
        m.setCategoryId(rs.getInt("category_id"));
        m.setCategoryName(rs.getString("category_name"));
        m.setName(rs.getString("name"));
        m.setDescription(rs.getString("description"));
        m.setPrice(rs.getLong("price"));
        m.setImageUrl(rs.getString("image_url"));
        m.setAvailable(rs.getBoolean("is_available"));
        m.setDeleted(rs.getBoolean("is_deleted"));
        m.setCreatedAt(rs.getTimestamp("created_at"));
        m.setUpdatedAt(rs.getTimestamp("updated_at"));
        return m;
    }

    public List<MenuItem> search(String keyword, Integer categoryId, boolean availableOnly) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT m.*, c.name AS category_name "
                        + "FROM menu_items m "
                        + "LEFT JOIN categories c ON m.category_id = c.id "
                        + "WHERE m.is_deleted = 0");
        List<Object> params = new ArrayList<>();

        if (availableOnly) {
            sql.append(" AND m.is_available = 1");
        }
        if (categoryId != null && categoryId > 0) {
            sql.append(" AND m.category_id = ?");
            params.add(categoryId);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (m.name LIKE ? OR m.description LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY c.display_order ASC, m.id DESC");

        List<MenuItem> list = new ArrayList<>();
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

    public MenuItem findById(int id) throws SQLException {
        String sql = "SELECT m.*, c.name AS category_name "
                + "FROM menu_items m "
                + "LEFT JOIN categories c ON m.category_id = c.id "
                + "WHERE m.id = ? AND m.is_deleted = 0 LIMIT 1";
        try (Connection conn = DBContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public int insert(MenuItem item) throws SQLException {
        String sql = "INSERT INTO menu_items (category_id, name, description, price, image_url, is_available, is_deleted) "
                + "VALUES (?, ?, ?, ?, ?, ?, 0)";
        try (Connection conn = DBContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, item.getCategoryId());
            ps.setString(2, item.getName());
            ps.setString(3, item.getDescription());
            ps.setLong(4, item.getPrice());
            ps.setString(5, item.getImageUrl());
            ps.setBoolean(6, item.isAvailable());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    item.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public boolean update(MenuItem item) throws SQLException {
        String sql = "UPDATE menu_items SET category_id = ?, name = ?, description = ?, price = ?, "
                + "image_url = ?, is_available = ? WHERE id = ? AND is_deleted = 0";
        try (Connection conn = DBContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, item.getCategoryId());
            ps.setString(2, item.getName());
            ps.setString(3, item.getDescription());
            ps.setLong(4, item.getPrice());
            ps.setString(5, item.getImageUrl());
            ps.setBoolean(6, item.isAvailable());
            ps.setInt(7, item.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateAvailability(int id, boolean available) throws SQLException {
        String sql = "UPDATE menu_items SET is_available = ? WHERE id = ? AND is_deleted = 0";
        try (Connection conn = DBContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, available);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean softDelete(int id) throws SQLException {
        String sql = "UPDATE menu_items SET is_deleted = 1, is_available = 0 WHERE id = ? AND is_deleted = 0";
        try (Connection conn = DBContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }
}
