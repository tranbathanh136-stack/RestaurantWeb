package model.bo;

import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import model.bean.CartItem;
import model.bean.Category;
import model.bean.MenuItem;
import model.bean.Order;
import model.bean.OrderItem;
import model.bean.Payment;
import model.bean.Reservation;
import model.bean.ReservationItem;
import model.bean.RestaurantTable;
import model.bean.User;
import model.dao.OrderDAO;
import model.dao.PaymentDAO;
import model.dao.TableDAO;
import util.AppConstants;
import util.DBContext;

public class OrderBO {

    private static final DateTimeFormatter CODE_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final OrderDAO orderDAO = new OrderDAO();
    private final TableDAO tableDAO = new TableDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();

    public Order createOnlineOrder(User user, String orderType, String receiverName, String receiverPhone,
            String deliveryAddress, Timestamp pickupTime, String orderNote,
            String paymentMethod, List<CartItem> cartItems) throws SQLException {
        if (user == null) {
            throw new IllegalArgumentException("Vui lòng đăng nhập để đặt món.");
        }
        if (!"DELIVERY".equals(orderType) && !"TAKEAWAY".equals(orderType)) {
            throw new IllegalArgumentException("Loại đơn hàng phải là Giao hàng (DELIVERY) hoặc Mang về (TAKEAWAY).");
        }
        if (!"COD".equals(paymentMethod) && !"BANK_TRANSFER".equals(paymentMethod)) {
            throw new IllegalArgumentException("Phương thức thanh toán phải là COD hoặc chuyển khoản (BANK_TRANSFER).");
        }
        if (cartItems == null || cartItems.isEmpty()) {
            throw new IllegalArgumentException("Giỏ hàng đang trống, không thể đặt đơn.");
        }

        String cleanName = trimToNull(receiverName);
        String cleanPhone = trimToNull(receiverPhone);
        String cleanAddress = trimToNull(deliveryAddress);
        if (cleanName == null || cleanPhone == null) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ họ tên và số điện thoại người nhận.");
        }
        if ("DELIVERY".equals(orderType) && cleanAddress == null) {
            throw new IllegalArgumentException("Vui lòng nhập địa chỉ giao hàng.");
        }

        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Map<String, String> settings = orderDAO.findSettingsMap(conn);
            long baseShipFee = parseLongSetting(settings, AppConstants.SETTING_SHIPPING_FEE,
                    AppConstants.DEFAULT_SHIPPING_FEE);
            long freeShipThreshold = parseLongSetting(settings, AppConstants.SETTING_FREE_SHIPPING_THRESHOLD,
                    AppConstants.DEFAULT_FREE_SHIPPING_THRESHOLD);

            List<OrderItem> verifiedItems = new ArrayList<>();
            long subtotal = 0L;
            for (CartItem ci : cartItems) {
                if (ci == null || ci.getQuantity() <= 0) {
                    continue;
                }
                MenuItem fresh = orderDAO.findMenuItemById(conn, ci.getMenuItemId());
                if (fresh == null || !fresh.isAvailable() || fresh.isDeleted()) {
                    throw new IllegalArgumentException("Món \"" + ci.getItemName() + "\" hiện đã tạm hết hàng.");
                }
                boolean isLarge = isLargeSelection(ci.getItemName()) && supportsSizeOption(fresh);
                long unitPrice = resolveUnitPrice(fresh, isLarge);
                String displayName = resolveDisplayName(fresh, isLarge);
                OrderItem oi = new OrderItem();
                oi.setMenuItemId(fresh.getId());
                oi.setItemName(displayName);
                oi.setUnitPrice(unitPrice);
                oi.setQuantity(ci.getQuantity());
                oi.setItemNote(trimToNull(ci.getItemNote()));
                oi.setItemStatus("PENDING");
                oi.setLineTotal(unitPrice * ci.getQuantity());
                verifiedItems.add(oi);
                subtotal += oi.getLineTotal();
            }

            if (verifiedItems.isEmpty()) {
                throw new IllegalArgumentException("Giỏ hàng không có món hợp lệ.");
            }

            long shippingFee = ("DELIVERY".equals(orderType) && subtotal < freeShipThreshold) ? baseShipFee : 0L;
            long totalAmount = subtotal + shippingFee;

            Order order = new Order();
            order.setOrderCode(generateCode("ORD"));
            order.setOrderType(orderType);
            order.setUserId(user.getId());
            order.setReceiverName(cleanName);
            order.setReceiverPhone(cleanPhone);
            order.setDeliveryAddress("DELIVERY".equals(orderType) ? cleanAddress : null);
            order.setPickupTime("TAKEAWAY".equals(orderType) ? pickupTime : null);
            order.setOrderNote(trimToNull(orderNote));
            order.setSubtotal(subtotal);
            order.setShippingFee(shippingFee);
            order.setDepositDeducted(0L);
            order.setTotalAmount(totalAmount);
            order.setStatus("PENDING");
            order.setPaymentStatus("UNPAID");

