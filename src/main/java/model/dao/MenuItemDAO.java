package model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import model.bean.MenuItem;
import util.DBContext;

public class MenuItemDAO {

    private MenuItem mapRow(ResultSet rs) throws SQLException {
        MenuItem item = new MenuItem();
        item.setId(rs.getInt("id"));
        item.setCategoryId(rs.getInt("category_id"));
        if (hasColumn(rs, "category_name")) {
            item.setCategoryName(rs.getString("category_name"));
        }
        item.setName(rs.getString("name"));
        item.setDescription(rs.getString("description"));
        item.setPrice(rs.getLong("price"));
        item.setImageUrl(rs.getString("image_url"));
        item.setAvailable(rs.getBoolean("is_available"));
        item.setDeleted(rs.getBoolean("is_deleted"));
        item.setCreatedAt(rs.getTimestamp("created_at"));
        item.setUpdatedAt(rs.getTimestamp("updated_at"));
        return item;
    }

    private boolean hasColumn(ResultSet rs, String columnName) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        int count = meta.getColumnCount();
        for (int i = 1; i <= count; i++) {
            if (columnName.equalsIgnoreCase(meta.getColumnLabel(i))) {
                return true;
            }
        }
        return false;
    }

    public MenuItem findById(int id) throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return findById(conn, id);
        }
    }

    public MenuItem findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT m.*, c.name AS category_name "
                + "FROM menu_items m "
                + "JOIN categories c ON m.category_id = c.id "
                + "WHERE m.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<MenuItem> findFeatured(int limit) throws SQLException {
        String sql = "SELECT m.*, c.name AS category_name "
                + "FROM menu_items m "
                + "JOIN categories c ON m.category_id = c.id "
                + "WHERE m.is_deleted = 0 AND m.is_available = 1 AND c.is_active = 1 "
                + "ORDER BY c.display_order ASC, m.id ASC "
                + "LIMIT ?";
        List<MenuItem> list = new ArrayList<>();
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<MenuItem> findAllAvailable() throws SQLException {
        String sql = "SELECT m.*, c.name AS category_name "
                + "FROM menu_items m "
                + "JOIN categories c ON m.category_id = c.id "
                + "WHERE m.is_deleted = 0 AND m.is_available = 1 AND c.is_active = 1 "
                + "ORDER BY c.display_order ASC, m.name ASC";
        List<MenuItem> list = new ArrayList<>();
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<MenuItem> findRelatedByCategory(int categoryId, int excludeItemId, int limit) throws SQLException {
        String sql = "SELECT m.*, c.name AS category_name "
                + "FROM menu_items m "
                + "JOIN categories c ON m.category_id = c.id "
                + "WHERE m.category_id = ? AND m.id <> ? "
                + "AND m.is_deleted = 0 AND m.is_available = 1 AND c.is_active = 1 "
                + "ORDER BY m.id ASC "
                + "LIMIT ?";
        List<MenuItem> list = new ArrayList<>();
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.setInt(2, excludeItemId);
            ps.setInt(3, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<MenuItem> search(String keyword, Integer categoryId, Long minPrice, Long maxPrice,
            boolean onlyAvailable, int page, int pageSize) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT m.*, c.name AS category_name "
                        + "FROM menu_items m "
                        + "JOIN categories c ON m.category_id = c.id "
                        + "WHERE m.is_deleted = 0 AND c.is_active = 1");
        List<Object> params = new ArrayList<>();
        appendSearchFilters(sql, params, keyword, categoryId, minPrice, maxPrice, onlyAvailable);
        sql.append(" ORDER BY c.display_order ASC, m.is_available DESC, m.id ASC");

        int safePageSize = Math.max(1, pageSize);
        int safePage = Math.max(1, page);
        int offset = (safePage - 1) * safePageSize;
        sql.append(" LIMIT ? OFFSET ?");
        params.add(safePageSize);
        params.add(offset);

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

    public int countSearch(String keyword, Integer categoryId, Long minPrice, Long maxPrice,
            boolean onlyAvailable) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) "
                        + "FROM menu_items m "
                        + "JOIN categories c ON m.category_id = c.id "
                        + "WHERE m.is_deleted = 0 AND c.is_active = 1");
        List<Object> params = new ArrayList<>();
        appendSearchFilters(sql, params, keyword, categoryId, minPrice, maxPrice, onlyAvailable);

        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private void appendSearchFilters(StringBuilder sql, List<Object> params, String keyword,
            Integer categoryId, Long minPrice, Long maxPrice, boolean onlyAvailable) {
        if (keyword != null && !keyword.trim().isEmpty()) {
            String like = "%" + keyword.trim() + "%";
            sql.append(" AND (m.name LIKE ? OR m.description LIKE ?)");
            params.add(like);
            params.add(like);
        }
        if (categoryId != null && categoryId > 0) {
            sql.append(" AND m.category_id = ?");
            params.add(categoryId);
        }
        if (minPrice != null && minPrice >= 0) {
            sql.append(" AND m.price >= ?");
            params.add(minPrice);
        }
        if (maxPrice != null && maxPrice >= 0) {
            sql.append(" AND m.price <= ?");
            params.add(maxPrice);
        }
        if (onlyAvailable) {
            sql.append(" AND m.is_available = 1");
        }
    }

    public List<MenuItem> findAllForAdmin(String keyword, Integer categoryId, Boolean availableFilter)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT m.*, c.name AS category_name "
                        + "FROM menu_items m "
                        + "JOIN categories c ON m.category_id = c.id "
                        + "WHERE m.is_deleted = 0");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            String like = "%" + keyword.trim() + "%";
            sql.append(" AND (m.name LIKE ? OR m.description LIKE ?)");
            params.add(like);
            params.add(like);
        }
        if (categoryId != null && categoryId > 0) {
            sql.append(" AND m.category_id = ?");
            params.add(categoryId);
        }
        if (availableFilter != null) {
            sql.append(" AND m.is_available = ?");
            params.add(availableFilter);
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

    public List<MenuItem> search(String keyword, Integer categoryId, boolean availableOnly) throws SQLException {
        return findAllForAdmin(keyword, categoryId, availableOnly ? Boolean.TRUE : null);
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
        String sql = "UPDATE menu_items "
                + "SET category_id = ?, name = ?, description = ?, price = ?, image_url = ?, is_available = ? "
                + "WHERE id = ? AND is_deleted = 0";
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
        String sql = "UPDATE menu_items SET is_deleted = 1, is_available = 0 WHERE id = ?";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }
}
