package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.http.Part;
import model.bean.Category;
import model.bean.MenuItem;
import model.bean.RestaurantTable;
import model.bean.User;
import model.bo.AdminBO;
import util.AppConstants;
import util.JsonUtil;

@WebServlet(
        name = "AdminServlet",
        urlPatterns = {
            "/admin",
            "/admin/dashboard",
            "/admin/audit",
            "/admin/categories",
            "/admin/menu",
            "/admin/tables",
            "/admin/users",
            "/admin/settings"
        }
)
@MultipartConfig(
        fileSizeThreshold = 1024 * 1024,
        maxFileSize = 10 * 1024 * 1024,
        maxRequestSize = 15 * 1024 * 1024
)
public class AdminServlet extends HttpServlet {

    private final AdminBO adminBO = new AdminBO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String servletPath = request.getServletPath();
        if ("/admin".equals(servletPath)) {
            response.sendRedirect(request.getContextPath() + "/admin/dashboard");
            return;
        }

        try {
            switch (servletPath) {
                case "/admin/dashboard":
                    showDashboard(request, response);
                    break;
                case "/admin/audit":
                    showAudit(request, response);
                    break;
                case "/admin/categories":
                    showCategories(request, response);
                    break;
                case "/admin/menu":
                    showMenu(request, response);
                    break;
                case "/admin/tables":
                    showTables(request, response);
                    break;
                case "/admin/users":
                    showUsers(request, response);
                    break;
                case "/admin/settings":
                    showSettings(request, response);
                    break;
                default:
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    break;
            }
        } catch (SQLException e) {
            throw new ServletException("Lỗi truy vấn cơ sở dữ liệu trang quản trị.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String servletPath = request.getServletPath();
        HttpSession session = request.getSession(true);

        try {
            switch (servletPath) {
                case "/admin/categories":
                    handleCategoriesPost(request, session);
                    response.sendRedirect(request.getContextPath() + "/admin/categories");
                    break;
                case "/admin/menu":
                    handleMenuPost(request, session);
                    response.sendRedirect(request.getContextPath() + "/admin/menu");
                    break;
                case "/admin/tables":
                    handleTablesPost(request, session);
                    response.sendRedirect(request.getContextPath() + "/admin/tables");
                    break;
                case "/admin/users":
                    handleUsersPost(request, session);
                    response.sendRedirect(request.getContextPath() + "/admin/users");
                    break;
                case "/admin/settings":
                    handleSettingsPost(request, session);
                    response.sendRedirect(request.getContextPath() + "/admin/settings");
                    break;
                default:
                    response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
                    break;
            }
        } catch (IllegalArgumentException | SecurityException e) {
            session.setAttribute(AppConstants.SESSION_FLASH_ERROR, e.getMessage());
            response.sendRedirect(request.getContextPath() + servletPath);
        } catch (SQLException e) {
            getServletContext().log("Lỗi cơ sở dữ liệu tại AdminServlet [" + servletPath + "]", e);
            session.setAttribute(AppConstants.SESSION_FLASH_ERROR,
                    "Lỗi hệ thống khi xử lý dữ liệu. Vui lòng thử lại sau.");
            response.sendRedirect(request.getContextPath() + servletPath);
        }
    }

    private void showDashboard(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        LocalDate fromDate = parseDate(request.getParameter("fromDate"), LocalDate.now().withDayOfMonth(1));
        LocalDate toDate = parseDate(request.getParameter("toDate"), LocalDate.now());
        int topLimit = parseInt(request.getParameter("topLimit"), 5);

        try {
            Map<String, Object> data = adminBO.getDashboardData(fromDate, toDate, topLimit);
            for (Map.Entry<String, Object> entry : data.entrySet()) {
                request.setAttribute(entry.getKey(), entry.getValue());
            }
            request.setAttribute("dailyRevenueJson", JsonUtil.toJson(data.get("dailyRevenue")));
        } catch (IllegalArgumentException e) {
            request.getSession(true).setAttribute(AppConstants.SESSION_FLASH_ERROR, e.getMessage());
            Map<String, Object> fallback = adminBO.getDashboardData(
                    LocalDate.now().withDayOfMonth(1), LocalDate.now(), 5);
            for (Map.Entry<String, Object> entry : fallback.entrySet()) {
                request.setAttribute(entry.getKey(), entry.getValue());
            }
            request.setAttribute("dailyRevenueJson", JsonUtil.toJson(fallback.get("dailyRevenue")));
        }

        request.setAttribute("activeAdminMenu", "dashboard");
        request.getRequestDispatcher("/WEB-INF/views/admin/dashboard.jsp").forward(request, response);
    }

    private void showAudit(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        LocalDate fromDate = parseDate(request.getParameter("fromDate"), LocalDate.now().withDayOfMonth(1));
        LocalDate toDate = parseDate(request.getParameter("toDate"), LocalDate.now());
        Integer staffId = parseNullablePositiveInt(request.getParameter("staffId"));
        String orderType = trimParam(request.getParameter("orderType"));
        boolean anomaliesOnly = "1".equals(request.getParameter("anomaliesOnly"))
                || "true".equalsIgnoreCase(request.getParameter("anomaliesOnly"))
                || "on".equalsIgnoreCase(request.getParameter("anomaliesOnly"));

        try {
            Map<String, Object> data = adminBO.getAuditData(fromDate, toDate, staffId, orderType, anomaliesOnly);
            for (Map.Entry<String, Object> entry : data.entrySet()) {
                request.setAttribute(entry.getKey(), entry.getValue());
            }
        } catch (IllegalArgumentException e) {
            request.getSession(true).setAttribute(AppConstants.SESSION_FLASH_ERROR, e.getMessage());
            Map<String, Object> fallback = adminBO.getAuditData(
                    LocalDate.now().withDayOfMonth(1), LocalDate.now(), null, null, false);
            for (Map.Entry<String, Object> entry : fallback.entrySet()) {
                request.setAttribute(entry.getKey(), entry.getValue());
            }
        }

        request.setAttribute("activeAdminMenu", "audit");
        request.getRequestDispatcher("/WEB-INF/views/admin/audit.jsp").forward(request, response);
    }

    private void showCategories(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        String keyword = trimParam(request.getParameter("keyword"));
        List<Category> categories = adminBO.searchCategories(keyword);
        Map<Integer, Integer> menuCounts = adminBO.getCategoryMenuCountMap(categories);

        request.setAttribute("keyword", keyword);
        request.setAttribute("categories", categories);
        request.setAttribute("menuCounts", menuCounts);
        request.setAttribute("activeAdminMenu", "categories");
        request.getRequestDispatcher("/WEB-INF/views/admin/categories.jsp").forward(request, response);
    }

    private void showMenu(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        String keyword = trimParam(request.getParameter("keyword"));
        Integer categoryId = parseNullablePositiveInt(request.getParameter("categoryId"));

        List<Category> categories = adminBO.getAllCategories();
        List<MenuItem> menuItems = adminBO.searchMenuItems(keyword, categoryId);

        request.setAttribute("keyword", keyword);
        request.setAttribute("categoryIdFilter", categoryId);
        request.setAttribute("categories", categories);
        request.setAttribute("menuItems", menuItems);
        request.setAttribute("activeAdminMenu", "menu");
        request.getRequestDispatcher("/WEB-INF/views/admin/menu.jsp").forward(request, response);
    }

    private void showTables(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        String area = trimParam(request.getParameter("area"));
        String status = trimParam(request.getParameter("status"));

        List<String> areas = adminBO.getAllTableAreas();
        List<RestaurantTable> tables = adminBO.searchTables(area, status);
        model.bo.OrderBO orderBO = new model.bo.OrderBO();
        Map<Integer, List<model.bean.Reservation>> tableSchedulesMap = orderBO.getActiveReservationsByTableMap();
        Map<Integer, String> scheduleEndTimeMap = new java.util.LinkedHashMap<>();
        for (List<model.bean.Reservation> resList : tableSchedulesMap.values()) {
            for (model.bean.Reservation r : resList) {
                scheduleEndTimeMap.put(r.getId(), model.bo.OrderBO.formatEndTime(r.getReservationTime(), r.getDurationMinutes()));
            }
        }

        request.setAttribute("areaFilter", area);
        request.setAttribute("statusFilter", status);
        request.setAttribute("areas", areas);
        request.setAttribute("tables", tables);
        request.setAttribute("tableSchedulesMap", tableSchedulesMap);
        request.setAttribute("scheduleEndTimeMap", scheduleEndTimeMap);
        request.setAttribute("activeAdminMenu", "tables");
        request.getRequestDispatcher("/WEB-INF/views/admin/tables.jsp").forward(request, response);
    }

    private void showUsers(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        String keyword = trimParam(request.getParameter("keyword"));
        String roleFilter = trimParam(request.getParameter("role"));

        List<User> users = adminBO.searchUsers(keyword, roleFilter);

        request.setAttribute("keyword", keyword);
        request.setAttribute("roleFilter", roleFilter);
        request.setAttribute("users", users);
        request.setAttribute("activeAdminMenu", "users");
        request.getRequestDispatcher("/WEB-INF/views/admin/users.jsp").forward(request, response);
    }

    private void showSettings(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        Map<String, String> settings = adminBO.getAllSettingsWithDefaults();
        request.setAttribute("settings", settings);
        request.setAttribute("activeAdminMenu", "settings");
        request.getRequestDispatcher("/WEB-INF/views/admin/settings.jsp").forward(request, response);
    }

    private void handleCategoriesPost(HttpServletRequest request, HttpSession session) throws SQLException {
        String action = trimParam(request.getParameter("action"));
        switch (action) {
            case "create": {
                String name = request.getParameter("name");
                String description = request.getParameter("description");
                int displayOrder = parseInt(request.getParameter("displayOrder"), 0);
                boolean active = "1".equals(request.getParameter("active"))
                        || "on".equalsIgnoreCase(request.getParameter("active"))
                        || "true".equalsIgnoreCase(request.getParameter("active"));
                adminBO.createCategory(name, description, displayOrder, active);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã thêm danh mục mới.");
                break;
            }
            case "update": {
                int id = requirePositiveInt(request.getParameter("id"), "ID danh mục không hợp lệ.");
                String name = request.getParameter("name");
                String description = request.getParameter("description");
                int displayOrder = parseInt(request.getParameter("displayOrder"), 0);
                boolean active = "1".equals(request.getParameter("active"))
                        || "on".equalsIgnoreCase(request.getParameter("active"))
                        || "true".equalsIgnoreCase(request.getParameter("active"));
                adminBO.updateCategory(id, name, description, displayOrder, active);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã cập nhật danh mục.");
                break;
            }
            case "toggleActive": {
                int id = requirePositiveInt(request.getParameter("id"), "ID danh mục không hợp lệ.");
                adminBO.toggleCategoryActive(id);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã cập nhật trạng thái hiển thị danh mục.");
                break;
            }
            case "delete": {
                int id = requirePositiveInt(request.getParameter("id"), "ID danh mục không hợp lệ.");
                adminBO.deleteCategory(id);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã xóa danh mục.");
                break;
            }
            default:
                throw new IllegalArgumentException("Thao tác danh mục không hợp lệ.");
        }
    }

    private void handleMenuPost(HttpServletRequest request, HttpSession session)
            throws SQLException, IOException, ServletException {
        String action = trimParam(request.getParameter("action"));
        switch (action) {
            case "create": {
                int categoryId = requirePositiveInt(request.getParameter("categoryId"), "Vui lòng chọn danh mục.");
                String name = request.getParameter("name");
                String description = request.getParameter("description");
                long price = parseLongStrict(request.getParameter("price"), "Giá món ăn không hợp lệ.");
                boolean available = "1".equals(request.getParameter("available"))
                        || "on".equalsIgnoreCase(request.getParameter("available"))
                        || "true".equalsIgnoreCase(request.getParameter("available"));
                Part imagePart = getOptionalPart(request, "imageFile");
                adminBO.createMenuItem(categoryId, name, description, price, available, imagePart);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã thêm món ăn mới.");
                break;
            }
            case "update": {
                int id = requirePositiveInt(request.getParameter("id"), "ID món ăn không hợp lệ.");
                int categoryId = requirePositiveInt(request.getParameter("categoryId"), "Vui lòng chọn danh mục.");
                String name = request.getParameter("name");
                String description = request.getParameter("description");
                long price = parseLongStrict(request.getParameter("price"), "Giá món ăn không hợp lệ.");
                boolean available = "1".equals(request.getParameter("available"))
                        || "on".equalsIgnoreCase(request.getParameter("available"))
                        || "true".equalsIgnoreCase(request.getParameter("available"));
                Part imagePart = getOptionalPart(request, "imageFile");
                adminBO.updateMenuItem(id, categoryId, name, description, price, available, imagePart);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã cập nhật món ăn.");
                break;
            }
            case "toggleAvailable": {
                int id = requirePositiveInt(request.getParameter("id"), "ID món ăn không hợp lệ.");
                adminBO.toggleMenuItemAvailable(id);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã cập nhật trạng thái món ăn.");
                break;
            }
            case "delete": {
                int id = requirePositiveInt(request.getParameter("id"), "ID món ăn không hợp lệ.");
                adminBO.softDeleteMenuItem(id);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã xóa món ăn (ẩn khỏi thực đơn).");
                break;
            }
            default:
                throw new IllegalArgumentException("Thao tác món ăn không hợp lệ.");
        }
    }

    private void handleTablesPost(HttpServletRequest request, HttpSession session) throws SQLException {
        String action = trimParam(request.getParameter("action"));
        switch (action) {
            case "create": {
                String tableCode = request.getParameter("tableCode");
                String area = request.getParameter("area");
                int capacity = parseIntStrict(request.getParameter("capacity"), "Số chỗ ngồi không hợp lệ.");
                adminBO.createTable(tableCode, area, capacity);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã thêm bàn mới.");
                break;
            }
            case "update": {
                int id = requirePositiveInt(request.getParameter("id"), "ID bàn không hợp lệ.");
                String tableCode = request.getParameter("tableCode");
                String area = request.getParameter("area");
                int capacity = parseIntStrict(request.getParameter("capacity"), "Số chỗ ngồi không hợp lệ.");
                boolean active = "1".equals(request.getParameter("active"))
                        || "on".equalsIgnoreCase(request.getParameter("active"))
                        || "true".equalsIgnoreCase(request.getParameter("active"));
                adminBO.updateTable(id, tableCode, area, capacity, active);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã cập nhật thông tin bàn.");
                break;
            }
            case "toggleMaintenance": {
                int id = requirePositiveInt(request.getParameter("id"), "ID bàn không hợp lệ.");
                adminBO.toggleTableMaintenance(id);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã cập nhật trạng thái bảo trì của bàn.");
                break;
            }
            case "delete": {
                int id = requirePositiveInt(request.getParameter("id"), "ID bàn không hợp lệ.");
                adminBO.deleteTable(id);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã xóa bàn.");
                break;
            }
            default:
                throw new IllegalArgumentException("Thao tác bàn ăn không hợp lệ.");
        }
    }

    private void handleUsersPost(HttpServletRequest request, HttpSession session) throws SQLException {
        String action = trimParam(request.getParameter("action"));
        User currentAdmin = (User) session.getAttribute(AppConstants.SESSION_CURRENT_USER);

        switch (action) {
            case "create": {
                String username = request.getParameter("username");
                String password = request.getParameter("password");
                String fullName = request.getParameter("fullName");
                String email = request.getParameter("email");
                String phone = request.getParameter("phone");
                String address = request.getParameter("address");
                String role = request.getParameter("role");
                adminBO.createStaffOrAdmin(username, password, fullName, email, phone, address, role);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã tạo tài khoản mới thành công.");
                break;
            }
            case "changeRole": {
                int userId = requirePositiveInt(request.getParameter("userId"), "ID tài khoản không hợp lệ.");
                String newRole = request.getParameter("role");
                adminBO.changeUserRole(userId, newRole, currentAdmin);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã cập nhật vai trò tài khoản.");
                break;
            }
            case "toggleActive": {
                int userId = requirePositiveInt(request.getParameter("userId"), "ID tài khoản không hợp lệ.");
                adminBO.toggleUserActive(userId, currentAdmin);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã cập nhật trạng thái khóa/mở khóa tài khoản.");
                break;
            }
            default:
                throw new IllegalArgumentException("Thao tác tài khoản không hợp lệ.");
        }
    }

    private void handleSettingsPost(HttpServletRequest request, HttpSession session)
            throws SQLException, IOException, ServletException {
        int depositRate = parseIntStrict(request.getParameter("depositRate"), "Tỷ lệ đặt cọc không hợp lệ.");
        long shippingFee = parseLongStrict(request.getParameter("shippingFee"), "Phí giao hàng không hợp lệ.");
        long freeShippingThreshold = parseLongStrict(
                request.getParameter("freeShippingThreshold"), "Ngưỡng miễn phí giao hàng không hợp lệ.");
        int reservationDurationMinutes = parseIntStrict(
                request.getParameter("reservationDurationMinutes"), "Thời lượng giữ bàn không hợp lệ.");
        String bankName = request.getParameter("bankName");
        String bankAccountNo = request.getParameter("bankAccountNo");
        String bankAccountName = request.getParameter("bankAccountName");
        Part qrPart = getOptionalPart(request, "qrImageFile");

        adminBO.updateSettings(
                depositRate,
                shippingFee,
                freeShippingThreshold,
                reservationDurationMinutes,
                bankName,
                bankAccountNo,
                bankAccountName,
                qrPart
        );
        session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã lưu cấu hình hệ thống.");
    }

    private Part getOptionalPart(HttpServletRequest request, String name)
            throws IOException, ServletException {
        String contentType = request.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("multipart/")) {
            return null;
        }
        return request.getPart(name);
    }

    private String trimParam(String value) {
        return (value == null) ? "" : value.trim();
    }

    private LocalDate parseDate(String value, LocalDate defaultValue) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            return defaultValue;
        }
    }

    private int parseInt(String value, int defaultValue) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private Integer parseNullablePositiveInt(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int requirePositiveInt(String value, String errorMsg) {
        int parsed = parseIntStrict(value, errorMsg);
        if (parsed <= 0) {
            throw new IllegalArgumentException(errorMsg);
        }
        return parsed;
    }

    private int parseIntStrict(String value, String errorMsg) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(errorMsg);
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(errorMsg);
        }
    }

    private long parseLongStrict(String value, String errorMsg) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(errorMsg);
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(errorMsg);
        }
    }
}
