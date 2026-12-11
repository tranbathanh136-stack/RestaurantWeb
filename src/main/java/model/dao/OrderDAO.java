package model.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.bean.Category;
import model.bean.MenuItem;
import model.bean.Order;
import model.bean.OrderItem;
import model.bean.Reservation;
import model.bean.ReservationItem;
import util.DBContext;

public class OrderDAO {

    private Order mapRow(ResultSet rs) throws SQLException {
        Order o = new Order();
        o.setId(rs.getInt("id"));
        o.setOrderCode(rs.getString("order_code"));
        o.setOrderType(rs.getString("order_type"));

        int userId = rs.getInt("user_id");
        o.setUserId(rs.wasNull() ? null : userId);
        int staffId = rs.getInt("staff_id");
        o.setStaffId(rs.wasNull() ? null : staffId);
        if (hasColumn(rs, "staff_name")) {
            o.setStaffName(rs.getString("staff_name"));
        }
        if (hasColumn(rs, "staff_username")) {
            o.setStaffUsername(rs.getString("staff_username"));
        }
        int tableId = rs.getInt("table_id");
        o.setTableId(rs.wasNull() ? null : tableId);
        o.setTableCode(rs.getString("table_code"));
        int resId = rs.getInt("reservation_id");
        o.setReservationId(rs.wasNull() ? null : resId);

        o.setReceiverName(rs.getString("receiver_name"));
        o.setReceiverPhone(rs.getString("receiver_phone"));
        o.setDeliveryAddress(rs.getString("delivery_address"));
        o.setPickupTime(rs.getTimestamp("pickup_time"));
        o.setOrderNote(rs.getString("order_note"));
        o.setSubtotal(rs.getLong("subtotal"));
        o.setShippingFee(rs.getLong("shipping_fee"));
        o.setDepositDeducted(rs.getLong("deposit_deducted"));
        o.setTotalAmount(rs.getLong("total_amount"));
        o.setStatus(rs.getString("status"));
        o.setPaymentStatus(rs.getString("payment_status"));
        o.setCreatedAt(rs.getTimestamp("created_at"));
        o.setUpdatedAt(rs.getTimestamp("updated_at"));
        o.setCompletedAt(rs.getTimestamp("completed_at"));
        return o;
    }

    private OrderItem mapItemRow(ResultSet rs) throws SQLException {
        OrderItem item = new OrderItem();
        item.setId(rs.getInt("id"));
        item.setOrderId(rs.getInt("order_id"));
        item.setMenuItemId(rs.getInt("menu_item_id"));
        item.setItemName(rs.getString("item_name"));
        item.setUnitPrice(rs.getLong("unit_price"));
        item.setQuantity(rs.getInt("quantity"));
        item.setItemNote(rs.getString("item_note"));
        item.setItemStatus(rs.getString("item_status"));
        item.setLineTotal(rs.getLong("line_total"));
        return item;
    }

