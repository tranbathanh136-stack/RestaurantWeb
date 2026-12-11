package model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.bean.Payment;
import model.bean.Reservation;
import model.bean.ReservationItem;
import util.DBContext;

public class ReservationDAO {

    private Reservation mapReservationRow(ResultSet rs) throws SQLException {
        Reservation r = new Reservation();
        r.setId(rs.getInt("id"));
        r.setReservationCode(rs.getString("reservation_code"));
        r.setUserId(rs.getInt("user_id"));

        int tableId = rs.getInt("table_id");
        r.setTableId(rs.wasNull() ? null : tableId);
        if (hasColumn(rs, "table_code")) {
            r.setTableCode(rs.getString("table_code"));
        }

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

        int handledBy = rs.getInt("handled_by");
        r.setHandledBy(rs.wasNull() ? null : handledBy);
        r.setCreatedAt(rs.getTimestamp("created_at"));
        r.setUpdatedAt(rs.getTimestamp("updated_at"));
        return r;
    }

    private ReservationItem mapItemRow(ResultSet rs) throws SQLException {
        ReservationItem item = new ReservationItem();
        item.setId(rs.getInt("id"));
        item.setReservationId(rs.getInt("reservation_id"));
        item.setMenuItemId(rs.getInt("menu_item_id"));
        item.setItemName(rs.getString("item_name"));
        item.setUnitPrice(rs.getLong("unit_price"));
        item.setQuantity(rs.getInt("quantity"));
        item.setItemNote(rs.getString("item_note"));
        item.setLineTotal(rs.getLong("line_total"));
        return item;
    }

    private Payment mapPaymentRow(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setId(rs.getInt("id"));
        p.setPaymentCode(rs.getString("payment_code"));
        p.setPaymentPurpose(rs.getString("payment_purpose"));

        int resId = rs.getInt("reservation_id");
        p.setReservationId(rs.wasNull() ? null : resId);
        int orderId = rs.getInt("order_id");
        p.setOrderId(rs.wasNull() ? null : orderId);

        p.setPaymentMethod(rs.getString("payment_method"));
        p.setAmount(rs.getLong("amount"));
        p.setTransferReference(rs.getString("transfer_reference"));
        p.setStatus(rs.getString("status"));

        int verifiedBy = rs.getInt("verified_by");
        p.setVerifiedBy(rs.wasNull() ? null : verifiedBy);
        p.setPaidAt(rs.getTimestamp("paid_at"));
        p.setVerifiedAt(rs.getTimestamp("verified_at"));
        return p;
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

    public int insert(Connection conn, Reservation r) throws SQLException {
        String sql = "INSERT INTO reservations ("
                + "reservation_code, user_id, table_id, reservation_date, reservation_time, "
                + "duration_minutes, guest_count, area_preference, customer_name, customer_phone, "
                + "note, has_preorder, preorder_subtotal, deposit_required, deposit_paid, "
                + "deposit_status, status, handled_by"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, r.getReservationCode());
            ps.setInt(2, r.getUserId());
            if (r.getTableId() == null) {
                ps.setNull(3, Types.INTEGER);
            } else {
                ps.setInt(3, r.getTableId());
            }
            ps.setDate(4, r.getReservationDate());
            ps.setTime(5, r.getReservationTime());
            ps.setInt(6, r.getDurationMinutes());
            ps.setInt(7, r.getGuestCount());
            ps.setString(8, r.getAreaPreference());
            ps.setString(9, r.getCustomerName());
            ps.setString(10, r.getCustomerPhone());
            ps.setString(11, r.getNote());
            ps.setBoolean(12, r.isHasPreorder());
            ps.setLong(13, r.getPreorderSubtotal());
            ps.setLong(14, r.getDepositRequired());
            ps.setLong(15, r.getDepositPaid());
            ps.setString(16, r.getDepositStatus());
            ps.setString(17, r.getStatus());
            if (r.getHandledBy() == null) {
                ps.setNull(18, Types.INTEGER);
            } else {
                ps.setInt(18, r.getHandledBy());
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    r.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public int insertItem(Connection conn, ReservationItem item) throws SQLException {
        String sql = "INSERT INTO reservation_items ("
                + "reservation_id, menu_item_id, item_name, unit_price, quantity, item_note, line_total"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, item.getReservationId());
            ps.setInt(2, item.getMenuItemId());
            ps.setString(3, item.getItemName());
            ps.setLong(4, item.getUnitPrice());
            ps.setInt(5, item.getQuantity());
            ps.setString(6, item.getItemNote());
            ps.setLong(7, item.getLineTotal());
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

    public Reservation findById(int id) throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return findById(conn, id);
        }
    }