            int orderId = orderDAO.insert(conn, order);
            for (OrderItem oi : verifiedItems) {
                oi.setOrderId(orderId);
                orderDAO.insertItem(conn, oi);
            }
            Payment payment = new Payment();
            payment.setPaymentCode(generateCode("PAY"));
            payment.setPaymentPurpose("ORDER_SETTLEMENT");
            payment.setOrderId(orderId);
            payment.setPaymentMethod(paymentMethod);
            payment.setAmount(totalAmount);
            payment.setStatus("PENDING");
            paymentDAO.insert(conn, payment);

            conn.commit();
            return order;
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public void submitOnlinePaymentProof(int orderId, int userId, String transferReference) throws SQLException {
        String cleanRef = trimToNull(transferReference);
        if (cleanRef == null) {
            throw new IllegalArgumentException("Vui lòng nhập mã giao dịch chuyển khoản.");
        }

        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Order order = orderDAO.findById(conn, orderId);
            if (order == null || order.getUserId() == null || order.getUserId() != userId) {
                throw new IllegalArgumentException("Không tìm thấy đơn hàng của bạn.");
            }
            if ("PAID".equals(order.getPaymentStatus())) {
                throw new IllegalArgumentException("Đơn hàng này đã được xác nhận thanh toán.");
            }
            if ("CANCELLED".equals(order.getStatus())) {
                throw new IllegalArgumentException("Đơn hàng đã bị hủy.");
            }

            List<Payment> payments = paymentDAO.findByOrderId(conn, orderId);
            Payment target = null;
            for (Payment p : payments) {
                if ("ORDER_SETTLEMENT".equals(p.getPaymentPurpose()) && "BANK_TRANSFER".equals(p.getPaymentMethod())) {
                    target = p;
                    break;
                }
            }
            if (target != null) {
                paymentDAO.updateTransferReference(conn, target.getId(), cleanRef);
            } else {
                Payment p = new Payment();
                p.setPaymentCode(generateCode("PAY"));
                p.setPaymentPurpose("ORDER_SETTLEMENT");
                p.setOrderId(orderId);
                p.setPaymentMethod("BANK_TRANSFER");
                p.setAmount(order.getTotalAmount());
                p.setTransferReference(cleanRef);
                p.setStatus("PENDING");
                paymentDAO.insert(conn, p);
            }

            conn.commit();
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public void cancelOnlineOrderByUser(int orderId, int userId) throws SQLException {
        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Order order = orderDAO.findById(conn, orderId);
            if (order == null || order.getUserId() == null || order.getUserId() != userId) {
                throw new IllegalArgumentException("Không tìm thấy đơn hàng của bạn.");
            }
            if ("DINE_IN".equals(order.getOrderType())) {
                throw new IllegalArgumentException("Không thể tự hủy đơn ăn tại bàn.");
            }
            if (!"PENDING".equals(order.getStatus())) {
                throw new IllegalArgumentException("Chỉ được hủy đơn hàng khi đang ở trạng thái chờ duyệt (PENDING).");
            }

            orderDAO.updateStatusAndPayment(conn, orderId, "CANCELLED", order.getPaymentStatus(), null, false);
            conn.commit();
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public void verifyReservationDeposit(int reservationId, int staffId) throws SQLException {
        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Reservation res = orderDAO.findReservationById(conn, reservationId);
            if (res == null) {
                throw new IllegalArgumentException("Không tìm thấy phiếu đặt bàn.");
            }
            if (!res.isHasPreorder() || res.getDepositRequired() <= 0) {
                throw new IllegalArgumentException("Phiếu đặt bàn này không yêu cầu đặt cọc.");
            }
            if ("PAID".equals(res.getDepositStatus())) {
                conn.commit();
                return;
            }

            List<Payment> payments = paymentDAO.findByReservationId(conn, reservationId);
            boolean verified = false;
            for (Payment p : payments) {
                if ("DEPOSIT".equals(p.getPaymentPurpose()) && "PENDING".equals(p.getStatus())) {
                    paymentDAO.verifyPayment(conn, p.getId(), staffId, "VERIFIED");
                    verified = true;
                    break;
                }
            }
            if (!verified) {
                Payment p = new Payment();
                p.setPaymentCode(generateCode("PAY"));
                p.setPaymentPurpose("DEPOSIT");
                p.setReservationId(reservationId);
                p.setPaymentMethod("BANK_TRANSFER");
                p.setAmount(res.getDepositRequired());
                p.setStatus("VERIFIED");
                p.setVerifiedBy(staffId);
                p.setVerifiedAt(new Timestamp(System.currentTimeMillis()));
                paymentDAO.insert(conn, p);
            }

            orderDAO.markReservationDepositPaid(conn, reservationId, res.getDepositRequired(), staffId);
            conn.commit();
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public void approveAndAssignTable(int reservationId, int tableId, int staffId) throws SQLException {
        approveAndAssignTable(reservationId, tableId, staffId, null);
    }

    public void approveAndAssignTable(int reservationId, int tableId, int staffId, String staffResponse)
            throws SQLException {
        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Reservation res = orderDAO.findReservationById(conn, reservationId);
            if (res == null) {
                throw new IllegalArgumentException("Không tìm thấy phiếu đặt bàn.");
            }
            if (!"PENDING".equals(res.getStatus())) {
                throw new IllegalArgumentException("Chỉ có thể duyệt phiếu đặt bàn đang ở trạng thái Chờ duyệt.");
            }
            if (res.isHasPreorder() && !"PAID".equals(res.getDepositStatus())) {
                throw new IllegalArgumentException("Cần xác nhận đã nhận tiền cọc 30% trước khi duyệt & gán bàn.");
            }

            RestaurantTable table = tableDAO.findById(conn, tableId);
            if (table == null || !table.isActive() || "MAINTENANCE".equals(table.getStatus())) {
                throw new IllegalArgumentException("Bàn được chọn không khả dụng hoặc đang bảo trì.");
            }
            if (table.getCapacity() < res.getGuestCount()) {
                throw new IllegalArgumentException("Sức chứa bàn (" + table.getCapacity()
                        + " chỗ) nhỏ hơn số lượng khách (" + res.getGuestCount() + " khách).");
            }

            boolean isToday = res.getReservationDate() != null
                    && res.getReservationDate().toLocalDate().equals(LocalDate.now());
            if (isToday && "OCCUPIED".equals(table.getStatus()) && res.getReservationTime() != null) {
                long diffSec = Math.abs(res.getReservationTime().toLocalTime().toSecondOfDay()
                        - java.time.LocalTime.now().toSecondOfDay());
                if (diffSec < 7200) {
                    throw new IllegalArgumentException("Bàn " + table.getTableCode()
                            + " hiện đang có khách ngồi trong khung giờ này. Vui lòng chọn bàn khác.");
                }
            }

            boolean conflict = orderDAO.isTableConflictForReservation(
                    conn, tableId, res.getReservationDate(), res.getReservationTime(),
                    res.getDurationMinutes(), res.getId());
            if (conflict) {
                throw new IllegalArgumentException("Bàn " + table.getTableCode()
                        + " đã có khách khác đặt trùng khung giờ " + res.getDurationMinutes() + " phút.");
            }

            orderDAO.approveAndAssignTable(conn, reservationId, tableId, staffId);
            if (isToday && "AVAILABLE".equals(table.getStatus())) {
                tableDAO.updateStatus(conn, tableId, "RESERVED");
            }
            String cleanResp = trimToNull(staffResponse);
            if (cleanResp != null) {
                String staffLabel = orderDAO.findUserDisplayLabelById(conn, staffId);
                orderDAO.updateReservationNote(conn, reservationId,
                        appendFeedbackText(res.getNote(), cleanResp, staffLabel), staffId);
            }
            conn.commit();
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public void updateReservationStatusByStaff(int reservationId, String newStatus, int staffId) throws SQLException {
        updateReservationStatusByStaff(reservationId, newStatus, staffId, null);
    }

    public void updateReservationStatusByStaff(int reservationId, String newStatus, int staffId, String staffResponse)
            throws SQLException {
        if (!"CANCELLED".equals(newStatus) && !"NO_SHOW".equals(newStatus)) {
            throw new IllegalArgumentException("Trạng thái cập nhật không hợp lệ.");
        }
        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);
            Reservation res = orderDAO.findReservationById(conn, reservationId);
            if (res == null) {
                throw new IllegalArgumentException("Không tìm thấy phiếu đặt bàn.");
            }
            if ("CHECKED_IN".equals(res.getStatus()) || "COMPLETED".equals(res.getStatus())) {
                throw new IllegalArgumentException("Không thể hủy hoặc đánh dấu không đến với phiếu đã nhận bàn / hoàn tất.");
            }
            orderDAO.updateReservationStatus(conn, reservationId, newStatus, staffId);
            if (res.getTableId() != null) {
                RestaurantTable assignedTable = tableDAO.findById(conn, res.getTableId());
                if (assignedTable != null && "RESERVED".equals(assignedTable.getStatus())
                        && !orderDAO.hasOtherConfirmedReservationToday(conn, res.getTableId(), reservationId)) {
                    tableDAO.updateStatus(conn, res.getTableId(), "AVAILABLE");
                }
            }
            String cleanResp = trimToNull(staffResponse);
            if (cleanResp != null) {
                String staffLabel = orderDAO.findUserDisplayLabelById(conn, staffId);
                orderDAO.updateReservationNote(conn, reservationId,
                        appendFeedbackText(res.getNote(), cleanResp, staffLabel), staffId);
            }
            conn.commit();
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public void addReservationFeedback(int reservationId, String feedback, int staffId) throws SQLException {
        String cleanFeedback = trimToNull(feedback);
        if (cleanFeedback == null) {
            throw new IllegalArgumentException("Vui lòng nhập nội dung phản hồi gửi tới khách hàng.");
        }
        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);
            Reservation res = orderDAO.findReservationById(conn, reservationId);
            if (res == null) {
                throw new IllegalArgumentException("Không tìm thấy phiếu đặt bàn.");
            }
            String staffLabel = orderDAO.findUserDisplayLabelById(conn, staffId);
            orderDAO.updateReservationNote(conn, reservationId,
                    appendFeedbackText(res.getNote(), cleanFeedback, staffLabel), staffId);
            conn.commit();
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public void addOrderFeedback(int orderId, String feedback, int staffId) throws SQLException {
        String cleanFeedback = trimToNull(feedback);
        if (cleanFeedback == null) {
            throw new IllegalArgumentException("Vui lòng nhập nội dung phản hồi gửi tới khách hàng.");
        }
        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);
            Order order = orderDAO.findById(conn, orderId);
            if (order == null) {
                throw new IllegalArgumentException("Không tìm thấy đơn hàng.");
            }
            String staffLabel = orderDAO.findUserDisplayLabelById(conn, staffId);
            orderDAO.updateOrderNote(conn, orderId,
                    appendFeedbackText(order.getOrderNote(), cleanFeedback, staffLabel), staffId);
            conn.commit();
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    private String appendFeedbackText(String existingNote, String feedback, String staffLabel) {
        String ts = java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"));
        String actor = (staffLabel != null && !staffLabel.isEmpty()) ? (" - " + staffLabel) : "";
        String entry = "[Phản hồi nhà hàng" + actor + " " + ts + "]: " + feedback;
        if (existingNote == null || existingNote.trim().isEmpty()) {
            return entry;
        }
        return existingNote.trim() + "\n" + entry;
    }

    public Order checkInReservation(int reservationId, int staffId) throws SQLException {
        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Reservation res = orderDAO.findReservationById(conn, reservationId);
            if (res == null) {
                throw new IllegalArgumentException("Không tìm thấy phiếu đặt bàn.");
            }
            if (!"CONFIRMED".equals(res.getStatus())) {
                throw new IllegalArgumentException("Chỉ có thể Check-in phiếu đặt bàn đã duyệt (CONFIRMED).");
            }
            if (res.getTableId() == null) {
                throw new IllegalArgumentException("Phiếu đặt bàn chưa được gán bàn.");
            }

            RestaurantTable table = tableDAO.findById(conn, res.getTableId());
            if (table == null || !table.isActive() || "MAINTENANCE".equals(table.getStatus())) {
                throw new IllegalArgumentException("Bàn được gán hiện không khả dụng.");
            }
            if ("OCCUPIED".equals(table.getStatus())) {
                throw new IllegalArgumentException("Bàn " + table.getTableCode() + " hiện vẫn đang có khách phục vụ.");
            }

            orderDAO.updateReservationStatus(conn, reservationId, "CHECKED_IN", staffId);
            tableDAO.updateStatus(conn, table.getId(), "OCCUPIED");

            List<ReservationItem> resItems = orderDAO.findReservationItems(conn, reservationId);
            long subtotal = 0L;
            for (ReservationItem ri : resItems) {
                subtotal += ri.getLineTotal();
            }
            long depositDeducted = res.getDepositPaid();
            long totalAmount = Math.max(0L, subtotal - depositDeducted);
            String paymentStatus = depositDeducted > 0 ? "PARTIAL" : "UNPAID";

            Order order = new Order();
            order.setOrderCode(generateCode("ORD"));
            order.setOrderType("DINE_IN");
            order.setUserId(res.getUserId());
            order.setStaffId(staffId);
            order.setTableId(table.getId());
            order.setTableCode(table.getTableCode());
            order.setReservationId(res.getId());
            order.setOrderNote(res.getNote());
            order.setSubtotal(subtotal);
            order.setShippingFee(0L);
            order.setDepositDeducted(depositDeducted);
            order.setTotalAmount(totalAmount);
            order.setStatus("OPEN");
            order.setPaymentStatus(paymentStatus);

            int orderId = orderDAO.insert(conn, order);
            for (ReservationItem ri : resItems) {
                OrderItem oi = new OrderItem();
                oi.setOrderId(orderId);
                oi.setMenuItemId(ri.getMenuItemId());
                oi.setItemName(ri.getItemName());
                oi.setUnitPrice(ri.getUnitPrice());
                oi.setQuantity(ri.getQuantity());
                oi.setItemNote(ri.getItemNote());
                oi.setItemStatus("PENDING");
                oi.setLineTotal(ri.getLineTotal());
                orderDAO.insertItem(conn, oi);
            }

            conn.commit();
            return order;
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public Order openWalkInTable(int tableId, int staffId) throws SQLException {
        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            RestaurantTable table = tableDAO.findById(conn, tableId);
            if (table == null || !table.isActive()) {
                throw new IllegalArgumentException("Không tìm thấy bàn ăn.");
            }
            if ("MAINTENANCE".equals(table.getStatus())) {
                throw new IllegalArgumentException("Bàn " + table.getTableCode() + " đang bảo trì.");
            }

            Order existing = orderDAO.findOpenOrderByTableId(conn, tableId);
            if (existing != null) {
                conn.commit();
                return existing;
            }

            tableDAO.updateStatus(conn, tableId, "OCCUPIED");

            Order order = new Order();
            order.setOrderCode(generateCode("ORD"));
            order.setOrderType("DINE_IN");
            order.setStaffId(staffId);
            order.setTableId(tableId);
            order.setTableCode(table.getTableCode());
            order.setSubtotal(0L);
            order.setShippingFee(0L);
            order.setDepositDeducted(0L);
            order.setTotalAmount(0L);
            order.setStatus("OPEN");
            order.setPaymentStatus("UNPAID");

            orderDAO.insert(conn, order);
            conn.commit();
            return order;
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public Order addPosItem(int orderId, int menuItemId, int quantity, String itemNote) throws SQLException {
        return addPosItem(orderId, menuItemId, quantity, itemNote, null);
    }

    public Order addPosItem(int orderId, int menuItemId, int quantity, String itemNote, String sizeOption)
            throws SQLException {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
        }

        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Order order = requireOpenDineInOrder(conn, orderId);
            MenuItem fresh = orderDAO.findMenuItemById(conn, menuItemId);
            if (fresh == null || !fresh.isAvailable() || fresh.isDeleted()) {
                throw new IllegalArgumentException("Món ăn không tồn tại hoặc tạm hết hàng.");
            }

            boolean isLarge = isLargeSelection(sizeOption) && supportsSizeOption(fresh);
            long unitPrice = resolveUnitPrice(fresh, isLarge);
            String displayName = resolveDisplayName(fresh, isLarge);

            OrderItem oi = new OrderItem();
            oi.setOrderId(orderId);
            oi.setMenuItemId(fresh.getId());
            oi.setItemName(displayName);
            oi.setUnitPrice(unitPrice);
            oi.setQuantity(quantity);
            oi.setItemNote(trimToNull(itemNote));
            oi.setItemStatus("PENDING");
            oi.setLineTotal(unitPrice * quantity);
            orderDAO.insertItem(conn, oi);

            recalculateAndPersistTotals(conn, order);
            conn.commit();
            return order;
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public static final String LARGE_SUFFIX = " (Cỡ lớn)";

    public static boolean isLargeSelection(String sizeOrName) {
        if (sizeOrName == null) {
            return false;
        }
        String trimmed = sizeOrName.trim();
        return "LARGE".equalsIgnoreCase(trimmed)
                || "Lớn".equalsIgnoreCase(trimmed)
                || trimmed.endsWith(LARGE_SUFFIX);
    }

    public static boolean supportsSizeOption(MenuItem item) {
        if (item == null) {
            return false;
        }
        if (item.getCategoryId() != 6) {
            return true;
        }
        String name = item.getName() != null ? item.getName() : "";
        return name.contains("Trà") || name.contains("Nước ép") || name.contains("Cà phê");
    }

    public static long resolveUnitPrice(MenuItem item, boolean isLarge) {
        return isLarge ? calculateLargePrice(item.getPrice()) : item.getPrice();
    }

    public static String resolveDisplayName(MenuItem item, boolean isLarge) {
        return isLarge ? (item.getName() + LARGE_SUFFIX) : item.getName();
    }

    public static long calculateLargePrice(long basePrice) {
        long raw = Math.round(basePrice * 1.4);
        long rounded = Math.round(raw / 5000.0) * 5000L;
        return Math.max(basePrice + 5000L, rounded);
    }

    public Order updatePosItemQuantity(int orderId, int orderItemId, int newQuantity) throws SQLException {
        if (newQuantity <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0. Nếu muốn bỏ món, hãy bấm Hủy món.");
        }

        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Order order = requireOpenDineInOrder(conn, orderId);
            OrderItem item = orderDAO.findOrderItemById(conn, orderItemId);
            if (item == null || item.getOrderId() != orderId) {
                throw new IllegalArgumentException("Không tìm thấy món trong đơn hàng.");
            }
            if ("CANCELLED".equals(item.getItemStatus())) {
                throw new IllegalArgumentException("Không thể sửa số lượng món đã hủy.");
            }

            long newLineTotal = item.getUnitPrice() * newQuantity;
            orderDAO.updateItemQuantity(conn, orderItemId, newQuantity, newLineTotal);

            recalculateAndPersistTotals(conn, order);
            conn.commit();
            return order;
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public Order updatePosItemStatus(int orderId, int orderItemId, String newStatus) throws SQLException {
        if (!"PENDING".equals(newStatus) && !"PREPARING".equals(newStatus)
                && !"SERVED".equals(newStatus) && !"CANCELLED".equals(newStatus)) {
            throw new IllegalArgumentException("Trạng thái món không hợp lệ.");
        }

        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Order order = requireOpenDineInOrder(conn, orderId);
            OrderItem item = orderDAO.findOrderItemById(conn, orderItemId);
            if (item == null || item.getOrderId() != orderId) {
                throw new IllegalArgumentException("Không tìm thấy món trong đơn hàng.");
            }

            long lineTotal = "CANCELLED".equals(newStatus) ? 0L : (item.getUnitPrice() * item.getQuantity());
            orderDAO.updateItemStatus(conn, orderItemId, newStatus, lineTotal);

            recalculateAndPersistTotals(conn, order);
            conn.commit();
            return order;
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public Order settleDineInOrder(int orderId, String paymentMethod, int staffId) throws SQLException {
        if (!"CASH".equals(paymentMethod) && !"BANK_TRANSFER".equals(paymentMethod)) {
            throw new IllegalArgumentException(
                    "Phương thức thanh toán tại bàn phải là Tiền mặt (CASH) hoặc Chuyển khoản (BANK_TRANSFER).");
        }

        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Order order = requireOpenDineInOrder(conn, orderId);
            recalculateAndPersistTotals(conn, order);

            List<OrderItem> items = orderDAO.findItemsByOrderId(conn, orderId);
            boolean hasActiveItem = false;
            for (OrderItem it : items) {
                if (!"CANCELLED".equals(it.getItemStatus())) {
                    hasActiveItem = true;
                    break;
                }
            }
            if (!hasActiveItem && order.getDepositDeducted() <= 0) {
                throw new IllegalArgumentException("Đơn tại bàn chưa có món nào. Hãy thêm món hoặc hủy mở bàn.");
            }

            long remaining = order.getTotalAmount();

            Payment payment = new Payment();
            payment.setPaymentCode(generateCode("PAY"));
            payment.setPaymentPurpose("ORDER_SETTLEMENT");
            payment.setOrderId(orderId);
            payment.setPaymentMethod(paymentMethod);
            payment.setAmount(remaining);
            payment.setStatus("VERIFIED");
            payment.setVerifiedBy(staffId);
            payment.setVerifiedAt(new Timestamp(System.currentTimeMillis()));
            paymentDAO.insert(conn, payment);

            orderDAO.updateStatusAndPayment(conn, orderId, "COMPLETED", "PAID", staffId, true);
            if (order.getReservationId() != null) {
                orderDAO.updateReservationStatus(conn, order.getReservationId(), "COMPLETED", staffId);
            }
            if (order.getTableId() != null) {
                tableDAO.updateStatus(conn, order.getTableId(), "AVAILABLE");
            }

            conn.commit();
            return orderDAO.findById(orderId);
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public void cancelEmptyWalkInOrder(int orderId, int staffId) throws SQLException {
        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Order order = requireOpenDineInOrder(conn, orderId);
            if (order.getReservationId() != null || order.getDepositDeducted() > 0) {
                throw new IllegalArgumentException("Không thể hủy mở bàn từ phiếu đặt bàn đã check-in.");
            }
            long activeSum = orderDAO.sumActiveItemsTotal(conn, orderId);
            if (activeSum > 0) {
                throw new IllegalArgumentException(
                        "Bàn đang có món chưa hủy, vui lòng hủy món trước hoặc chốt thanh toán.");
            }

            orderDAO.updateStatusAndPayment(conn, orderId, "CANCELLED", "UNPAID", staffId, false);
            if (order.getTableId() != null) {
                tableDAO.updateStatus(conn, order.getTableId(), "AVAILABLE");
            }
            conn.commit();
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public void verifyOnlineOrderPayment(int orderId, int staffId) throws SQLException {
        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Order order = orderDAO.findById(conn, orderId);
            if (order == null || "DINE_IN".equals(order.getOrderType())) {
                throw new IllegalArgumentException("Không tìm thấy đơn hàng Online.");
            }

            List<Payment> payments = paymentDAO.findByOrderId(conn, orderId);
            boolean updated = false;
            for (Payment p : payments) {
                if ("ORDER_SETTLEMENT".equals(p.getPaymentPurpose()) && !"VERIFIED".equals(p.getStatus())) {
                    paymentDAO.verifyPayment(conn, p.getId(), staffId, "VERIFIED");
                    updated = true;
                    break;
                }
            }
            if (!updated) {
                Payment p = new Payment();
                p.setPaymentCode(generateCode("PAY"));
                p.setPaymentPurpose("ORDER_SETTLEMENT");
                p.setOrderId(orderId);
                p.setPaymentMethod("BANK_TRANSFER");
                p.setAmount(order.getTotalAmount());
                p.setStatus("VERIFIED");
                p.setVerifiedBy(staffId);
                p.setVerifiedAt(new Timestamp(System.currentTimeMillis()));
                paymentDAO.insert(conn, p);
            }

            orderDAO.updateStatusAndPayment(conn, orderId, order.getStatus(), "PAID", staffId, false);
            conn.commit();
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public void updateOnlineOrderStatus(int orderId, String nextStatus, int staffId) throws SQLException {
        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Order order = orderDAO.findById(conn, orderId);
            if (order == null || "DINE_IN".equals(order.getOrderType())) {
                throw new IllegalArgumentException("Không tìm thấy đơn hàng Online.");
            }
            if (!isValidOnlineTransition(order.getOrderType(), order.getStatus(), nextStatus)) {
                throw new IllegalArgumentException("Không thể chuyển trạng thái đơn từ "
                        + order.getStatus() + " sang " + nextStatus + ".");
            }

            String paymentStatus = order.getPaymentStatus();
            boolean markCompleted = "COMPLETED".equals(nextStatus);
            if (markCompleted && !"PAID".equals(paymentStatus)) {
                List<Payment> payments = paymentDAO.findByOrderId(conn, orderId);
                Payment settlementPayment = null;
                for (Payment p : payments) {
                    if ("ORDER_SETTLEMENT".equals(p.getPaymentPurpose())) {
                        settlementPayment = p;
                        break;
                    }
                }
                if (settlementPayment != null
                        && "BANK_TRANSFER".equals(settlementPayment.getPaymentMethod())
                        && !"VERIFIED".equals(settlementPayment.getStatus())) {
                    throw new IllegalArgumentException(
                            "Đơn thanh toán chuyển khoản QR chưa được đối soát nhận tiền. "
                                    + "Bắt buộc bấm 'Xác nhận đã chuyển khoản' trước khi hoàn tất đơn.");
                }
                if (settlementPayment != null) {
                    paymentDAO.verifyPayment(conn, settlementPayment.getId(), staffId, "VERIFIED");
                } else {
                    Payment p = new Payment();
                    p.setPaymentCode(generateCode("PAY"));
                    p.setPaymentPurpose("ORDER_SETTLEMENT");
                    p.setOrderId(orderId);
                    p.setPaymentMethod("COD");
                    p.setAmount(order.getTotalAmount());
                    p.setStatus("VERIFIED");
                    p.setVerifiedBy(staffId);
                    p.setVerifiedAt(new Timestamp(System.currentTimeMillis()));
                    paymentDAO.insert(conn, p);
                }
                paymentStatus = "PAID";
            }

            orderDAO.updateStatusAndPayment(conn, orderId, nextStatus, paymentStatus, staffId, markCompleted);
            conn.commit();
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public boolean canViewInvoice(Order order, User currentUser) {
        if (order == null || currentUser == null) {
            return false;
        }
        String role = currentUser.getRole();
        if (AppConstants.ROLE_STAFF.equals(role) || AppConstants.ROLE_ADMIN.equals(role)) {
            return true;
        }
        return order.getUserId() != null && order.getUserId() == currentUser.getId();
    }

    public Order getOrderById(int orderId) throws SQLException {
        return orderDAO.findById(orderId);
    }

    public Order getOpenOrderByTable(int tableId) throws SQLException {
        return orderDAO.findOpenOrderByTableId(tableId);
    }

    public Map<Integer, Order> getAllOpenDineInOrdersMap() throws SQLException {
        return orderDAO.findAllOpenDineInOrdersMap();
    }

    public List<OrderItem> getOrderItems(int orderId) throws SQLException {
        return orderDAO.findItemsByOrderId(orderId);
    }

    public List<Payment> getOrderPayments(int orderId) throws SQLException {
        return paymentDAO.findByOrderId(orderId);
    }

    public Payment getLatestPaymentByOrder(int orderId) throws SQLException {
        return paymentDAO.findLatestByOrderId(orderId);
    }

    public List<Payment> getReservationPayments(int reservationId) throws SQLException {
        return paymentDAO.findByReservationId(reservationId);
    }

    public List<Order> getOrdersByUser(int userId, String statusFilter) throws SQLException {
        return orderDAO.findByUserId(userId, statusFilter);
    }

    public List<Order> searchOnlineOrders(String keyword, String orderType, String status, Date orderDate)
            throws SQLException {
        return orderDAO.searchOnlineOrders(keyword, orderType, status, orderDate);
    }

    public List<RestaurantTable> getTables(String area, String status) throws SQLException {
        return tableDAO.search(area, status, null, true);
    }

    public RestaurantTable getTableById(int tableId) throws SQLException {
        return tableDAO.findById(tableId);
    }

    public List<String> getAllAreas() throws SQLException {
        return tableDAO.findAllAreas();
    }

    public List<Reservation> searchReservationsForStaff(String keyword, Date date, String status) throws SQLException {
        return orderDAO.searchReservationsForStaff(keyword, date, status);
    }

    public List<ReservationItem> getReservationItems(int reservationId) throws SQLException {
        try (Connection conn = DBContext.getConnection()) {
            return orderDAO.findReservationItems(conn, reservationId);
        }
    }

    public List<RestaurantTable> getAvailableTablesForReservation(Reservation res) throws SQLException {
        if (res == null) {
            return new ArrayList<>();
        }
        List<RestaurantTable> available = tableDAO.findAvailableForReservation(
                res.getReservationDate(), res.getReservationTime(),
                res.getDurationMinutes(), res.getGuestCount(), res.getId());
        String pref = trimToNull(res.getAreaPreference());
        if (pref != null && !"Bất kỳ".equalsIgnoreCase(pref)) {
            available.sort((a, b) -> {
                boolean aMatch = pref.equalsIgnoreCase(a.getArea());
                boolean bMatch = pref.equalsIgnoreCase(b.getArea());
                if (aMatch != bMatch) {
                    return aMatch ? -1 : 1;
                }
                int capCmp = Integer.compare(a.getCapacity(), b.getCapacity());
                return capCmp != 0 ? capCmp : a.getTableCode().compareTo(b.getTableCode());
            });
        }
        return available;
    }

    public Map<Integer, Reservation> getUpcomingConfirmedReservationsMap() throws SQLException {
        return orderDAO.findUpcomingConfirmedReservationsWithin2Hours();
    }

    public Map<Integer, List<Reservation>> getActiveReservationsByTableMap() throws SQLException {
        return orderDAO.findActiveReservationsByTableMap();
    }

    public static String formatEndTime(java.sql.Time startTime, int durationMinutes) {
        if (startTime == null) {
            return "";
        }
        int safeDuration = durationMinutes > 0 ? durationMinutes : AppConstants.DEFAULT_RESERVATION_DURATION_MINUTES;
        return startTime.toLocalTime().plusMinutes(safeDuration).format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    public List<MenuItem> getAvailableMenuItemsForPos() throws SQLException {
        return orderDAO.findAvailableMenuItemsForPos();
    }

    public List<Category> getActiveCategoriesForPos() throws SQLException {
        return orderDAO.findActiveCategoriesForPos();
    }

    public Map<String, String> getSettingsMap() throws SQLException {
        return orderDAO.findSettingsMap();
    }

    public String getUserFullName(Integer userId) throws SQLException {
        return orderDAO.findUserFullNameById(userId);
    }

    public long calculateShippingFee(String orderType, long subtotal, Map<String, String> settings) {
        if (!"DELIVERY".equals(orderType)) {
            return 0L;
        }
        long baseShip = parseLongSetting(settings, AppConstants.SETTING_SHIPPING_FEE,
                AppConstants.DEFAULT_SHIPPING_FEE);
        long freeThreshold = parseLongSetting(settings, AppConstants.SETTING_FREE_SHIPPING_THRESHOLD,
                AppConstants.DEFAULT_FREE_SHIPPING_THRESHOLD);
        return subtotal >= freeThreshold ? 0L : baseShip;
    }

    private Order requireOpenDineInOrder(Connection conn, int orderId) throws SQLException {
        Order order = orderDAO.findById(conn, orderId);
        if (order == null) {
            throw new IllegalArgumentException("Không tìm thấy đơn hàng.");
        }
        if (!"DINE_IN".equals(order.getOrderType()) || !"OPEN".equals(order.getStatus())) {
            throw new IllegalArgumentException("Đơn hàng không phải đơn tại bàn đang mở.");
        }
        return order;
    }

    private void recalculateAndPersistTotals(Connection conn, Order order) throws SQLException {
        long subtotal = orderDAO.sumActiveItemsTotal(conn, order.getId());
        long totalAmount = Math.max(0L, subtotal + order.getShippingFee() - order.getDepositDeducted());
        orderDAO.updateTotals(conn, order.getId(), subtotal, totalAmount);
        order.setSubtotal(subtotal);
        order.setTotalAmount(totalAmount);
    }

    private boolean isValidOnlineTransition(String orderType, String current, String next) {
        if (current == null || next == null) {
            return false;
        }
        switch (current) {
            case "PENDING":
                return "CONFIRMED".equals(next) || "CANCELLED".equals(next);
            case "CONFIRMED":
                return "PREPARING".equals(next) || "CANCELLED".equals(next);
            case "PREPARING":
                return ("TAKEAWAY".equals(orderType) && "READY".equals(next))
                        || ("DELIVERY".equals(orderType) && "DELIVERING".equals(next));
            case "READY":
                return "COMPLETED".equals(next) || "CANCELLED".equals(next);
            case "DELIVERING":
                return "COMPLETED".equals(next) || "CANCELLED".equals(next);
            default:
                return false;
        }
    }

    private long parseLongSetting(Map<String, String> settings, String key, long defaultVal) {
        if (settings == null) {
            return defaultVal;
        }
        String raw = settings.get(key);
        if (raw == null || raw.trim().isEmpty()) {
            return defaultVal;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }

    private String generateCode(String prefix) {
        String datePart = LocalDate.now().format(CODE_DATE_FMT);
        int rand = ThreadLocalRandom.current().nextInt(1000, 10000);
        return prefix + "-" + datePart + "-" + rand;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
