package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.bean.CartItem;
import model.bean.Order;
import model.bean.OrderItem;
import model.bean.Payment;
import model.bean.User;
import model.bo.OrderBO;
import util.AppConstants;

/**
 * Controller quản lý Checkout Online, Lịch sử đơn hàng của User & In Hóa đơn (FR-12, FR-13, FR-19).
 */
@WebServlet(name = "OrderServlet", urlPatterns = {"/checkout", "/orders", "/orders/*", "/invoice"})
public class OrderServlet extends HttpServlet {

    private final OrderBO orderBO = new OrderBO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String servletPath = request.getServletPath();
        String pathInfo = request.getPathInfo();

        try {
            if ("/checkout".equals(servletPath)) {
                showCheckoutPage(request, response);
            } else if ("/invoice".equals(servletPath)) {
                showInvoicePage(request, response);
            } else if ("/orders".equals(servletPath)) {
                showMyOrdersPage(request, response, pathInfo);
            } else {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException("Lỗi truy xuất CSDL đơn hàng.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String servletPath = request.getServletPath();
        String pathInfo = request.getPathInfo();

        if ("/checkout".equals(servletPath)) {
            handleCreateOnlineOrder(request, response);
        } else if ("/orders".equals(servletPath) && "/cancel".equals(pathInfo)) {
            handleCancelOrder(request, response);
        } else if ("/orders".equals(servletPath) && "/payment".equals(pathInfo)) {
            handleSubmitPaymentProof(request, response);
        } else {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @SuppressWarnings("unchecked")
    private void showCheckoutPage(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        HttpSession session = request.getSession(false);
        List<CartItem> cart = (session != null)
                ? (List<CartItem>) session.getAttribute(AppConstants.SESSION_CART)
                : null;
        if (cart == null || cart.isEmpty()) {
            setFlashError(request, "Giỏ hàng của bạn đang trống. Vui lòng chọn món trước khi thanh toán.");
            response.sendRedirect(request.getContextPath() + "/menu");
            return;
        }

        long subtotal = 0L;
        for (CartItem ci : cart) {
            subtotal += ci.getLineTotal();
        }
        Map<String, String> settings = orderBO.getSettingsMap();
        long deliveryShipFee = orderBO.calculateShippingFee("DELIVERY", subtotal, settings);
        long freeShipThreshold = parseLongOrDefault(
                settings.get(AppConstants.SETTING_FREE_SHIPPING_THRESHOLD),
                AppConstants.DEFAULT_FREE_SHIPPING_THRESHOLD
        );
        long baseShipFee = parseLongOrDefault(
                settings.get(AppConstants.SETTING_SHIPPING_FEE),
                AppConstants.DEFAULT_SHIPPING_FEE
        );

        request.setAttribute("cartItems", cart);
        request.setAttribute("subtotal", subtotal);
        request.setAttribute("deliveryShipFee", deliveryShipFee);
        request.setAttribute("baseShipFee", baseShipFee);
        request.setAttribute("freeShipThreshold", freeShipThreshold);
        request.setAttribute("settings", settings);
        request.getRequestDispatcher("/WEB-INF/views/customer/checkout.jsp").forward(request, response);
    }

    @SuppressWarnings("unchecked")
    private void handleCreateOnlineOrder(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null)
                ? (User) session.getAttribute(AppConstants.SESSION_CURRENT_USER)
                : null;
        List<CartItem> cart = (session != null)
                ? (List<CartItem>) session.getAttribute(AppConstants.SESSION_CART)
                : null;

        String orderType = trimParam(request, "orderType");
        String receiverName = trimParam(request, "receiverName");
        String receiverPhone = trimParam(request, "receiverPhone");
        String deliveryAddress = trimParam(request, "deliveryAddress");
        String pickupTimeRaw = trimParam(request, "pickupTime");
        String orderNote = trimParam(request, "orderNote");
        String paymentMethod = trimParam(request, "paymentMethod");

        Timestamp pickupTime = null;
        if ("TAKEAWAY".equals(orderType) && pickupTimeRaw != null && !pickupTimeRaw.isEmpty()) {
            try {
                // Input type="datetime-local" format: yyyy-MM-ddTHH:mm
                pickupTime = Timestamp.valueOf(LocalDateTime.parse(pickupTimeRaw));
            } catch (Exception e) {
                setFlashError(request, "Định dạng giờ nhận mang về không hợp lệ.");
                response.sendRedirect(request.getContextPath() + "/checkout");
                return;
            }
        }

        try {
            Order created = orderBO.createOnlineOrder(
                    currentUser, orderType, receiverName, receiverPhone,
                    deliveryAddress, pickupTime, orderNote, paymentMethod, cart
            );
            if (session != null) {
                session.removeAttribute(AppConstants.SESSION_CART);
            }
            if ("BANK_TRANSFER".equals(paymentMethod)) {
                setFlashSuccess(request, "Đặt đơn " + created.getOrderCode()
                        + " thành công! Vui lòng quét mã QR và nhập mã giao dịch chuyển khoản bên dưới.");
            } else {
                setFlashSuccess(request, "Đặt đơn " + created.getOrderCode() + " thành công!");
            }
            response.sendRedirect(request.getContextPath() + "/orders/detail?id=" + created.getId());
        } catch (IllegalArgumentException e) {
            setFlashError(request, e.getMessage());
            response.sendRedirect(request.getContextPath() + "/checkout");
        } catch (SQLException e) {
            setFlashError(request, "Không thể tạo đơn hàng lúc này. Vui lòng thử lại.");
            response.sendRedirect(request.getContextPath() + "/checkout");
        }
    }

    private void showMyOrdersPage(HttpServletRequest request, HttpServletResponse response, String pathInfo)
            throws ServletException, IOException, SQLException {
        User currentUser = getCurrentUser(request);
        String statusFilter = trimParam(request, "status");
        List<Order> orders = orderBO.getOrdersByUser(currentUser.getId(), statusFilter);

        Map<Integer, Payment> latestPayments = new LinkedHashMap<>();
        for (Order o : orders) {
            Payment lp = orderBO.getLatestPaymentByOrder(o.getId());
            if (lp != null) {
                latestPayments.put(o.getId(), lp);
            }
        }

        Integer detailId = parseIntOrNull(request.getParameter("id"));
        if (detailId == null && "/detail".equals(pathInfo)) {
            detailId = parseIntOrNull(request.getParameter("orderId"));
        }
        Order selectedOrder = null;
        List<OrderItem> selectedItems = Collections.emptyList();
        List<Payment> selectedPayments = Collections.emptyList();

        if (detailId != null) {
            Order candidate = orderBO.getOrderById(detailId);
            if (candidate != null && candidate.getUserId() != null
                    && candidate.getUserId() == currentUser.getId()) {
                selectedOrder = candidate;
                selectedItems = orderBO.getOrderItems(candidate.getId());
                selectedPayments = orderBO.getOrderPayments(candidate.getId());
            }
        }

        request.setAttribute("orders", orders);
        request.setAttribute("latestPayments", latestPayments);
        request.setAttribute("statusFilter", statusFilter);
        request.setAttribute("selectedOrder", selectedOrder);
        request.setAttribute("selectedItems", selectedItems);
        request.setAttribute("selectedPayments", selectedPayments);
        request.setAttribute("settings", orderBO.getSettingsMap());
        request.getRequestDispatcher("/WEB-INF/views/customer/my-orders.jsp").forward(request, response);
    }

    private void handleCancelOrder(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User currentUser = getCurrentUser(request);
        Integer orderId = parseIntOrNull(request.getParameter("orderId"));
        if (orderId == null) {
            setFlashError(request, "Thiếu mã đơn hàng cần hủy.");
            response.sendRedirect(request.getContextPath() + "/orders");
            return;
        }
        try {
            orderBO.cancelOnlineOrderByUser(orderId, currentUser.getId());
            setFlashSuccess(request, "Đã hủy đơn hàng thành công.");
        } catch (IllegalArgumentException e) {
            setFlashError(request, e.getMessage());
        } catch (SQLException e) {
            setFlashError(request, "Lỗi hệ thống khi hủy đơn hàng.");
        }
        response.sendRedirect(request.getContextPath() + "/orders");
    }

    private void handleSubmitPaymentProof(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User currentUser = getCurrentUser(request);
        Integer orderId = parseIntOrNull(request.getParameter("orderId"));
        String transferRef = trimParam(request, "transferReference");
        if (orderId == null) {
            setFlashError(request, "Thiếu mã đơn hàng.");
            response.sendRedirect(request.getContextPath() + "/orders");
            return;
        }
        try {
            orderBO.submitOnlinePaymentProof(orderId, currentUser.getId(), transferRef);
            setFlashSuccess(request, "Đã gửi mã giao dịch chuyển khoản. Nhân viên sẽ sớm đối chiếu và xác nhận.");
        } catch (IllegalArgumentException e) {
            setFlashError(request, e.getMessage());
        } catch (SQLException e) {
            setFlashError(request, "Lỗi hệ thống khi lưu mã chuyển khoản.");
        }
        response.sendRedirect(request.getContextPath() + "/orders/detail?id=" + orderId);
    }

    private void showInvoicePage(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        User currentUser = getCurrentUser(request);
        Integer orderId = parseIntOrNull(request.getParameter("orderId"));
        if (orderId == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Thiếu tham số orderId.");
            return;
        }

        Order order = orderBO.getOrderById(orderId);
        if (order == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (!orderBO.canViewInvoice(order, currentUser)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.getRequestDispatcher("/WEB-INF/views/shared/error-403.jsp").forward(request, response);
            return;
        }

        List<OrderItem> items = orderBO.getOrderItems(orderId);
        List<Payment> payments = orderBO.getOrderPayments(orderId);
        String staffName = orderBO.getUserFullName(order.getStaffId());
        String customerAccountName = orderBO.getUserFullName(order.getUserId());

        request.setAttribute("order", order);
        request.setAttribute("orderItems", items);
        request.setAttribute("payments", payments);
        request.setAttribute("staffName", staffName);
        request.setAttribute("customerAccountName", customerAccountName);
        request.setAttribute("settings", orderBO.getSettingsMap());
        request.getRequestDispatcher("/WEB-INF/views/shared/invoice-print.jsp").forward(request, response);
    }

    private User getCurrentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return (session != null) ? (User) session.getAttribute(AppConstants.SESSION_CURRENT_USER) : null;
    }

    private void setFlashSuccess(HttpServletRequest request, String message) {
        request.getSession(true).setAttribute(AppConstants.SESSION_FLASH_SUCCESS, message);
    }

    private void setFlashError(HttpServletRequest request, String message) {
        request.getSession(true).setAttribute(AppConstants.SESSION_FLASH_ERROR, message);
    }

    private String trimParam(HttpServletRequest request, String name) {
        String v = request.getParameter(name);
        return v == null ? null : v.trim();
    }

    private Integer parseIntOrNull(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private long parseLongOrDefault(String raw, long def) {
        if (raw == null || raw.trim().isEmpty()) {
            return def;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
