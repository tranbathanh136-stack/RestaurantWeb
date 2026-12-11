package controller;

import java.io.IOException;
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
import model.bean.RestaurantTable;
import model.bean.User;
import model.bo.OrderBO;
import util.AppConstants;
import util.JsonUtil;

@WebServlet(
        name = "StaffPosServlet",
        urlPatterns = {"/staff/tables", "/staff/pos", "/staff/pos/*", "/api/staff/pos", "/api/staff/pos/*"}
)
public class StaffPosServlet extends HttpServlet {

    private final OrderBO orderBO = new OrderBO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String servletPath = request.getServletPath();
        try {
            if ("/staff/tables".equals(servletPath)) {
                showTableMap(request, response);
            } else if ("/staff/pos".equals(servletPath)) {
                showPosScreen(request, response);
            } else {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException("Lỗi tải dữ liệu POS bàn ăn.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String servletPath = request.getServletPath();
        String pathInfo = request.getPathInfo();

        if ("/api/staff/pos".equals(servletPath)) {
            handleAjaxPos(request, response, pathInfo);
        } else if ("/staff/pos".equals(servletPath)) {
            handlePosFormPost(request, response, pathInfo);
        } else {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void showTableMap(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        String areaFilter = trimParam(request, "area");
        String statusFilter = trimParam(request, "status");

        List<RestaurantTable> tables = orderBO.getTables(areaFilter, statusFilter);
        Map<Integer, List<model.bean.Reservation>> tableSchedulesMap = orderBO.getActiveReservationsByTableMap();
        Map<Integer, String> scheduleEndTimeMap = new LinkedHashMap<>();
        for (List<model.bean.Reservation> resList : tableSchedulesMap.values()) {
            for (model.bean.Reservation r : resList) {
                scheduleEndTimeMap.put(r.getId(), OrderBO.formatEndTime(r.getReservationTime(), r.getDurationMinutes()));
            }
        }
        request.setAttribute("tables", tables);
        request.setAttribute("areas", orderBO.getAllAreas());
        request.setAttribute("areaFilter", areaFilter);
        request.setAttribute("statusFilter", statusFilter);
        request.setAttribute("openOrdersMap", orderBO.getAllOpenDineInOrdersMap());
        request.setAttribute("upcomingReservationsMap", orderBO.getUpcomingConfirmedReservationsMap());
        request.setAttribute("tableSchedulesMap", tableSchedulesMap);
        request.setAttribute("scheduleEndTimeMap", scheduleEndTimeMap);
        request.getRequestDispatcher("/WEB-INF/views/staff/table-map.jsp").forward(request, response);
    }

    private void showPosScreen(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        Integer tableId = parseIntOrNull(request.getParameter("tableId"));
        Integer orderId = parseIntOrNull(request.getParameter("orderId"));

        Order order = null;
        RestaurantTable table = null;

        if (orderId != null) {
            order = orderBO.getOrderById(orderId);
            if (order != null && order.getTableId() != null) {
                table = orderBO.getTableById(order.getTableId());
            }
        } else if (tableId != null) {
            table = orderBO.getTableById(tableId);
            if (table != null) {
                order = orderBO.getOpenOrderByTable(tableId);
            }
        }

        if (table == null) {
            setFlashError(request, "Không tìm thấy bàn ăn yêu cầu.");
            response.sendRedirect(request.getContextPath() + "/staff/tables");
            return;
        }
        if (order == null || !"OPEN".equals(order.getStatus())) {
            setFlashError(request, "Bàn " + table.getTableCode() + " hiện chưa mở đơn. Hãy bấm Mở bàn trên sơ đồ.");
            response.sendRedirect(request.getContextPath() + "/staff/tables");
            return;
        }

        request.setAttribute("table", table);
        request.setAttribute("order", order);
        request.setAttribute("orderItems", orderBO.getOrderItems(order.getId()));
        request.setAttribute("categories", orderBO.getActiveCategoriesForPos());
        request.setAttribute("menuItems", orderBO.getAvailableMenuItemsForPos());
        request.setAttribute("settings", orderBO.getSettingsMap());
        request.getRequestDispatcher("/WEB-INF/views/staff/pos-order.jsp").forward(request, response);
    }

    private void handlePosFormPost(HttpServletRequest request, HttpServletResponse response, String pathInfo)
            throws IOException {
        User staff = getCurrentUser(request);
        String action = trimParam(request, "action");
        if ((action == null || action.isEmpty()) && pathInfo != null) {
            action = pathInfo.replaceFirst("^/", "");
        }

        if ("open".equals(action)) {
            Integer tableId = parseIntOrNull(request.getParameter("tableId"));
            if (tableId == null) {
                setFlashError(request, "Thiếu mã bàn cần mở.");
                response.sendRedirect(request.getContextPath() + "/staff/tables");
                return;
            }
            try {
                Order opened = orderBO.openWalkInTable(tableId, staff.getId());
                setFlashSuccess(request, "Đã mở bàn " + opened.getTableCode() + " (" + opened.getOrderCode() + ").");
                response.sendRedirect(request.getContextPath() + "/staff/pos?tableId=" + tableId);
            } catch (IllegalArgumentException e) {
                setFlashError(request, e.getMessage());
                response.sendRedirect(request.getContextPath() + "/staff/tables");
            } catch (SQLException e) {
                setFlashError(request, "Lỗi hệ thống khi mở bàn.");
                response.sendRedirect(request.getContextPath() + "/staff/tables");
            }
            return;
        }

        if ("checkout".equals(action)) {
            Integer orderId = parseIntOrNull(request.getParameter("orderId"));
            Integer tableId = parseIntOrNull(request.getParameter("tableId"));
            String paymentMethod = trimParam(request, "paymentMethod");
            if (orderId == null) {
                setFlashError(request, "Thiếu mã đơn thanh toán.");
                response.sendRedirect(request.getContextPath() + "/staff/tables");
                return;
            }
            try {
                Order settled = orderBO.settleDineInOrder(orderId, paymentMethod, staff.getId());
                setFlashSuccess(request, "Thanh toán đơn " + settled.getOrderCode() + " thành công và đã giải phóng bàn!");
                response.sendRedirect(request.getContextPath() + "/invoice?orderId=" + settled.getId());
            } catch (IllegalArgumentException e) {
                setFlashError(request, e.getMessage());
                response.sendRedirect(request.getContextPath() + "/staff/pos?tableId=" + (tableId != null ? tableId : ""));
            } catch (SQLException e) {
                setFlashError(request, "Lỗi hệ thống khi chốt thanh toán.");
                response.sendRedirect(request.getContextPath() + "/staff/pos?tableId=" + (tableId != null ? tableId : ""));
            }
            return;
        }

        if ("cancel-empty".equals(action)) {
            Integer orderId = parseIntOrNull(request.getParameter("orderId"));
            Integer tableId = parseIntOrNull(request.getParameter("tableId"));
            if (orderId == null) {
                response.sendRedirect(request.getContextPath() + "/staff/tables");
                return;
            }
            try {
                orderBO.cancelEmptyWalkInOrder(orderId, staff.getId());
                setFlashSuccess(request, "Đã đóng bàn trống về trạng thái sẵn sàng.");
                response.sendRedirect(request.getContextPath() + "/staff/tables");
            } catch (IllegalArgumentException e) {
                setFlashError(request, e.getMessage());
                response.sendRedirect(request.getContextPath() + "/staff/pos?tableId=" + (tableId != null ? tableId : ""));
            } catch (SQLException e) {
                setFlashError(request, "Lỗi hệ thống khi đóng bàn.");
                response.sendRedirect(request.getContextPath() + "/staff/tables");
            }
            return;
        }

        response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Hành động POS không hợp lệ.");
    }

    private void handleAjaxPos(HttpServletRequest request, HttpServletResponse response, String pathInfo)
            throws IOException {
        String action = trimParam(request, "action");
        if ((action == null || action.isEmpty()) && pathInfo != null) {
            action = pathInfo.replaceFirst("^/", "");
        }

        Integer orderId = parseIntOrNull(request.getParameter("orderId"));
        if (orderId == null) {
            JsonUtil.writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Thiếu tham số orderId.");
            return;
        }

        try {
            Order updatedOrder;
            if ("add-item".equals(action) || "add".equals(action)) {
                Integer menuItemId = parseIntOrNull(request.getParameter("menuItemId"));
                Integer qty = parseIntOrNull(request.getParameter("quantity"));
                String note = trimParam(request, "itemNote");
                String size = trimParam(request, "size");
                if (menuItemId == null) {
                    JsonUtil.writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Thiếu mã món ăn.");
                    return;
                }
                updatedOrder = orderBO.addPosItem(orderId, menuItemId, qty != null ? qty : 1, note, size);
            } else if ("update-qty".equals(action) || "updateQty".equals(action)) {
                Integer orderItemId = parseIntOrNull(request.getParameter("orderItemId"));
                Integer qty = parseIntOrNull(request.getParameter("quantity"));
                if (orderItemId == null || qty == null) {
                    JsonUtil.writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Thiếu mã dòng món hoặc số lượng.");
                    return;
                }
                updatedOrder = orderBO.updatePosItemQuantity(orderId, orderItemId, qty);
            } else if ("update-status".equals(action) || "updateStatus".equals(action)) {
                Integer orderItemId = parseIntOrNull(request.getParameter("orderItemId"));
                String itemStatus = trimParam(request, "itemStatus");
                if (orderItemId == null || itemStatus == null) {
                    JsonUtil.writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Thiếu mã dòng món hoặc trạng thái.");
                    return;
                }
                updatedOrder = orderBO.updatePosItemStatus(orderId, orderItemId, itemStatus);
            } else if ("cancel-item".equals(action) || "cancel".equals(action)) {
                Integer orderItemId = parseIntOrNull(request.getParameter("orderItemId"));
                if (orderItemId == null) {
                    JsonUtil.writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Thiếu mã dòng món cần hủy.");
                    return;
                }
                updatedOrder = orderBO.updatePosItemStatus(orderId, orderItemId, "CANCELLED");
            } else {
                JsonUtil.writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Action AJAX POS không hợp lệ.");
                return;
            }

            List<OrderItem> items = orderBO.getOrderItems(orderId);
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("success", true);
            payload.put("orderId", updatedOrder.getId());
            payload.put("subtotal", updatedOrder.getSubtotal());
            payload.put("depositDeducted", updatedOrder.getDepositDeducted());
            payload.put("totalAmount", updatedOrder.getTotalAmount());
            payload.put("items", items);
            JsonUtil.writeJson(response, HttpServletResponse.SC_OK, payload);
        } catch (IllegalArgumentException e) {
            JsonUtil.writeError(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (SQLException e) {
            JsonUtil.writeError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Lỗi CSDL khi cập nhật món POS.");
        }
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
}