    public Reservation findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT r.*, t.table_code "
                + "FROM reservations r "
                + "LEFT JOIN restaurant_tables t ON r.table_id = t.id "
                + "WHERE r.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapReservationRow(rs) : null;
            }
        }
    }

    public Reservation findByCode(String reservationCode) throws SQLException {
        String sql = "SELECT r.*, t.table_code "
                + "FROM reservations r "
                + "LEFT JOIN restaurant_tables t ON r.table_id = t.id "
                + "WHERE r.reservation_code = ?";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, reservationCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapReservationRow(rs) : null;
            }
        }
    }

    public List<Reservation> findByUserId(int userId, String statusFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT r.*, t.table_code "
                        + "FROM reservations r "
                        + "LEFT JOIN restaurant_tables t ON r.table_id = t.id "
                        + "WHERE r.user_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(userId);

        if (statusFilter != null && !statusFilter.trim().isEmpty()) {
            sql.append(" AND r.status = ?");
            params.add(statusFilter.trim().toUpperCase());
        }
        sql.append(" ORDER BY r.created_at DESC, r.id DESC");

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

    public List<ReservationItem> findItemsByReservationId(int reservationId) throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return findItemsByReservationId(conn, reservationId);
        }
    }

    public List<ReservationItem> findItemsByReservationId(Connection conn, int reservationId) throws SQLException {
        String sql = "SELECT * FROM reservation_items WHERE reservation_id = ? ORDER BY id ASC";
        List<ReservationItem> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapItemRow(rs));
                }
            }
        }
        return items;
    }

    public boolean cancelByUser(Connection conn, int reservationId, int userId) throws SQLException {
        String sql = "UPDATE reservations SET status = 'CANCELLED' "
                + "WHERE id = ? AND user_id = ? AND status = 'PENDING'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public Map<String, String> findDepositSettings() throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return findDepositSettings(conn);
        }
    }

    public Map<String, String> findDepositSettings(Connection conn) throws SQLException {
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

    public Payment findLatestDepositPayment(int reservationId) throws SQLException {
        String sql = "SELECT * FROM payments "
                + "WHERE reservation_id = ? AND payment_purpose = 'DEPOSIT' "
                + "ORDER BY paid_at DESC, id DESC LIMIT 1";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapPaymentRow(rs) : null;
            }
        }
    }

    public List<Payment> findDepositPaymentsByReservationId(int reservationId) throws SQLException {
        String sql = "SELECT * FROM payments "
                + "WHERE reservation_id = ? AND payment_purpose = 'DEPOSIT' "
                + "ORDER BY paid_at DESC, id DESC";
        List<Payment> list = new ArrayList<>();
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapPaymentRow(rs));
                }
            }
        }
        return list;
    }

    public int insertDepositPayment(Connection conn, Payment p) throws SQLException {
        String sql = "INSERT INTO payments ("
                + "payment_code, payment_purpose, reservation_id, order_id, payment_method, "
                + "amount, transfer_reference, status, verified_by, verified_at"
                + ") VALUES (?, 'DEPOSIT', ?, NULL, 'BANK_TRANSFER', ?, ?, 'PENDING', NULL, NULL)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getPaymentCode());
            ps.setInt(2, p.getReservationId());
            ps.setLong(3, p.getAmount());
            ps.setString(4, p.getTransferReference());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    p.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }
}
