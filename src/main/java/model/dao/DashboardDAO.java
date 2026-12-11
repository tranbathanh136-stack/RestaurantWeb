package model.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import util.DBContext;

public class DashboardDAO {

    public static class DashboardSummary {
        private long totalRevenue;
        private int completedOrders;
        private long averageOrderValue;
        private int totalReservations;
        private int checkedInReservations;
        private int cancelledReservations;

        public long getTotalRevenue() {
            return totalRevenue;
        }

        public void setTotalRevenue(long totalRevenue) {
            this.totalRevenue = totalRevenue;
        }

        public int getCompletedOrders() {
            return completedOrders;
        }

        public void setCompletedOrders(int completedOrders) {
            this.completedOrders = completedOrders;
        }

        public long getAverageOrderValue() {
            return averageOrderValue;
        }

        public void setAverageOrderValue(long averageOrderValue) {
            this.averageOrderValue = averageOrderValue;
        }

        public int getTotalReservations() {
            return totalReservations;
        }

        public void setTotalReservations(int totalReservations) {
            this.totalReservations = totalReservations;
        }

        public int getCheckedInReservations() {
            return checkedInReservations;
        }

        public void setCheckedInReservations(int checkedInReservations) {
            this.checkedInReservations = checkedInReservations;
        }

        public int getCancelledReservations() {
            return cancelledReservations;
        }

        public void setCancelledReservations(int cancelledReservations) {
            this.cancelledReservations = cancelledReservations;
        }
    }

    public static class DailyRevenuePoint {
        private String date;
        private long revenue;
        private int orderCount;

        public DailyRevenuePoint(String date, long revenue, int orderCount) {
            this.date = date;
            this.revenue = revenue;
            this.orderCount = orderCount;
        }

        public String getDate() {
            return date;
        }

        public long getRevenue() {
            return revenue;
        }

        public int getOrderCount() {
            return orderCount;
        }
    }

    public static class ChannelStat {
        private String orderType;
        private String label;
        private int orderCount;
        private long revenue;
        private double sharePercent;

        public String getOrderType() {
            return orderType;
        }

        public void setOrderType(String orderType) {
            this.orderType = orderType;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public int getOrderCount() {
            return orderCount;
        }

        public void setOrderCount(int orderCount) {
            this.orderCount = orderCount;
        }

        public long getRevenue() {
            return revenue;
        }

        public void setRevenue(long revenue) {
            this.revenue = revenue;
        }

        public double getSharePercent() {
            return sharePercent;
        }

        public void setSharePercent(double sharePercent) {
            this.sharePercent = sharePercent;
        }
    }

    public static class TopMenuItemStat {
        private int menuItemId;
        private String itemName;
        private String categoryName;
        private int totalQuantity;
        private long totalRevenue;

        public int getMenuItemId() {
            return menuItemId;
        }

        public void setMenuItemId(int menuItemId) {
            this.menuItemId = menuItemId;
        }

        public String getItemName() {
            return itemName;
        }

        public void setItemName(String itemName) {
            this.itemName = itemName;
        }

        public String getCategoryName() {
            return categoryName;
        }

        public void setCategoryName(String categoryName) {
            this.categoryName = categoryName;
        }

        public int getTotalQuantity() {
            return totalQuantity;
        }

        public void setTotalQuantity(int totalQuantity) {
            this.totalQuantity = totalQuantity;
        }

        public long getTotalRevenue() {
            return totalRevenue;
        }

        public void setTotalRevenue(long totalRevenue) {
            this.totalRevenue = totalRevenue;
        }
    }

