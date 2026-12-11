package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import model.bean.Category;
import model.bean.MenuItem;
import model.dao.CategoryDAO;
import model.dao.MenuItemDAO;

@WebServlet(name = "HomeServlet", urlPatterns = {"", "/home", "/about"})
public class HomeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final int FEATURED_LIMIT = 8;

    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final MenuItemDAO menuItemDAO = new MenuItemDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String servletPath = request.getServletPath();

        if ("/about".equals(servletPath)) {
            request.setAttribute("pageTitle", "Giới thiệu & Nhóm thực hiện — Nhà hàng Web Order");
            request.getRequestDispatcher("/WEB-INF/views/customer/about.jsp").forward(request, response);
            return;
        }

        try {
            List<Category> categories = categoryDAO.findAllActive();
            List<MenuItem> featuredItems = menuItemDAO.findFeatured(FEATURED_LIMIT);

            request.setAttribute("categories", categories);
            request.setAttribute("featuredItems", featuredItems);
            request.setAttribute("pageTitle", "Trang chủ — Nhà hàng Web Order");
            request.getRequestDispatcher("/WEB-INF/views/customer/home.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Không thể tải dữ liệu trang chủ.", e);
        }
    }
}
