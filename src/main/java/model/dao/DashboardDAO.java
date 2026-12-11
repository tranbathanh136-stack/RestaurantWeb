package model.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import util.DBContext;

/**
 * Truy vấn thống kê doanh thu, đặt bàn, tỷ trọng kênh & top món bán chạy (FR-25).
 */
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

        // Lưu ý BR: Tổng doanh thu = SUM(subtotal + shipping_fee) của đơn COMPLETED & PAID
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

        // Fill đủ các ngày liên tục nếu khoảng lọc <= 366 ngày để biểu đồ Chart.js mượt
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
}