    private Reservation mapReservationRow(ResultSet rs) throws SQLException {
        Reservation r = new Reservation();
        r.setId(rs.getInt("id"));
        r.setReservationCode(rs.getString("reservation_code"));
        r.setUserId(rs.getInt("user_id"));
        int tId = rs.getInt("table_id");
        r.setTableId(rs.wasNull() ? null : tId);
        r.setTableCode(rs.getString("table_code"));
        r.setReservationDate(rs.getDate("reservation_date"));
        r.setReservationTime(rs.getTime("reservation_time"));
        r.setDurationMinutes(rs.getInt("duration_minutes"));
        r.setGuestCount(rs.getInt("guest_count"));
        r.setAreaPreference(rs.getString("area_preference"));
        r.setCustomerName(rs.getString("customer_name"));
        r.setCustomerPhone(rs.getString("customer_phone"));
        r.setNote(rs.getString("note"));
        r.setHasPreorder(rs.getBoolean("has_preorder"));
        r.setPreorderSubtotal(rs.getLong("preorder_subtotal"));
        r.setDepositRequired(rs.getLong("deposit_required"));
        r.setDepositPaid(rs.getLong("deposit_paid"));
        r.setDepositStatus(rs.getString("deposit_status"));
        r.setStatus(rs.getString("status"));
        int hBy = rs.getInt("handled_by");
        r.setHandledBy(rs.wasNull() ? null : hBy);
        if (hasColumn(rs, "handler_name")) {
            r.setHandlerName(rs.getString("handler_name"));
        }
        if (hasColumn(rs, "handler_username")) {
            r.setHandlerUsername(rs.getString("handler_username"));
        }
        r.setCreatedAt(rs.getTimestamp("created_at"));
        r.setUpdatedAt(rs.getTimestamp("updated_at"));
        return r;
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

    public Order findById(int id) throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return findById(conn, id);
        }
    }

    public Order findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT o.*, t.table_code, su.full_name AS staff_name, su.username AS staff_username "
                + "FROM orders o "
                + "LEFT JOIN restaurant_tables t ON o.table_id = t.id "
                + "LEFT JOIN users su ON o.staff_id = su.id "
                + "WHERE o.id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public Order findOpenOrderByTableId(int tableId) throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return findOpenOrderByTableId(conn, tableId);
        }
    }

    public Order findOpenOrderByTableId(Connection conn, int tableId) throws SQLException {
        String sql = "SELECT o.*, t.table_code, su.full_name AS staff_name, su.username AS staff_username "
                + "FROM orders o "
                + "LEFT JOIN restaurant_tables t ON o.table_id = t.id "
                + "LEFT JOIN users su ON o.staff_id = su.id "
                + "WHERE o.table_id = ? AND o.order_type = 'DINE_IN' AND o.status = 'OPEN' "
                + "ORDER BY o.id DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tableId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public Map<Integer, Order> findAllOpenDineInOrdersMap() throws SQLException {
        String sql = "SELECT o.*, t.table_code, su.full_name AS staff_name, su.username AS staff_username "
                + "FROM orders o "
                + "LEFT JOIN restaurant_tables t ON o.table_id = t.id "
                + "LEFT JOIN users su ON o.staff_id = su.id "
                + "WHERE o.order_type = 'DINE_IN' AND o.status = 'OPEN' AND o.table_id IS NOT NULL";
        Map<Integer, Order> map = new LinkedHashMap<>();
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Order o = mapRow(rs);
                map.put(o.getTableId(), o);
            }
        }
        return map;
    }

    public List<OrderItem> findItemsByOrderId(int orderId) throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return findItemsByOrderId(conn, orderId);
        }
    }

    public List<OrderItem> findItemsByOrderId(Connection conn, int orderId) throws SQLException {
        String sql = "SELECT * FROM order_items WHERE order_id = ? ORDER BY id ASC";
        List<OrderItem> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapItemRow(rs));
                }
            }
        }
        return list;
    }

    public OrderItem findOrderItemById(Connection conn, int orderItemId) throws SQLException {
        String sql = "SELECT * FROM order_items WHERE id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderItemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapItemRow(rs) : null;
            }
        }
    }

    public List<Order> findByUserId(int userId, String statusFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT o.*, t.table_code, su.full_name AS staff_name, su.username AS staff_username FROM orders o "
                        + "LEFT JOIN restaurant_tables t ON o.table_id = t.id "
                        + "LEFT JOIN users su ON o.staff_id = su.id "
                        + "WHERE o.user_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(userId);
        if (statusFilter != null && !statusFilter.trim().isEmpty()) {
            sql.append(" AND o.status = ?");
            params.add(statusFilter.trim().toUpperCase());
        }
        sql.append(" ORDER BY o.created_at DESC, o.id DESC");

        List<Order> list = new ArrayList<>();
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

    public List<Order> search(String keyword, String orderType, String status, Date orderDate) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT o.*, t.table_code, su.full_name AS staff_name, su.username AS staff_username FROM orders o "
                        + "LEFT JOIN restaurant_tables t ON o.table_id = t.id "
                        + "LEFT JOIN users su ON o.staff_id = su.id WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            String pattern = "%" + escapeLike(keyword.trim()) + "%";
            sql.append(" AND (o.order_code LIKE ? OR o.receiver_name LIKE ? OR o.receiver_phone LIKE ?)");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (orderType != null && !orderType.trim().isEmpty()) {
            sql.append(" AND o.order_type = ?");
            params.add(orderType.trim().toUpperCase());
        } else {
        }
        if (status != null && !status.trim().isEmpty()) {
            sql.append(" AND o.status = ?");
            params.add(status.trim().toUpperCase());
        }
        if (orderDate != null) {
            sql.append(" AND DATE(o.created_at) = ?");
            params.add(orderDate);
        }
        sql.append(" ORDER BY o.created_at DESC, o.id DESC");

        List<Order> list = new ArrayList<>();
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

    public List<Order> searchOnlineOrders(String keyword, String orderType, String status, Date orderDate)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT o.*, t.table_code, su.full_name AS staff_name, su.username AS staff_username FROM orders o "
                        + "LEFT JOIN restaurant_tables t ON o.table_id = t.id "
                        + "LEFT JOIN users su ON o.staff_id = su.id "
                        + "WHERE o.order_type IN ('DELIVERY', 'TAKEAWAY')");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            String pattern = "%" + escapeLike(keyword.trim()) + "%";
            sql.append(" AND (o.order_code LIKE ? OR o.receiver_name LIKE ? OR o.receiver_phone LIKE ?)");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (orderType != null
                && ("DELIVERY".equalsIgnoreCase(orderType.trim()) || "TAKEAWAY".equalsIgnoreCase(orderType.trim()))) {
            sql.append(" AND o.order_type = ?");
            params.add(orderType.trim().toUpperCase());
        }
        if (status != null && !status.trim().isEmpty()) {
            sql.append(" AND o.status = ?");
            params.add(status.trim().toUpperCase());
        }
        if (orderDate != null) {
            sql.append(" AND DATE(o.created_at) = ?");
            params.add(orderDate);
        }
        sql.append(" ORDER BY o.created_at DESC, o.id DESC");

        List<Order> list = new ArrayList<>();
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

    public int insert(Connection conn, Order o) throws SQLException {
        String sql = "INSERT INTO orders ("
                + "order_code, order_type, user_id, staff_id, table_id, reservation_id, "
                + "receiver_name, receiver_phone, delivery_address, pickup_time, order_note, "
                + "subtotal, shipping_fee, deposit_deducted, total_amount, status, payment_status"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, o.getOrderCode());
            ps.setString(2, o.getOrderType());
            setNullableInt(ps, 3, o.getUserId());
            setNullableInt(ps, 4, o.getStaffId());
            setNullableInt(ps, 5, o.getTableId());
            setNullableInt(ps, 6, o.getReservationId());
            ps.setString(7, o.getReceiverName());
            ps.setString(8, o.getReceiverPhone());
            ps.setString(9, o.getDeliveryAddress());
            if (o.getPickupTime() == null) {
                ps.setNull(10, Types.TIMESTAMP);
            } else {
                ps.setTimestamp(10, o.getPickupTime());
            }
            ps.setString(11, o.getOrderNote());
            ps.setLong(12, o.getSubtotal());
            ps.setLong(13, o.getShippingFee());
            ps.setLong(14, o.getDepositDeducted());
            ps.setLong(15, o.getTotalAmount());
            ps.setString(16, o.getStatus());
            ps.setString(17, o.getPaymentStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    o.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public int insertItem(Connection conn, OrderItem item) throws SQLException {
        String sql = "INSERT INTO order_items "
                + "(order_id, menu_item_id, item_name, unit_price, quantity, item_note, item_status, line_total) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, item.getOrderId());
            ps.setInt(2, item.getMenuItemId());
            ps.setString(3, item.getItemName());
            ps.setLong(4, item.getUnitPrice());
            ps.setInt(5, item.getQuantity());
            ps.setString(6, item.getItemNote());
            ps.setString(7, item.getItemStatus());
            ps.setLong(8, item.getLineTotal());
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

    public boolean updateItemQuantity(Connection conn, int orderItemId, int quantity, long lineTotal)
            throws SQLException {
        String sql = "UPDATE order_items SET quantity = ?, line_total = ? WHERE id = ? AND item_status <> 'CANCELLED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setLong(2, lineTotal);
            ps.setInt(3, orderItemId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateItemStatus(Connection conn, int orderItemId, String itemStatus, long lineTotal)
            throws SQLException {
        String sql = "UPDATE order_items SET item_status = ?, line_total = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, itemStatus);
            ps.setLong(2, lineTotal);
            ps.setInt(3, orderItemId);
            return ps.executeUpdate() > 0;
        }
    }

    public long sumActiveItemsTotal(Connection conn, int orderId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(line_total), 0) FROM order_items "
                + "WHERE order_id = ? AND item_status <> 'CANCELLED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    public boolean updateTotals(Connection conn, int orderId, long subtotal, long totalAmount) throws SQLException {
        String sql = "UPDATE orders SET subtotal = ?, total_amount = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, subtotal);
            ps.setLong(2, totalAmount);
            ps.setInt(3, orderId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateStatusAndPayment(Connection conn, int orderId, String status, String paymentStatus,
            Integer staffId, boolean markCompleted) throws SQLException {
        StringBuilder sql = new StringBuilder("UPDATE orders SET status = ?, payment_status = ?");
        if (staffId != null) {
            sql.append(", staff_id = ?");
        }
        if (markCompleted) {
            sql.append(", completed_at = NOW()");
        }
        sql.append(" WHERE id = ?");

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            ps.setString(idx++, status);
            ps.setString(idx++, paymentStatus);
            if (staffId != null) {
                ps.setInt(idx++, staffId);
            }
            ps.setInt(idx, orderId);
            return ps.executeUpdate() > 0;
        }
    }

    public MenuItem findMenuItemById(Connection conn, int menuItemId) throws SQLException {
        String sql = "SELECT m.*, c.name AS category_name FROM menu_items m "
                + "JOIN categories c ON m.category_id = c.id "
                + "WHERE m.id = ? AND m.is_deleted = 0 LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, menuItemId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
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
                return m;
            }
        }
    }

    public List<MenuItem> findAvailableMenuItemsForPos() throws SQLException {
        String sql = "SELECT m.*, c.name AS category_name FROM menu_items m "
                + "JOIN categories c ON m.category_id = c.id "
                + "WHERE m.is_deleted = 0 AND m.is_available = 1 AND c.is_active = 1 "
                + "ORDER BY c.display_order ASC, m.name ASC";
        List<MenuItem> list = new ArrayList<>();
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                MenuItem m = new MenuItem();
                m.setId(rs.getInt("id"));
                m.setCategoryId(rs.getInt("category_id"));
                m.setCategoryName(rs.getString("category_name"));
                m.setName(rs.getString("name"));
                m.setPrice(rs.getLong("price"));
                m.setImageUrl(rs.getString("image_url"));
                m.setAvailable(rs.getBoolean("is_available"));
                list.add(m);
            }
        }
        return list;
    }

    public List<Category> findActiveCategoriesForPos() throws SQLException {
        String sql = "SELECT * FROM categories WHERE is_active = 1 ORDER BY display_order ASC, id ASC";
        List<Category> list = new ArrayList<>();
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Category c = new Category();
                c.setId(rs.getInt("id"));
                c.setName(rs.getString("name"));
                c.setDisplayOrder(rs.getInt("display_order"));
                c.setActive(rs.getBoolean("is_active"));
                list.add(c);
            }
        }
        return list;
    }

    public Map<String, String> findSettingsMap() throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return findSettingsMap(conn);
        }
    }

    public Map<String, String> findSettingsMap(Connection conn) throws SQLException {
        String sql = "SELECT setting_key, setting_value FROM system_settings";
        Map<String, String> map = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("setting_key"), rs.getString("setting_value"));
            }
        }
        return map;
    }

    public Reservation findReservationById(Connection conn, int reservationId) throws SQLException {
        String sql = "SELECT r.*, t.table_code, hu.full_name AS handler_name, hu.username AS handler_username "
                + "FROM reservations r "
                + "LEFT JOIN restaurant_tables t ON r.table_id = t.id "
                + "LEFT JOIN users hu ON r.handled_by = hu.id "
                + "WHERE r.id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapReservationRow(rs) : null;
            }
        }
    }

    public List<ReservationItem> findReservationItems(Connection conn, int reservationId) throws SQLException {
        String sql = "SELECT * FROM reservation_items WHERE reservation_id = ? ORDER BY id ASC";
        List<ReservationItem> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReservationItem ri = new ReservationItem();
                    ri.setId(rs.getInt("id"));
                    ri.setReservationId(rs.getInt("reservation_id"));
                    ri.setMenuItemId(rs.getInt("menu_item_id"));
                    ri.setItemName(rs.getString("item_name"));
                    ri.setUnitPrice(rs.getLong("unit_price"));
                    ri.setQuantity(rs.getInt("quantity"));
                    ri.setItemNote(rs.getString("item_note"));
                    ri.setLineTotal(rs.getLong("line_total"));
                    list.add(ri);
                }
            }
        }
        return list;
    }

    public List<Reservation> searchReservationsForStaff(String keyword, Date reservationDate, String status)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT r.*, t.table_code, hu.full_name AS handler_name, hu.username AS handler_username "
                        + "FROM reservations r "
                        + "LEFT JOIN restaurant_tables t ON r.table_id = t.id "
                        + "LEFT JOIN users hu ON r.handled_by = hu.id WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String pattern = "%" + escapeLike(keyword.trim()) + "%";
            sql.append(" AND (r.reservation_code LIKE ? OR r.customer_name LIKE ? OR r.customer_phone LIKE ?)");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (reservationDate != null) {
            sql.append(" AND r.reservation_date = ?");
            params.add(reservationDate);
        }
        if (status != null && !status.trim().isEmpty()) {
            sql.append(" AND r.status = ?");
            params.add(status.trim().toUpperCase());
        }
        sql.append(" ORDER BY r.reservation_date DESC, r.reservation_time ASC, r.id DESC");

        List<Reservation> list = new ArrayList<>();
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReservationRow(rs));
                }
            }
        }
        return list;
    }

    public Map<Integer, Reservation> findUpcomingConfirmedReservationsWithin2Hours() throws SQLException {
        String sql = "SELECT r.*, t.table_code, hu.full_name AS handler_name, hu.username AS handler_username "
                + "FROM reservations r "
                + "LEFT JOIN restaurant_tables t ON r.table_id = t.id "
                + "LEFT JOIN users hu ON r.handled_by = hu.id "
                + "WHERE r.status = 'CONFIRMED' AND r.table_id IS NOT NULL "
                + "  AND r.reservation_date = CURDATE() "
                + "  AND r.reservation_time BETWEEN SUBTIME(CURTIME(), '00:30:00') AND ADDTIME(CURTIME(), '02:00:00') "
                + "ORDER BY r.reservation_time ASC";
        Map<Integer, Reservation> map = new LinkedHashMap<>();
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Reservation r = mapReservationRow(rs);
                map.putIfAbsent(r.getTableId(), r);
            }
        }
        return map;
    }

    public Map<Integer, List<Reservation>> findActiveReservationsByTableMap() throws SQLException {
        String sql = "SELECT r.*, t.table_code, hu.full_name AS handler_name, hu.username AS handler_username "
                + "FROM reservations r "
                + "LEFT JOIN restaurant_tables t ON r.table_id = t.id "
                + "LEFT JOIN users hu ON r.handled_by = hu.id "
                + "WHERE r.table_id IS NOT NULL "
                + "  AND r.status IN ('CONFIRMED', 'CHECKED_IN') "
                + "  AND r.reservation_date >= CURDATE() "
                + "ORDER BY r.reservation_date ASC, r.reservation_time ASC";
        Map<Integer, List<Reservation>> map = new LinkedHashMap<>();
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Reservation r = mapReservationRow(rs);
                map.computeIfAbsent(r.getTableId(), k -> new ArrayList<>()).add(r);
            }
        }
        return map;
    }

    public boolean isTableConflictForReservation(Connection conn, int tableId, Date date, Time startTime,
            int durationMinutes, int excludeReservationId) throws SQLException {
        String sql = "SELECT 1 FROM reservations r "
                + "WHERE r.table_id = ? AND r.reservation_date = ? AND r.id <> ? "
                + "  AND r.status IN ('CONFIRMED', 'CHECKED_IN') "
                + "  AND TIME_TO_SEC(r.reservation_time) < (TIME_TO_SEC(?) + (? * 60)) "
                + "  AND TIME_TO_SEC(?) < (TIME_TO_SEC(r.reservation_time) + (r.duration_minutes * 60)) LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tableId);
            ps.setDate(2, date);
            ps.setInt(3, excludeReservationId);
            ps.setTime(4, startTime);
            ps.setInt(5, durationMinutes);
            ps.setTime(6, startTime);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean hasOtherConfirmedReservationToday(Connection conn, int tableId, int excludeReservationId)
            throws SQLException {
        String sql = "SELECT 1 FROM reservations "
                + "WHERE table_id = ? AND id <> ? AND reservation_date = CURDATE() "
                + "  AND status = 'CONFIRMED' LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tableId);
            ps.setInt(2, excludeReservationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean updateReservationNote(Connection conn, int reservationId, String note, Integer staffId)
            throws SQLException {
        String sql = (staffId == null)
                ? "UPDATE reservations SET note = ? WHERE id = ?"
                : "UPDATE reservations SET note = ?, handled_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, note);
            if (staffId == null) {
                ps.setInt(2, reservationId);
            } else {
                ps.setInt(2, staffId);
                ps.setInt(3, reservationId);
            }
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateOrderNote(Connection conn, int orderId, String orderNote, Integer staffId)
            throws SQLException {
        String sql = (staffId == null)
                ? "UPDATE orders SET order_note = ? WHERE id = ?"
                : "UPDATE orders SET order_note = ?, staff_id = COALESCE(staff_id, ?) WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, orderNote);
            if (staffId == null) {
                ps.setInt(2, orderId);
            } else {
                ps.setInt(2, staffId);
                ps.setInt(3, orderId);
            }
            return ps.executeUpdate() > 0;
        }
    }

    public boolean markReservationDepositPaid(Connection conn, int reservationId, long depositPaid)
            throws SQLException {
        return markReservationDepositPaid(conn, reservationId, depositPaid, null);
    }

    public boolean markReservationDepositPaid(Connection conn, int reservationId, long depositPaid, Integer staffId)
            throws SQLException {
        String sql = (staffId == null)
                ? "UPDATE reservations SET deposit_paid = ?, deposit_status = 'PAID' WHERE id = ?"
                : "UPDATE reservations SET deposit_paid = ?, deposit_status = 'PAID', handled_by = COALESCE(handled_by, ?) WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, depositPaid);
            if (staffId == null) {
                ps.setInt(2, reservationId);
            } else {
                ps.setInt(2, staffId);
                ps.setInt(3, reservationId);
            }
            return ps.executeUpdate() > 0;
        }
    }

    public boolean approveAndAssignTable(Connection conn, int reservationId, int tableId, int staffId)
            throws SQLException {
        String sql = "UPDATE reservations SET table_id = ?, status = 'CONFIRMED', handled_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tableId);
            ps.setInt(2, staffId);
            ps.setInt(3, reservationId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateReservationStatus(Connection conn, int reservationId, String status, Integer staffId)
            throws SQLException {
        String sql = (staffId == null)
                ? "UPDATE reservations SET status = ? WHERE id = ?"
                : "UPDATE reservations SET status = ?, handled_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            if (staffId == null) {
                ps.setInt(2, reservationId);
            } else {
                ps.setInt(2, staffId);
                ps.setInt(3, reservationId);
            }
            return ps.executeUpdate() > 0;
        }
    }

    public String findUserFullNameById(Integer userId) throws SQLException {
        if (userId == null) {
            return null;
        }
        String sql = "SELECT full_name FROM users WHERE id = ? LIMIT 1";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("full_name") : null;
            }
        }
    }

    public String findUserDisplayLabelById(Connection conn, Integer userId) throws SQLException {
        if (userId == null) {
            return null;
        }
        String sql = "SELECT full_name, username FROM users WHERE id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String fullName = rs.getString("full_name");
                String username = rs.getString("username");
                return (username != null && !username.isEmpty())
                        ? (fullName + " (@" + username + ")")
                        : fullName;
            }
        }
    }

    private void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    private String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
