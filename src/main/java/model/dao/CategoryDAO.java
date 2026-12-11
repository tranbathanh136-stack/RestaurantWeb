package model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import model.bean.Category;
import util.DBContext;

public class CategoryDAO {

    private Category mapRow(ResultSet rs) throws SQLException {
        Category c = new Category();
        c.setId(rs.getInt("id"));
        c.setName(rs.getString("name"));
        c.setDescription(rs.getString("description"));
        c.setDisplayOrder(rs.getInt("display_order"));
        c.setActive(rs.getBoolean("is_active"));
        c.setCreatedAt(rs.getTimestamp("created_at"));
        return c;
    }

    public List<Category> findAllActive() throws SQLException {
        return search(null, Boolean.TRUE);
    }

    public List<Category> findAll() throws SQLException {
        return search(null, null);
    }

    public List<Category> findAll(boolean activeOnly) throws SQLException {
        return search(null, activeOnly ? Boolean.TRUE : null);
    }

    public List<Category> search(String keyword, boolean activeOnly) throws SQLException {
        return search(keyword, activeOnly ? Boolean.TRUE : null);
    }

    public Category findById(int id) throws SQLException {
        String sql = "SELECT * FROM categories WHERE id = ?";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<Category> search(String keyword, Boolean activeFilter) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM categories WHERE 1 = 1");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            String like = "%" + keyword.trim() + "%";
            sql.append(" AND (name LIKE ? OR description LIKE ?)");
            params.add(like);
            params.add(like);
        }
        if (activeFilter != null) {
            sql.append(" AND is_active = ?");
            params.add(activeFilter);
        }
        sql.append(" ORDER BY display_order ASC, id ASC");

        List<Category> list = new ArrayList<>();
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

    public boolean existsByName(String name, Integer excludeId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT 1 FROM categories WHERE name = ?");
        if (excludeId != null) {
            sql.append(" AND id <> ?");
        }
        sql.append(" LIMIT 1");
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setString(1, name);
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int insert(Category category) throws SQLException {
        String sql = "INSERT INTO categories (name, description, display_order, is_active) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, category.getName());
            ps.setString(2, category.getDescription());
            ps.setInt(3, category.getDisplayOrder());
            ps.setBoolean(4, category.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    category.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public boolean update(Category category) throws SQLException {
        String sql = "UPDATE categories SET name = ?, description = ?, display_order = ?, is_active = ? WHERE id = ?";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category.getName());
            ps.setString(2, category.getDescription());
            ps.setInt(3, category.getDisplayOrder());
            ps.setBoolean(4, category.isActive());
            ps.setInt(5, category.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateActive(int id, boolean active) throws SQLException {
        String sql = "UPDATE categories SET is_active = ? WHERE id = ?";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    public int countNonDeletedMenuItems(int categoryId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM menu_items WHERE category_id = ? AND is_deleted = 0";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countMenuItems(int categoryId) throws SQLException {
        return countNonDeletedMenuItems(categoryId);
    }

    public int countAllMenuItemsIncludingDeleted(int categoryId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM menu_items WHERE category_id = ?";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public boolean deleteById(int categoryId) throws SQLException {
        String sql = "DELETE FROM categories WHERE id = ?";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        return deleteById(id);
    }
}
