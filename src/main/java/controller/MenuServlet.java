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
import model.bean.Category;
import model.bean.MenuItem;
import model.dao.CategoryDAO;
import model.dao.MenuItemDAO;
import util.JsonUtil;

@WebServlet(name = "MenuServlet", urlPatterns = {"/menu", "/menu/detail"})
public class MenuServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final int DEFAULT_PAGE_SIZE = 9;
    private static final int MAX_PAGE_SIZE = 48;
    private static final int RELATED_LIMIT = 4;

    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final MenuItemDAO menuItemDAO = new MenuItemDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String servletPath = request.getServletPath();
        try {
            if ("/menu/detail".equals(servletPath)) {
                handleDetail(request, response);
            } else {
                handleList(request, response);
            }
        } catch (SQLException e) {
            if ("json".equalsIgnoreCase(request.getParameter("format"))) {
                JsonUtil.writeError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "Lỗi hệ thống khi tải thực đơn.");
                return;
            }
            throw new ServletException("Không thể tải dữ liệu thực đơn.", e);
        }
    }

    private void handleDetail(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        Integer id = parsePositiveInt(request.getParameter("id"));
        if (id == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        MenuItem dish = menuItemDAO.findById(id);
        if (dish == null || dish.isDeleted()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        List<MenuItem> relatedItems = menuItemDAO.findRelatedByCategory(
                dish.getCategoryId(), dish.getId(), RELATED_LIMIT);

        request.setAttribute("dish", dish);
        request.setAttribute("relatedItems", relatedItems);
        request.setAttribute("pageTitle", dish.getName() + " — Thực đơn");
        request.getRequestDispatcher("/WEB-INF/views/customer/dish-detail.jsp").forward(request, response);
    }

    private void handleList(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        String rawKeyword = request.getParameter("keyword");
        String keyword = (rawKeyword != null && !rawKeyword.trim().isEmpty()) ? rawKeyword.trim() : null;
        Integer categoryId = parsePositiveInt(request.getParameter("categoryId"));
        Long minPrice = parseNonNegativeLong(request.getParameter("minPrice"));
        Long maxPrice = parseNonNegativeLong(request.getParameter("maxPrice"));
        boolean onlyAvailable = isTruthy(request.getParameter("onlyAvailable"));

        Integer parsedSize = parsePositiveInt(request.getParameter("pageSize"));
        int pageSize = (parsedSize != null) ? Math.min(parsedSize, MAX_PAGE_SIZE) : DEFAULT_PAGE_SIZE;

        Integer parsedPage = parsePositiveInt(request.getParameter("page"));
        int requestedPage = (parsedPage != null) ? parsedPage : 1;

        boolean invalidPriceRange = (minPrice != null && maxPrice != null && minPrice > maxPrice);
        String priceRangeError = invalidPriceRange
                ? "Khoảng giá không hợp lệ: \"Giá từ\" không được lớn hơn \"Đến giá\"."
                : null;

        if ("json".equalsIgnoreCase(request.getParameter("format")) && invalidPriceRange) {
            JsonUtil.writeError(response, HttpServletResponse.SC_BAD_REQUEST, priceRangeError);
            return;
        }

        int totalItems = invalidPriceRange ? 0 : menuItemDAO.countSearch(keyword, categoryId, minPrice, maxPrice, onlyAvailable);
        int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / pageSize));
        int currentPage = Math.min(requestedPage, totalPages);

        List<MenuItem> menuItems = invalidPriceRange
                ? java.util.Collections.emptyList()
                : menuItemDAO.search(keyword, categoryId, minPrice, maxPrice, onlyAvailable, currentPage, pageSize);

        if ("json".equalsIgnoreCase(request.getParameter("format"))) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("success", true);
            payload.put("items", menuItems);
            payload.put("page", currentPage);
            payload.put("pageSize", pageSize);
            payload.put("totalItems", totalItems);
            payload.put("totalPages", totalPages);
            JsonUtil.writeJson(response, HttpServletResponse.SC_OK, payload);
            return;
        }

        List<Category> categories = categoryDAO.findAllActive();

        request.setAttribute("categories", categories);
        request.setAttribute("menuItems", menuItems);
        request.setAttribute("keyword", keyword);
        request.setAttribute("selectedCategoryId", categoryId);
        request.setAttribute("minPrice", minPrice);
        request.setAttribute("maxPrice", maxPrice);
        request.setAttribute("onlyAvailable", onlyAvailable);
        request.setAttribute("priceRangeError", priceRangeError);
        request.setAttribute("currentPage", currentPage);
        request.setAttribute("pageSize", pageSize);
        request.setAttribute("totalPages", totalPages);
        request.setAttribute("totalItems", totalItems);
        request.setAttribute("pageTitle", "Thực đơn — Nhà hàng Web Order");
        request.getRequestDispatcher("/WEB-INF/views/customer/menu.jsp").forward(request, response);
    }

    private Integer parsePositiveInt(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Long parseNonNegativeLong(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            long val = Long.parseLong(raw.trim());
            return val >= 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean isTruthy(String raw) {
        if (raw == null) {
            return false;
        }
        String val = raw.trim();
        return "1".equals(val) || "true".equalsIgnoreCase(val) || "on".equalsIgnoreCase(val);
    }
}
