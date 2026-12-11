package model.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import model.bean.Order;
import model.bean.OrderItem;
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

    public Order findById(int id) throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return findById(conn, id);
        }
    }

    public Order findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT o.*, t.table_code FROM orders o "
                + "LEFT JOIN restaurant_tables t ON o.table_id = t.id "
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
        String sql = "SELECT o.*, t.table_code FROM orders o "
                + "LEFT JOIN restaurant_tables t ON o.table_id = t.id "
                + "WHERE o.table_id = ? AND o.order_type = 'DINE_IN' AND o.status = 'OPEN' "
                + "ORDER BY o.id DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tableId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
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
                "SELECT o.*, t.table_code FROM orders o "
                        + "LEFT JOIN restaurant_tables t ON o.table_id = t.id "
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
                "SELECT o.*, t.table_code FROM orders o "
                        + "LEFT JOIN restaurant_tables t ON o.table_id = t.id WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            String pattern = "%" + keyword.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            sql.append(" AND (o.order_code LIKE ? OR o.receiver_name LIKE ? OR o.receiver_phone LIKE ?)");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (orderType != null && !orderType.trim().isEmpty()) {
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

    private void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }
}
