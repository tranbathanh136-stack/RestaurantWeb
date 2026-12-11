package model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import model.bean.Payment;
import util.DBContext;

public class PaymentDAO {

    private Payment mapRow(ResultSet rs) throws SQLException {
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
        if (hasColumn(rs, "verifier_name")) {
            p.setVerifierName(rs.getString("verifier_name"));
        }
        if (hasColumn(rs, "verifier_username")) {
            p.setVerifierUsername(rs.getString("verifier_username"));
        }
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

    public int insert(Payment p) throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return insert(conn, p);
        }
    }

    public int insert(Connection conn, Payment p) throws SQLException {
        String sql = "INSERT INTO payments ("
                + "payment_code, payment_purpose, reservation_id, order_id, payment_method, "
                + "amount, transfer_reference, status, verified_by, verified_at"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getPaymentCode());
            ps.setString(2, p.getPaymentPurpose());
            if (p.getReservationId() == null) {
                ps.setNull(3, Types.INTEGER);
            } else {
                ps.setInt(3, p.getReservationId());
            }
            if (p.getOrderId() == null) {
                ps.setNull(4, Types.INTEGER);
            } else {
                ps.setInt(4, p.getOrderId());
            }
            ps.setString(5, p.getPaymentMethod());
            ps.setLong(6, p.getAmount());
            ps.setString(7, p.getTransferReference());
            ps.setString(8, p.getStatus());
            if (p.getVerifiedBy() == null) {
                ps.setNull(9, Types.INTEGER);
            } else {
                ps.setInt(9, p.getVerifiedBy());
            }
            if (p.getVerifiedAt() == null) {
                ps.setNull(10, Types.TIMESTAMP);
            } else {
                ps.setTimestamp(10, p.getVerifiedAt());
            }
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

    public List<Payment> findByReservationId(int reservationId) throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return findByReservationId(conn, reservationId);
        }
    }

    public List<Payment> findByReservationId(Connection conn, int reservationId) throws SQLException {
        String sql = "SELECT p.*, u.full_name AS verifier_name, u.username AS verifier_username "
                + "FROM payments p LEFT JOIN users u ON p.verified_by = u.id "
                + "WHERE p.reservation_id = ? ORDER BY p.paid_at DESC, p.id DESC";
        List<Payment> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<Payment> findByOrderId(int orderId) throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return findByOrderId(conn, orderId);
        }
    }

    public List<Payment> findByOrderId(Connection conn, int orderId) throws SQLException {
        String sql = "SELECT p.*, u.full_name AS verifier_name, u.username AS verifier_username "
                + "FROM payments p LEFT JOIN users u ON p.verified_by = u.id "
                + "WHERE p.order_id = ? ORDER BY p.paid_at DESC, p.id DESC";
        List<Payment> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Payment findLatestByOrderId(int orderId) throws SQLException {
        String sql = "SELECT p.*, u.full_name AS verifier_name, u.username AS verifier_username "
                + "FROM payments p LEFT JOIN users u ON p.verified_by = u.id "
                + "WHERE p.order_id = ? ORDER BY p.paid_at DESC, p.id DESC LIMIT 1";
        try (Connection conn = DBContext.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public boolean updateTransferReference(Connection conn, int paymentId, String transferReference)
            throws SQLException {
        String sql = "UPDATE payments SET transfer_reference = ?, status = 'PENDING' WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, transferReference);
            ps.setInt(2, paymentId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean verifyPayment(Connection conn, int paymentId, int staffId, String status) throws SQLException {
        String sql = "UPDATE payments SET status = ?, verified_by = ?, verified_at = NOW() WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, staffId);
            ps.setInt(3, paymentId);
            return ps.executeUpdate() > 0;
        }
    }
}