    public DashboardSummary getSummary(LocalDate fromDate, LocalDate toDate) throws SQLException {
        DashboardSummary summary = new DashboardSummary();
        Date sqlFrom = Date.valueOf(fromDate);
        Date sqlTo = Date.valueOf(toDate);

        String orderSql = "SELECT COALESCE(SUM(subtotal + shipping_fee), 0) AS total_revenue, "
                + "COUNT(*) AS completed_orders "
                + "FROM orders "
                + "WHERE status = 'COMPLETED' AND payment_status = 'PAID' "
                + "AND COALESCE(completed_at, created_at) >= ? "
                + "AND COALESCE(completed_at, created_at) < DATE_ADD(?, INTERVAL 1 DAY)";

        String resSql = "SELECT COUNT(*) AS total_res, "
                + "COALESCE(SUM(CASE WHEN status IN ('CHECKED_IN', 'COMPLETED') THEN 1 ELSE 0 END), 0) AS checked_in_res, "
                + "COALESCE(SUM(CASE WHEN status = 'CANCELLED' THEN 1 ELSE 0 END), 0) AS cancelled_res "
                + "FROM reservations "
                + "WHERE reservation_date BETWEEN ? AND ?";

        try (Connection conn = DBContext.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(orderSql)) {
                ps.setDate(1, sqlFrom);
                ps.setDate(2, sqlTo);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        long revenue = rs.getLong("total_revenue");
                        int count = rs.getInt("completed_orders");
                        summary.setTotalRevenue(revenue);
                        summary.setCompletedOrders(count);
                        summary.setAverageOrderValue(count > 0 ? Math.round((double) revenue / count) : 0L);
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(resSql)) {
                ps.setDate(1, sqlFrom);
                ps.setDate(2, sqlTo);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        summary.setTotalReservations(rs.getInt("total_res"));
                        summary.setCheckedInReservations(rs.getInt("checked_in_res"));
                        summary.setCancelledReservations(rs.getInt("cancelled_res"));
                    }
                }
            }
        }
        return summary;
    }

    public List<DailyRevenuePoint> getDailyRevenue(LocalDate fromDate, LocalDate toDate) throws SQLException {
        String sql = "SELECT DATE(COALESCE(completed_at, created_at)) AS rev_date, "
                + "COALESCE(SUM(subtotal + shipping_fee), 0) AS revenue, "
                + "COUNT(*) AS order_count "
                + "FROM orders "
                + "WHERE status = 'COMPLETED' AND payment_status = 'PAID' "
                + "AND COALESCE(completed_at, created_at) >= ? "
                + "AND COALESCE(completed_at, created_at) < DATE_ADD(?, INTERVAL 1 DAY) "
                + "GROUP BY DATE(COALESCE(completed_at, created_at)) "
                + "ORDER BY rev_date ASC";

        Map<LocalDate, DailyRevenuePoint> dbMap = new LinkedHashMap<>();
        try (Connection conn = DBContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fromDate));
            ps.setDate(2, Date.valueOf(toDate));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate d = rs.getDate("rev_date").toLocalDate();
                    dbMap.put(d, new DailyRevenuePoint(
                            d.toString(),
                            rs.getLong("revenue"),
                            rs.getInt("order_count")
                    ));
                }
            }
        }

        List<DailyRevenuePoint> result = new ArrayList<>();
        if (!fromDate.plusDays(366).isBefore(toDate)) {
            for (LocalDate cur = fromDate; !cur.isAfter(toDate); cur = cur.plusDays(1)) {
                DailyRevenuePoint existing = dbMap.get(cur);
                result.add(existing != null ? existing : new DailyRevenuePoint(cur.toString(), 0L, 0));
            }
        } else {
            result.addAll(dbMap.values());
        }
        return result;
    }

    public List<ChannelStat> getChannelBreakdown(LocalDate fromDate, LocalDate toDate) throws SQLException {
        String sql = "SELECT order_type, COUNT(*) AS order_count, "
                + "COALESCE(SUM(subtotal + shipping_fee), 0) AS revenue "
                + "FROM orders "
                + "WHERE status = 'COMPLETED' AND payment_status = 'PAID' "
                + "AND COALESCE(completed_at, created_at) >= ? "
                + "AND COALESCE(completed_at, created_at) < DATE_ADD(?, INTERVAL 1 DAY) "
                + "GROUP BY order_type";

        Map<String, ChannelStat> channelMap = new LinkedHashMap<>();
        channelMap.put("DINE_IN", initChannel("DINE_IN", "Tại bàn (DINE_IN)"));
        channelMap.put("DELIVERY", initChannel("DELIVERY", "Giao hàng (DELIVERY)"));
        channelMap.put("TAKEAWAY", initChannel("TAKEAWAY", "Mang về (TAKEAWAY)"));

        long grandRevenue = 0L;
        try (Connection conn = DBContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fromDate));
            ps.setDate(2, Date.valueOf(toDate));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String type = rs.getString("order_type");
                    ChannelStat stat = channelMap.get(type);
                    if (stat != null) {
                        long rev = rs.getLong("revenue");
                        stat.setOrderCount(rs.getInt("order_count"));
                        stat.setRevenue(rev);
                        grandRevenue += rev;
                    }
                }
            }
        }

        for (ChannelStat stat : channelMap.values()) {
            if (grandRevenue > 0) {
                double pct = (stat.getRevenue() * 100.0) / grandRevenue;
                stat.setSharePercent(Math.round(pct * 10.0) / 10.0);
            } else {
                stat.setSharePercent(0.0);
            }
        }
        return new ArrayList<>(channelMap.values());
    }

    private ChannelStat initChannel(String type, String label) {
        ChannelStat stat = new ChannelStat();
        stat.setOrderType(type);
        stat.setLabel(label);
        stat.setOrderCount(0);
        stat.setRevenue(0L);
        stat.setSharePercent(0.0);
        return stat;
    }

    public List<TopMenuItemStat> getTopSellingItems(LocalDate fromDate, LocalDate toDate, int limit)
            throws SQLException {
        String sql = "SELECT oi.menu_item_id, oi.item_name, "
                + "COALESCE(MAX(c.name), 'Khác') AS category_name, "
                + "COALESCE(SUM(oi.quantity), 0) AS total_qty, "
                + "COALESCE(SUM(oi.line_total), 0) AS total_revenue "
                + "FROM order_items oi "
                + "INNER JOIN orders o ON oi.order_id = o.id "
                + "LEFT JOIN menu_items m ON oi.menu_item_id = m.id "
                + "LEFT JOIN categories c ON m.category_id = c.id "
                + "WHERE o.status = 'COMPLETED' AND o.payment_status = 'PAID' "
                + "AND oi.item_status <> 'CANCELLED' "
                + "AND COALESCE(o.completed_at, o.created_at) >= ? "
                + "AND COALESCE(o.completed_at, o.created_at) < DATE_ADD(?, INTERVAL 1 DAY) "
                + "GROUP BY oi.menu_item_id, oi.item_name "
                + "ORDER BY total_qty DESC, total_revenue DESC "
                + "LIMIT ?";

        List<TopMenuItemStat> list = new ArrayList<>();
        try (Connection conn = DBContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fromDate));
            ps.setDate(2, Date.valueOf(toDate));
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TopMenuItemStat item = new TopMenuItemStat();
                    item.setMenuItemId(rs.getInt("menu_item_id"));
                    item.setItemName(rs.getString("item_name"));
                    item.setCategoryName(rs.getString("category_name"));
                    item.setTotalQuantity(rs.getInt("total_qty"));
                    item.setTotalRevenue(rs.getLong("total_revenue"));
                    list.add(item);
                }
            }
        }
        return list;
    }

    public static class StaffAuditSummary {
        private int staffId;
        private String fullName;
        private String username;
        private String role;
        private boolean active;
        private int ordersHandled;
        private int ordersCompleted;
        private int ordersCancelled;
        private int paymentsVerifiedCount;
        private long paymentsVerifiedAmount;
        private int reservationsHandled;
        private int reservationsApproved;
        private int reservationsCancelled;
        private int anomalyCount;

        public int getStaffId() {
            return staffId;
        }

        public void setStaffId(int staffId) {
            this.staffId = staffId;
        }

        public String getFullName() {
            return fullName;
        }

        public void setFullName(String fullName) {
            this.fullName = fullName;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public boolean isActive() {
            return active;
        }

        public void setActive(boolean active) {
            this.active = active;
        }

        public int getOrdersHandled() {
            return ordersHandled;
        }

        public void setOrdersHandled(int ordersHandled) {
            this.ordersHandled = ordersHandled;
        }

        public int getOrdersCompleted() {
            return ordersCompleted;
        }

        public void setOrdersCompleted(int ordersCompleted) {
            this.ordersCompleted = ordersCompleted;
        }

        public int getOrdersCancelled() {
            return ordersCancelled;
        }

        public void setOrdersCancelled(int ordersCancelled) {
            this.ordersCancelled = ordersCancelled;
        }

        public int getPaymentsVerifiedCount() {
            return paymentsVerifiedCount;
        }

        public void setPaymentsVerifiedCount(int paymentsVerifiedCount) {
            this.paymentsVerifiedCount = paymentsVerifiedCount;
        }

        public long getPaymentsVerifiedAmount() {
            return paymentsVerifiedAmount;
        }

        public void setPaymentsVerifiedAmount(long paymentsVerifiedAmount) {
            this.paymentsVerifiedAmount = paymentsVerifiedAmount;
        }

        public int getReservationsHandled() {
            return reservationsHandled;
        }

        public void setReservationsHandled(int reservationsHandled) {
            this.reservationsHandled = reservationsHandled;
        }

        public int getReservationsApproved() {
            return reservationsApproved;
        }

        public void setReservationsApproved(int reservationsApproved) {
            this.reservationsApproved = reservationsApproved;
        }

        public int getReservationsCancelled() {
            return reservationsCancelled;
        }

        public void setReservationsCancelled(int reservationsCancelled) {
            this.reservationsCancelled = reservationsCancelled;
        }

        public int getAnomalyCount() {
            return anomalyCount;
        }

        public void setAnomalyCount(int anomalyCount) {
            this.anomalyCount = anomalyCount;
        }
    }

    public static class OrderAuditRow {
        private int orderId;
        private String orderCode;
        private String orderType;
        private String tableCode;
        private String customerInfo;
        private long totalAmount;
        private String status;
        private String paymentStatus;
        private Integer staffId;
        private String staffName;
        private String staffUsername;
        private String paymentMethod;
        private String paymentRecordStatus;
        private String transferReference;
        private Integer verifierId;
        private String verifierName;
        private String verifierUsername;
        private Timestamp verifiedAt;
        private Timestamp createdAt;
        private Timestamp updatedAt;
        private Timestamp completedAt;
        private boolean anomaly;
        private String anomalyReason;

        public int getOrderId() {
            return orderId;
        }

        public void setOrderId(int orderId) {
            this.orderId = orderId;
        }

        public String getOrderCode() {
            return orderCode;
        }

        public void setOrderCode(String orderCode) {
            this.orderCode = orderCode;
        }

        public String getOrderType() {
            return orderType;
        }

        public void setOrderType(String orderType) {
            this.orderType = orderType;
        }

        public String getTableCode() {
            return tableCode;
        }

        public void setTableCode(String tableCode) {
            this.tableCode = tableCode;
        }

        public String getCustomerInfo() {
            return customerInfo;
        }

        public void setCustomerInfo(String customerInfo) {
            this.customerInfo = customerInfo;
        }

        public long getTotalAmount() {
            return totalAmount;
        }

        public void setTotalAmount(long totalAmount) {
            this.totalAmount = totalAmount;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getPaymentStatus() {
            return paymentStatus;
        }

        public void setPaymentStatus(String paymentStatus) {
            this.paymentStatus = paymentStatus;
        }

        public Integer getStaffId() {
            return staffId;
        }

        public void setStaffId(Integer staffId) {
            this.staffId = staffId;
        }

        public String getStaffName() {
            return staffName;
        }

        public void setStaffName(String staffName) {
            this.staffName = staffName;
        }

        public String getStaffUsername() {
            return staffUsername;
        }

        public void setStaffUsername(String staffUsername) {
            this.staffUsername = staffUsername;
        }

        public String getPaymentMethod() {
            return paymentMethod;
        }

        public void setPaymentMethod(String paymentMethod) {
            this.paymentMethod = paymentMethod;
        }

        public String getPaymentRecordStatus() {
            return paymentRecordStatus;
        }

        public void setPaymentRecordStatus(String paymentRecordStatus) {
            this.paymentRecordStatus = paymentRecordStatus;
        }

        public String getTransferReference() {
            return transferReference;
        }

        public void setTransferReference(String transferReference) {
            this.transferReference = transferReference;
        }

        public Integer getVerifierId() {
            return verifierId;
        }

        public void setVerifierId(Integer verifierId) {
            this.verifierId = verifierId;
        }

        public String getVerifierName() {
            return verifierName;
        }

        public void setVerifierName(String verifierName) {
            this.verifierName = verifierName;
        }

        public String getVerifierUsername() {
            return verifierUsername;
        }

        public void setVerifierUsername(String verifierUsername) {
            this.verifierUsername = verifierUsername;
        }

        public Timestamp getVerifiedAt() {
            return verifiedAt;
        }

        public void setVerifiedAt(Timestamp verifiedAt) {
            this.verifiedAt = verifiedAt;
        }

        public Timestamp getCreatedAt() {
            return createdAt;
        }

        public void setCreatedAt(Timestamp createdAt) {
            this.createdAt = createdAt;
        }

        public Timestamp getUpdatedAt() {
            return updatedAt;
        }

        public void setUpdatedAt(Timestamp updatedAt) {
            this.updatedAt = updatedAt;
        }

        public Timestamp getCompletedAt() {
            return completedAt;
        }

        public void setCompletedAt(Timestamp completedAt) {
            this.completedAt = completedAt;
        }

        public boolean isAnomaly() {
            return anomaly;
        }

        public void setAnomaly(boolean anomaly) {
            this.anomaly = anomaly;
        }

        public String getAnomalyReason() {
            return anomalyReason;
        }

        public void setAnomalyReason(String anomalyReason) {
            this.anomalyReason = anomalyReason;
        }
    }

    public static class ReservationAuditRow {
        private int reservationId;
        private String reservationCode;
        private Date reservationDate;
        private Time reservationTime;
        private int durationMinutes;
        private String tableCode;
        private String customerName;
        private String customerPhone;
        private boolean hasPreorder;
        private long depositRequired;
        private long depositPaid;
        private String depositStatus;
        private String status;
        private Integer handlerId;
        private String handlerName;
        private String handlerUsername;
        private Integer depositVerifierId;
        private String depositVerifierName;
        private String depositVerifierUsername;
        private Timestamp depositVerifiedAt;
        private String transferReference;
        private Timestamp createdAt;
        private Timestamp updatedAt;
        private boolean anomaly;
        private String anomalyReason;

        public int getReservationId() {
            return reservationId;
        }

        public void setReservationId(int reservationId) {
            this.reservationId = reservationId;
        }

        public String getReservationCode() {
            return reservationCode;
        }

        public void setReservationCode(String reservationCode) {
            this.reservationCode = reservationCode;
        }

        public Date getReservationDate() {
            return reservationDate;
        }

        public void setReservationDate(Date reservationDate) {
            this.reservationDate = reservationDate;
        }

        public Time getReservationTime() {
            return reservationTime;
        }

        public void setReservationTime(Time reservationTime) {
            this.reservationTime = reservationTime;
        }

        public int getDurationMinutes() {
            return durationMinutes;
        }

        public void setDurationMinutes(int durationMinutes) {
            this.durationMinutes = durationMinutes;
        }

        public String getTableCode() {
            return tableCode;
        }

        public void setTableCode(String tableCode) {
            this.tableCode = tableCode;
        }

        public String getCustomerName() {
            return customerName;
        }

        public void setCustomerName(String customerName) {
            this.customerName = customerName;
        }

        public String getCustomerPhone() {
            return customerPhone;
        }

        public void setCustomerPhone(String customerPhone) {
            this.customerPhone = customerPhone;
        }

        public boolean isHasPreorder() {
            return hasPreorder;
        }

        public void setHasPreorder(boolean hasPreorder) {
            this.hasPreorder = hasPreorder;
        }

        public long getDepositRequired() {
            return depositRequired;
        }

        public void setDepositRequired(long depositRequired) {
            this.depositRequired = depositRequired;
        }

        public long getDepositPaid() {
            return depositPaid;
        }

        public void setDepositPaid(long depositPaid) {
            this.depositPaid = depositPaid;
        }

        public String getDepositStatus() {
            return depositStatus;
        }

        public void setDepositStatus(String depositStatus) {
            this.depositStatus = depositStatus;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public Integer getHandlerId() {
            return handlerId;
        }

        public void setHandlerId(Integer handlerId) {
            this.handlerId = handlerId;
        }

        public String getHandlerName() {
            return handlerName;
        }

        public void setHandlerName(String handlerName) {
            this.handlerName = handlerName;
        }

        public String getHandlerUsername() {
            return handlerUsername;
        }

        public void setHandlerUsername(String handlerUsername) {
            this.handlerUsername = handlerUsername;
        }

        public Integer getDepositVerifierId() {
            return depositVerifierId;
        }

        public void setDepositVerifierId(Integer depositVerifierId) {
            this.depositVerifierId = depositVerifierId;
        }

        public String getDepositVerifierName() {
            return depositVerifierName;
        }

        public void setDepositVerifierName(String depositVerifierName) {
            this.depositVerifierName = depositVerifierName;
        }

        public String getDepositVerifierUsername() {
            return depositVerifierUsername;
        }

        public void setDepositVerifierUsername(String depositVerifierUsername) {
            this.depositVerifierUsername = depositVerifierUsername;
        }

        public Timestamp getDepositVerifiedAt() {
            return depositVerifiedAt;
        }

        public void setDepositVerifiedAt(Timestamp depositVerifiedAt) {
            this.depositVerifiedAt = depositVerifiedAt;
        }

        public String getTransferReference() {
            return transferReference;
        }

        public void setTransferReference(String transferReference) {
            this.transferReference = transferReference;
        }

        public Timestamp getCreatedAt() {
            return createdAt;
        }

        public void setCreatedAt(Timestamp createdAt) {
            this.createdAt = createdAt;
        }

        public Timestamp getUpdatedAt() {
            return updatedAt;
        }

        public void setUpdatedAt(Timestamp updatedAt) {
            this.updatedAt = updatedAt;
        }

        public boolean isAnomaly() {
            return anomaly;
        }

        public void setAnomaly(boolean anomaly) {
            this.anomaly = anomaly;
        }

        public String getAnomalyReason() {
            return anomalyReason;
        }

        public void setAnomalyReason(String anomalyReason) {
            this.anomalyReason = anomalyReason;
        }
    }

    public List<StaffAuditSummary> getStaffAuditSummaries(LocalDate fromDate, LocalDate toDate) throws SQLException {
        Date sqlFrom = Date.valueOf(fromDate);
        Date sqlTo = Date.valueOf(toDate);

        String sql = "SELECT u.id, u.full_name, u.username, u.role, u.is_active, "
                + "(SELECT COUNT(*) FROM orders o WHERE o.staff_id = u.id "
                + "  AND o.created_at >= ? AND o.created_at < DATE_ADD(?, INTERVAL 1 DAY)) AS orders_handled, "
                + "(SELECT COUNT(*) FROM orders o WHERE o.staff_id = u.id AND o.status = 'COMPLETED' "
                + "  AND o.created_at >= ? AND o.created_at < DATE_ADD(?, INTERVAL 1 DAY)) AS orders_completed, "
                + "(SELECT COUNT(*) FROM orders o WHERE o.staff_id = u.id AND o.status = 'CANCELLED' "
                + "  AND o.created_at >= ? AND o.created_at < DATE_ADD(?, INTERVAL 1 DAY)) AS orders_cancelled, "
                + "(SELECT COUNT(*) FROM payments p WHERE p.verified_by = u.id AND p.status = 'VERIFIED' "
                + "  AND COALESCE(p.verified_at, p.paid_at) >= ? AND COALESCE(p.verified_at, p.paid_at) < DATE_ADD(?, INTERVAL 1 DAY)) AS pay_count, "
                + "(SELECT COALESCE(SUM(p.amount), 0) FROM payments p WHERE p.verified_by = u.id AND p.status = 'VERIFIED' "
                + "  AND COALESCE(p.verified_at, p.paid_at) >= ? AND COALESCE(p.verified_at, p.paid_at) < DATE_ADD(?, INTERVAL 1 DAY)) AS pay_amount, "
                + "(SELECT COUNT(*) FROM reservations r WHERE r.handled_by = u.id "
                + "  AND r.created_at >= ? AND r.created_at < DATE_ADD(?, INTERVAL 1 DAY)) AS res_handled, "
                + "(SELECT COUNT(*) FROM reservations r WHERE r.handled_by = u.id AND r.status IN ('CONFIRMED','CHECKED_IN','COMPLETED') "
                + "  AND r.created_at >= ? AND r.created_at < DATE_ADD(?, INTERVAL 1 DAY)) AS res_approved, "
                + "(SELECT COUNT(*) FROM reservations r WHERE r.handled_by = u.id AND r.status IN ('CANCELLED','NO_SHOW') "
                + "  AND r.created_at >= ? AND r.created_at < DATE_ADD(?, INTERVAL 1 DAY)) AS res_cancelled, "
                + "(SELECT COUNT(*) FROM orders o WHERE o.staff_id = u.id "
                + "  AND o.created_at >= ? AND o.created_at < DATE_ADD(?, INTERVAL 1 DAY) "
                + "  AND o.status = 'COMPLETED' "
                + "  AND (o.payment_status <> 'PAID' OR (o.total_amount > 0 AND NOT EXISTS ("
                + "      SELECT 1 FROM payments px WHERE px.order_id = o.id AND px.status = 'VERIFIED')))) AS anomaly_orders "
                + "FROM users u "
                + "WHERE u.role IN ('STAFF', 'ADMIN') "
                + "ORDER BY FIELD(u.role, 'STAFF', 'ADMIN'), u.full_name ASC";

        List<StaffAuditSummary> list = new ArrayList<>();
        try (Connection conn = DBContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            for (int i = 0; i < 9; i++) {
                ps.setDate(idx++, sqlFrom);
                ps.setDate(idx++, sqlTo);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    StaffAuditSummary s = new StaffAuditSummary();
                    s.setStaffId(rs.getInt("id"));
                    s.setFullName(rs.getString("full_name"));
                    s.setUsername(rs.getString("username"));
                    s.setRole(rs.getString("role"));
                    s.setActive(rs.getBoolean("is_active"));
                    s.setOrdersHandled(rs.getInt("orders_handled"));
                    s.setOrdersCompleted(rs.getInt("orders_completed"));
                    s.setOrdersCancelled(rs.getInt("orders_cancelled"));
                    s.setPaymentsVerifiedCount(rs.getInt("pay_count"));
                    s.setPaymentsVerifiedAmount(rs.getLong("pay_amount"));
                    s.setReservationsHandled(rs.getInt("res_handled"));
                    s.setReservationsApproved(rs.getInt("res_approved"));
                    s.setReservationsCancelled(rs.getInt("res_cancelled"));
                    s.setAnomalyCount(rs.getInt("anomaly_orders"));
                    list.add(s);
                }
            }
        }
        return list;
    }

    public List<OrderAuditRow> getOrderAuditRows(LocalDate fromDate, LocalDate toDate, Integer staffId,
            String orderType, boolean anomaliesOnly) throws SQLException {
        Date sqlFrom = Date.valueOf(fromDate);
        Date sqlTo = Date.valueOf(toDate);

        StringBuilder sql = new StringBuilder(
                "SELECT o.id, o.order_code, o.order_type, t.table_code, "
                        + "COALESCE(NULLIF(o.receiver_name, ''), cu.full_name, 'Khách tại bàn') AS cust_name, "
                        + "COALESCE(NULLIF(o.receiver_phone, ''), cu.phone, '') AS cust_phone, "
                        + "o.total_amount, o.status, o.payment_status, "
                        + "o.staff_id, su.full_name AS staff_name, su.username AS staff_username, "
                        + "p.payment_method, p.status AS payment_record_status, p.transfer_reference, "
                        + "p.verified_by, vu.full_name AS verifier_name, vu.username AS verifier_username, p.verified_at, "
                        + "o.created_at, o.updated_at, o.completed_at "
                        + "FROM orders o "
                        + "LEFT JOIN restaurant_tables t ON o.table_id = t.id "
                        + "LEFT JOIN users su ON o.staff_id = su.id "
                        + "LEFT JOIN users cu ON o.user_id = cu.id "
                        + "LEFT JOIN payments p ON p.id = ("
                        + "  SELECT p2.id FROM payments p2 WHERE p2.order_id = o.id "
                        + "  AND p2.payment_purpose = 'ORDER_SETTLEMENT' "
                        + "  ORDER BY p2.paid_at DESC, p2.id DESC LIMIT 1"
                        + ") "
                        + "LEFT JOIN users vu ON p.verified_by = vu.id "
                        + "WHERE o.created_at >= ? AND o.created_at < DATE_ADD(?, INTERVAL 1 DAY)");

        List<Object> params = new ArrayList<>();
        params.add(sqlFrom);
        params.add(sqlTo);

        if (staffId != null) {
            sql.append(" AND (o.staff_id = ? OR p.verified_by = ?)");
            params.add(staffId);
            params.add(staffId);
        }
        if (orderType != null && !orderType.trim().isEmpty()) {
            sql.append(" AND o.order_type = ?");
            params.add(orderType.trim().toUpperCase());
        }
        sql.append(" ORDER BY o.created_at DESC, o.id DESC LIMIT 200");

        List<OrderAuditRow> list = new ArrayList<>();
        try (Connection conn = DBContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderAuditRow row = new OrderAuditRow();
                    row.setOrderId(rs.getInt("id"));
                    row.setOrderCode(rs.getString("order_code"));
                    row.setOrderType(rs.getString("order_type"));
                    row.setTableCode(rs.getString("table_code"));
                    String cName = rs.getString("cust_name");
                    String cPhone = rs.getString("cust_phone");
                    row.setCustomerInfo((cPhone != null && !cPhone.isEmpty()) ? (cName + " — " + cPhone) : cName);
                    row.setTotalAmount(rs.getLong("total_amount"));
                    row.setStatus(rs.getString("status"));
                    row.setPaymentStatus(rs.getString("payment_status"));

                    int sId = rs.getInt("staff_id");
                    row.setStaffId(rs.wasNull() ? null : sId);
                    row.setStaffName(rs.getString("staff_name"));
                    row.setStaffUsername(rs.getString("staff_username"));

                    row.setPaymentMethod(rs.getString("payment_method"));
                    row.setPaymentRecordStatus(rs.getString("payment_record_status"));
                    row.setTransferReference(rs.getString("transfer_reference"));

                    int vId = rs.getInt("verified_by");
                    row.setVerifierId(rs.wasNull() ? null : vId);
                    row.setVerifierName(rs.getString("verifier_name"));
                    row.setVerifierUsername(rs.getString("verifier_username"));
                    row.setVerifiedAt(rs.getTimestamp("verified_at"));
                    row.setCreatedAt(rs.getTimestamp("created_at"));
                    row.setUpdatedAt(rs.getTimestamp("updated_at"));
                    row.setCompletedAt(rs.getTimestamp("completed_at"));

                    evaluateOrderAnomaly(row);
                    if (!anomaliesOnly || row.isAnomaly()) {
                        list.add(row);
                    }
                }
            }
        }
        return list;
    }

    private void evaluateOrderAnomaly(OrderAuditRow row) {
        if ("COMPLETED".equals(row.getStatus()) && !"PAID".equals(row.getPaymentStatus())) {
            row.setAnomaly(true);
            row.setAnomalyReason("Đơn đã hoàn thành nhưng chưa thanh toán đủ");
        } else if ("COMPLETED".equals(row.getStatus()) && row.getTotalAmount() > 0
                && !"VERIFIED".equals(row.getPaymentRecordStatus())) {
            row.setAnomaly(true);
            row.setAnomalyReason("Đơn đã hoàn thành nhưng chưa có giao dịch xác nhận thu tiền");
        } else if ("COMPLETED".equals(row.getStatus()) && row.getStaffId() == null && row.getVerifierId() == null) {
            row.setAnomaly(true);
            row.setAnomalyReason("Đơn hoàn thành nhưng thiếu tên nhân viên xác nhận");
        } else if ("PAID".equals(row.getPaymentStatus()) && row.getTotalAmount() > 0 && row.getVerifierId() == null) {
            row.setAnomaly(true);
            row.setAnomalyReason("Đã đánh dấu thanh toán nhưng chưa có nhân viên đối soát");
        }
    }

    public List<ReservationAuditRow> getReservationAuditRows(LocalDate fromDate, LocalDate toDate,
            Integer staffId, boolean anomaliesOnly) throws SQLException {
        Date sqlFrom = Date.valueOf(fromDate);
        Date sqlTo = Date.valueOf(toDate);

        StringBuilder sql = new StringBuilder(
                "SELECT r.id, r.reservation_code, r.reservation_date, r.reservation_time, r.duration_minutes, "
                        + "t.table_code, r.customer_name, r.customer_phone, "
                        + "r.has_preorder, r.deposit_required, r.deposit_paid, r.deposit_status, r.status, "
                        + "r.handled_by, hu.full_name AS handler_name, hu.username AS handler_username, "
                        + "p.verified_by, vu.full_name AS verifier_name, vu.username AS verifier_username, "
                        + "p.verified_at, p.transfer_reference, r.created_at, r.updated_at "
                        + "FROM reservations r "
                        + "LEFT JOIN restaurant_tables t ON r.table_id = t.id "
                        + "LEFT JOIN users hu ON r.handled_by = hu.id "
                        + "LEFT JOIN payments p ON p.id = ("
                        + "  SELECT p2.id FROM payments p2 WHERE p2.reservation_id = r.id "
                        + "  AND p2.payment_purpose = 'DEPOSIT' "
                        + "  ORDER BY p2.paid_at DESC, p2.id DESC LIMIT 1"
                        + ") "
                        + "LEFT JOIN users vu ON p.verified_by = vu.id "
                        + "WHERE (r.reservation_date BETWEEN ? AND ? "
                        + "  OR (r.created_at >= ? AND r.created_at < DATE_ADD(?, INTERVAL 1 DAY)))");

        List<Object> params = new ArrayList<>();
        params.add(sqlFrom);
        params.add(sqlTo);
        params.add(sqlFrom);
        params.add(sqlTo);

        if (staffId != null) {
            sql.append(" AND (r.handled_by = ? OR p.verified_by = ?)");
            params.add(staffId);
            params.add(staffId);
        }
        sql.append(" ORDER BY r.created_at DESC, r.id DESC LIMIT 200");

        List<ReservationAuditRow> list = new ArrayList<>();
        try (Connection conn = DBContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReservationAuditRow row = new ReservationAuditRow();
                    row.setReservationId(rs.getInt("id"));
                    row.setReservationCode(rs.getString("reservation_code"));
                    row.setReservationDate(rs.getDate("reservation_date"));
                    row.setReservationTime(rs.getTime("reservation_time"));
                    row.setDurationMinutes(rs.getInt("duration_minutes"));
                    row.setTableCode(rs.getString("table_code"));
                    row.setCustomerName(rs.getString("customer_name"));
                    row.setCustomerPhone(rs.getString("customer_phone"));
                    row.setHasPreorder(rs.getBoolean("has_preorder"));
                    row.setDepositRequired(rs.getLong("deposit_required"));
                    row.setDepositPaid(rs.getLong("deposit_paid"));
                    row.setDepositStatus(rs.getString("deposit_status"));
                    row.setStatus(rs.getString("status"));

                    int hId = rs.getInt("handled_by");
                    row.setHandlerId(rs.wasNull() ? null : hId);
                    row.setHandlerName(rs.getString("handler_name"));
                    row.setHandlerUsername(rs.getString("handler_username"));

                    int vId = rs.getInt("verified_by");
                    row.setDepositVerifierId(rs.wasNull() ? null : vId);
                    row.setDepositVerifierName(rs.getString("verifier_name"));
                    row.setDepositVerifierUsername(rs.getString("verifier_username"));
                    row.setDepositVerifiedAt(rs.getTimestamp("verified_at"));
                    row.setTransferReference(rs.getString("transfer_reference"));
                    row.setCreatedAt(rs.getTimestamp("created_at"));
                    row.setUpdatedAt(rs.getTimestamp("updated_at"));

                    evaluateReservationAnomaly(row);
                    if (!anomaliesOnly || row.isAnomaly()) {
                        list.add(row);
                    }
                }
            }
        }
        return list;
    }

    private void evaluateReservationAnomaly(ReservationAuditRow row) {
        boolean activeApproved = "CONFIRMED".equals(row.getStatus())
                || "CHECKED_IN".equals(row.getStatus())
                || "COMPLETED".equals(row.getStatus());
        if (row.isHasPreorder() && activeApproved && !"PAID".equals(row.getDepositStatus())) {
            row.setAnomaly(true);
            row.setAnomalyReason("Đặt món trước đã duyệt nhưng chưa xác nhận tiền cọc");
        } else if ("PAID".equals(row.getDepositStatus()) && row.getDepositRequired() > 0
                && row.getDepositVerifierId() == null) {
            row.setAnomaly(true);
            row.setAnomalyReason("Đã nhận cọc nhưng chưa ghi nhận nhân viên đối soát");
        } else if (activeApproved && row.getHandlerId() == null) {
            row.setAnomaly(true);
            row.setAnomalyReason("Phiếu đã duyệt nhưng chưa ghi nhận nhân viên phê duyệt");
        }
    }
}
