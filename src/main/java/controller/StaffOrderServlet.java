package controller;

import java.io.IOException;
import java.sql.Date;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.bean.Order;
import model.bean.OrderItem;
import model.bean.Payment;
import model.bean.Reservation;
import model.bean.ReservationItem;
import model.bean.RestaurantTable;
import model.bean.User;
import model.bo.OrderBO;
import util.AppConstants;

@WebServlet(
        name = "StaffOrderServlet",
        urlPatterns = {"/staff/reservations", "/staff/reservations/*", "/staff/orders", "/staff/orders/*"}
)
public class StaffOrderServlet extends HttpServlet {

    private final OrderBO orderBO = new OrderBO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String servletPath = request.getServletPath();
        try {
            if ("/staff/reservations".equals(servletPath)) {
                showReservationsManage(request, response);
            } else if ("/staff/orders".equals(servletPath)) {
                showOnlineOrdersManage(request, response);
            } else {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException("Lỗi tải dữ liệu điều phối đơn Staff.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String servletPath = request.getServletPath();
        String pathInfo = request.getPathInfo();

        if ("/staff/reservations".equals(servletPath)) {
            handleReservationAction(request, response, pathInfo);
        } else if ("/staff/orders".equals(servletPath)) {
            handleOnlineOrderAction(request, response, pathInfo);
        } else {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void showReservationsManage(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        String keyword = trimParam(request, "keyword");
        String status = trimParam(request, "status");
        Date date = parseDateOrNull(request.getParameter("date"));

        List<Reservation> reservations = orderBO.searchReservationsForStaff(keyword, date, status);
        Map<Integer, List<ReservationItem>> itemsMap = new LinkedHashMap<>();
        Map<Integer, List<Payment>> paymentsMap = new LinkedHashMap<>();
        Map<Integer, List<RestaurantTable>> availableTablesMap = new LinkedHashMap<>();
        Map<Integer, String> endTimeMap = new LinkedHashMap<>();

        for (Reservation r : reservations) {
            endTimeMap.put(r.getId(), OrderBO.formatEndTime(r.getReservationTime(), r.getDurationMinutes()));
            if (r.isHasPreorder()) {
                itemsMap.put(r.getId(), orderBO.getReservationItems(r.getId()));
                paymentsMap.put(r.getId(), orderBO.getReservationPayments(r.getId()));
            }
            if ("PENDING".equals(r.getStatus())) {
                availableTablesMap.put(r.getId(), orderBO.getAvailableTablesForReservation(r));
            }
        }

        request.setAttribute("reservations", reservations);
        request.setAttribute("itemsMap", itemsMap);
        request.setAttribute("paymentsMap", paymentsMap);
        request.setAttribute("availableTablesMap", availableTablesMap);
        request.setAttribute("endTimeMap", endTimeMap);
        request.setAttribute("keyword", keyword);
        request.setAttribute("statusFilter", status);
        request.setAttribute("dateFilter", request.getParameter("date"));
        request.getRequestDispatcher("/WEB-INF/views/staff/reservation-manage.jsp").forward(request, response);
    }

    private void handleReservationAction(HttpServletRequest request, HttpServletResponse response, String pathInfo)
            throws IOException {
        User staff = getCurrentUser(request);
        String action = trimParam(request, "action");
        if ((action == null || action.isEmpty()) && pathInfo != null) {
            action = pathInfo.replaceFirst("^/", "");
        }
        Integer resId = parseIntOrNull(request.getParameter("reservationId"));
        if (resId == null) {
            setFlashError(request, "Thiếu mã phiếu đặt bàn.");
            response.sendRedirect(request.getContextPath() + "/staff/reservations");
            return;
        }

        try {
            if ("verify-deposit".equals(action)) {
                orderBO.verifyReservationDeposit(resId, staff.getId());
                setFlashSuccess(request, "Đã xác nhận nhận tiền cọc 30%.");
                response.sendRedirect(request.getContextPath() + "/staff/reservations");
            } else if ("approve".equals(action)) {
                Integer tableId = parseIntOrNull(request.getParameter("tableId"));
                String staffResponse = trimParam(request, "staffResponse");
                if (tableId == null) {
                    setFlashError(request, "Vui lòng chọn bàn trống phù hợp để gán.");
                } else {
                    orderBO.approveAndAssignTable(resId, tableId, staff.getId(), staffResponse);
                    setFlashSuccess(request, "Đã duyệt phiếu đặt bàn và gán bàn thành công.");
                }
                response.sendRedirect(request.getContextPath() + "/staff/reservations");
            } else if ("checkin".equals(action)) {
                Order openedOrder = orderBO.checkInReservation(resId, staff.getId());
                setFlashSuccess(request, "Nhận bàn thành công! Đã mở bàn " + openedOrder.getTableCode()
                        + " và chuyển món đặt trước (nếu có) sang đơn " + openedOrder.getOrderCode() + ".");
                response.sendRedirect(request.getContextPath() + "/staff/pos?tableId=" + openedOrder.getTableId());
            } else if ("cancel".equals(action)) {
                String staffResponse = trimParam(request, "staffResponse");
                orderBO.updateReservationStatusByStaff(resId, "CANCELLED", staff.getId(), staffResponse);
                setFlashSuccess(request, "Đã hủy phiếu đặt bàn và cập nhật phản hồi cho khách.");
                response.sendRedirect(request.getContextPath() + "/staff/reservations");
            } else if ("no-show".equals(action)) {
                String staffResponse = trimParam(request, "staffResponse");
                orderBO.updateReservationStatusByStaff(resId, "NO_SHOW", staff.getId(), staffResponse);
                setFlashSuccess(request, "Đã đánh dấu khách không đến.");
                response.sendRedirect(request.getContextPath() + "/staff/reservations");
            } else if ("reply".equals(action)) {
                String staffResponse = trimParam(request, "staffResponse");
                orderBO.addReservationFeedback(resId, staffResponse, staff.getId());
                setFlashSuccess(request, "Đã gửi phản hồi tới khách hàng.");
                response.sendRedirect(request.getContextPath() + "/staff/reservations");
            } else {
                setFlashError(request, "Thao tác đặt bàn không hợp lệ.");
                response.sendRedirect(request.getContextPath() + "/staff/reservations");
            }
        } catch (IllegalArgumentException e) {
            setFlashError(request, e.getMessage());
            response.sendRedirect(request.getContextPath() + "/staff/reservations");
        } catch (SQLException e) {
            setFlashError(request, "Lỗi hệ thống khi xử lý phiếu đặt bàn.");
            response.sendRedirect(request.getContextPath() + "/staff/reservations");
        }
    }

    private void showOnlineOrdersManage(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        String keyword = trimParam(request, "keyword");
        String orderType = trimParam(request, "orderType");
        String status = trimParam(request, "status");
        Date date = parseDateOrNull(request.getParameter("date"));

        List<Order> orders = orderBO.searchOnlineOrders(keyword, orderType, status, date);
        Map<Integer, List<OrderItem>> itemsMap = new LinkedHashMap<>();
        Map<Integer, Payment> latestPaymentsMap = new LinkedHashMap<>();

        for (Order o : orders) {
            itemsMap.put(o.getId(), orderBO.getOrderItems(o.getId()));
            Payment lp = orderBO.getLatestPaymentByOrder(o.getId());
            if (lp != null) {
                latestPaymentsMap.put(o.getId(), lp);
            }
        }

        request.setAttribute("orders", orders);
        request.setAttribute("itemsMap", itemsMap);
        request.setAttribute("latestPaymentsMap", latestPaymentsMap);
        request.setAttribute("keyword", keyword);
        request.setAttribute("orderTypeFilter", orderType);
        request.setAttribute("statusFilter", status);
        request.setAttribute("dateFilter", request.getParameter("date"));
        request.getRequestDispatcher("/WEB-INF/views/staff/online-orders.jsp").forward(request, response);
    }

    private void handleOnlineOrderAction(HttpServletRequest request, HttpServletResponse response, String pathInfo)
            throws IOException {
        User staff = getCurrentUser(request);
        String action = trimParam(request, "action");
        if ((action == null || action.isEmpty()) && pathInfo != null) {
            action = pathInfo.replaceFirst("^/", "");
        }
        Integer orderId = parseIntOrNull(request.getParameter("orderId"));
        if (orderId == null) {
            setFlashError(request, "Thiếu mã đơn hàng.");
            response.sendRedirect(request.getContextPath() + "/staff/orders");
            return;
        }

        try {
            if ("verify-payment".equals(action)) {
                orderBO.verifyOnlineOrderPayment(orderId, staff.getId());
                setFlashSuccess(request, "Đã xác nhận thanh toán chuyển khoản cho đơn hàng.");
            } else if ("update-status".equals(action)) {
                String nextStatus = trimParam(request, "nextStatus");
                orderBO.updateOnlineOrderStatus(orderId, nextStatus, staff.getId());
                String staffResponse = trimParam(request, "staffResponse");
                if (staffResponse != null && !staffResponse.isEmpty()) {
                    orderBO.addOrderFeedback(orderId, staffResponse, staff.getId());
                }
                setFlashSuccess(request, "Đã cập nhật trạng thái đơn hàng thành công.");
            } else if ("reply".equals(action)) {
                String staffResponse = trimParam(request, "staffResponse");
                orderBO.addOrderFeedback(orderId, staffResponse, staff.getId());
                setFlashSuccess(request, "Đã gửi phản hồi cho khách hàng.");
            } else {
                setFlashError(request, "Thao tác đơn hàng không hợp lệ.");
            }
        } catch (IllegalArgumentException e) {
            setFlashError(request, e.getMessage());
        } catch (SQLException e) {
            setFlashError(request, "Lỗi hệ thống khi cập nhật đơn hàng.");
        }
        response.sendRedirect(request.getContextPath() + "/staff/orders");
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

    private Date parseDateOrNull(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            return Date.valueOf(raw.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
