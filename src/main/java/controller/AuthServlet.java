package controller;

import java.io.IOException;
import java.sql.SQLException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.bean.User;
import model.bo.AuthBO;
import util.AppConstants;

/**
 * Controller Đăng nhập / Đăng xuất: /login, /logout
 */
@WebServlet(name = "AuthServlet", urlPatterns = {"/login", "/logout"})
public class AuthServlet extends HttpServlet {

    private final AuthBO authBO = new AuthBO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        if ("/logout".equals(path)) {
            handleLogout(request, response);
            return;
        }

        HttpSession session = request.getSession(false);
        User currentUser = (session != null)
                ? (User) session.getAttribute(AppConstants.SESSION_CURRENT_USER)
                : null;
        if (currentUser != null) {
            if (AppConstants.ROLE_ADMIN.equalsIgnoreCase(currentUser.getRole())) {
                response.sendRedirect(request.getContextPath() + "/admin/dashboard");
                return;
            }
            request.setAttribute("info", "Bạn đang đăng nhập với vai trò " + currentUser.getRole()
                    + ". Khu vực này chỉ dành cho tài khoản ADMIN.");
        }

        request.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        if ("/logout".equals(path)) {
            handleLogout(request, response);
            return;
        }

        String username = request.getParameter("username");
        String password = request.getParameter("password");

        try {
            User user = authBO.login(username, password);
            HttpSession oldSession = request.getSession(false);
            String redirectAfterLogin = null;
            if (oldSession != null) {
                redirectAfterLogin = (String) oldSession.getAttribute(AppConstants.SESSION_REDIRECT_AFTER_LOGIN);
                oldSession.removeAttribute(AppConstants.SESSION_REDIRECT_AFTER_LOGIN);
            }

            HttpSession session = request.getSession(true);
            session.setAttribute(AppConstants.SESSION_CURRENT_USER, user);
            session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS,
                    "Đăng nhập thành công! Xin chào " + user.getFullName() + ".");

            redirectByRole(request, response, user, redirectAfterLogin);
        } catch (IllegalArgumentException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("username", username != null ? username.trim() : "");
            request.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Lỗi kết nối cơ sở dữ liệu khi đăng nhập.", e);
        }
    }

    private void handleLogout(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        HttpSession newSession = request.getSession(true);
        newSession.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Bạn đã đăng xuất thành công.");
        response.sendRedirect(request.getContextPath() + "/login");
    }

    private void redirectByRole(HttpServletRequest request, HttpServletResponse response,
            User user, String redirectAfterLogin) throws IOException {
        String ctx = request.getContextPath();
        if (redirectAfterLogin != null
                && redirectAfterLogin.startsWith("/")
                && !redirectAfterLogin.startsWith("//")) {
            response.sendRedirect(ctx + redirectAfterLogin);
            return;
        }

        String role = user.getRole() != null ? user.getRole().toUpperCase() : "";
        if (AppConstants.ROLE_ADMIN.equals(role)) {
            response.sendRedirect(ctx + "/admin/dashboard");
        } else {
            response.sendRedirect(ctx + "/home");
        }
    }
}
