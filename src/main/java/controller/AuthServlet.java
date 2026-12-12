package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Locale;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.bean.User;
import model.bo.AuthBO;
import util.AppConstants;

@WebServlet(name = "AuthServlet", urlPatterns = {"/login", "/register", "/logout", "/profile"})
public class AuthServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final AuthBO authBO = new AuthBO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        HttpSession session = request.getSession(false);
        User currentUser = (session != null)
                ? (User) session.getAttribute(AppConstants.SESSION_CURRENT_USER)
                : null;

        if ("/logout".equals(path)) {
            if (session != null) {
                session.invalidate();
            }
            response.sendRedirect(request.getContextPath() + "/home");
            return;
        }

        if ("/login".equals(path)) {
            if (currentUser != null) {
                response.sendRedirect(request.getContextPath() + authBO.getDefaultLandingPath(currentUser));
                return;
            }
            request.setAttribute("pageTitle", "Đăng nhập — Nhà hàng Web Order");
            request.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(request, response);
            return;
        }

        if ("/register".equals(path)) {
            if (currentUser != null) {
                response.sendRedirect(request.getContextPath() + authBO.getDefaultLandingPath(currentUser));
                return;
            }
            request.setAttribute("pageTitle", "Đăng ký tài khoản — Nhà hàng Web Order");
            request.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(request, response);
            return;
        }

        if ("/profile".equals(path)) {
            if (currentUser == null) {
                response.sendRedirect(request.getContextPath() + "/login");
                return;
            }
            try {
                User freshUser = authBO.getUserById(currentUser.getId());
                if (freshUser == null) {
                    session.invalidate();
                    response.sendRedirect(request.getContextPath() + "/login");
                    return;
                }
                session.setAttribute(AppConstants.SESSION_CURRENT_USER, freshUser);
                request.setAttribute("profileUser", freshUser);
                request.setAttribute("pageTitle", "Hồ sơ cá nhân — Nhà hàng Web Order");
                request.getRequestDispatcher("/WEB-INF/views/auth/profile.jsp").forward(request, response);
            } catch (SQLException e) {
                throw new ServletException("Không thể tải thông tin hồ sơ.", e);
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();

        if ("/logout".equals(path)) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            response.sendRedirect(request.getContextPath() + "/home");
            return;
        }

        if ("/login".equals(path)) {
            handleLogin(request, response);
            return;
        }

        if ("/register".equals(path)) {
            handleRegister(request, response);
            return;
        }

        if ("/profile".equals(path)) {
            handleProfilePost(request, response);
        }
    }

    private void handleLogin(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String identifier = request.getParameter("identifier");
        if (identifier == null) {
            identifier = request.getParameter("username");
        }
        String password = request.getParameter("password");

        try {
            User loggedIn = authBO.login(identifier, password);
            HttpSession session = request.getSession(true);
            request.changeSessionId();
            session.setAttribute(AppConstants.SESSION_CURRENT_USER, loggedIn);

            String role = loggedIn.getRole() == null ? "" : loggedIn.getRole().toUpperCase(Locale.ROOT);
            if (AppConstants.ROLE_STAFF.equals(role) || AppConstants.ROLE_ADMIN.equals(role)) {
                session.removeAttribute(AppConstants.SESSION_CART);
            }

            String redirectTarget = (String) session.getAttribute(AppConstants.SESSION_REDIRECT_AFTER_LOGIN);
            session.removeAttribute(AppConstants.SESSION_REDIRECT_AFTER_LOGIN);

            String targetPath;
            if (isSafeCompatibleRedirect(redirectTarget, role)) {
                targetPath = redirectTarget;
            } else {
                targetPath = authBO.getDefaultLandingPath(loggedIn);
            }
            response.sendRedirect(request.getContextPath() + targetPath);
        } catch (IllegalArgumentException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("identifier", identifier != null ? identifier.trim() : "");
            request.setAttribute("pageTitle", "Đăng nhập — Nhà hàng Web Order");
            request.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Lỗi hệ thống khi đăng nhập.", e);
        }
    }

    private void handleRegister(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");
        String fullName = request.getParameter("fullName");
        String email = request.getParameter("email");
        String phone = request.getParameter("phone");
        String address = request.getParameter("address");

        try {
            authBO.register(username, password, confirmPassword, fullName, email, phone, address);
            request.getSession(true).setAttribute(
                    AppConstants.SESSION_FLASH_SUCCESS,
                    "Đăng ký tài khoản thành công! Vui lòng đăng nhập để tiếp tục.");
            response.sendRedirect(request.getContextPath() + "/login");
        } catch (IllegalArgumentException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("username", username != null ? username.trim() : "");
            request.setAttribute("fullName", fullName != null ? fullName.trim() : "");
            request.setAttribute("email", email != null ? email.trim() : "");
            request.setAttribute("phone", phone != null ? phone.trim() : "");
            request.setAttribute("address", address != null ? address.trim() : "");
            request.setAttribute("pageTitle", "Đăng ký tài khoản — Nhà hàng Web Order");
            request.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Lỗi hệ thống khi đăng ký tài khoản.", e);
        }
    }

    private void handleProfilePost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null)
                ? (User) session.getAttribute(AppConstants.SESSION_CURRENT_USER)
                : null;
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String action = request.getParameter("action");
        try {
            if ("changePassword".equals(action)) {
                String currentPassword = request.getParameter("currentPassword");
                String newPassword = request.getParameter("newPassword");
                String confirmPassword = request.getParameter("confirmPassword");
                authBO.changePassword(currentUser.getId(), currentPassword, newPassword, confirmPassword);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đổi mật khẩu thành công.");
            } else {
                String fullName = request.getParameter("fullName");
                String phone = request.getParameter("phone");
                String address = request.getParameter("address");
                User updated = authBO.updateProfile(currentUser.getId(), fullName, phone, address);
                session.setAttribute(AppConstants.SESSION_CURRENT_USER, updated);
                session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Cập nhật thông tin hồ sơ thành công.");
            }
        } catch (IllegalArgumentException e) {
            session.setAttribute(AppConstants.SESSION_FLASH_ERROR, e.getMessage());
        } catch (SQLException e) {
            throw new ServletException("Lỗi hệ thống khi cập nhật hồ sơ.", e);
        }

        response.sendRedirect(request.getContextPath() + "/profile");
    }

    private boolean isSafeCompatibleRedirect(String target, String role) {
        if (target == null || target.isEmpty() || !target.startsWith("/") || target.startsWith("//")) {
            return false;
        }
        String lower = target.toLowerCase(Locale.ROOT);
        if (lower.startsWith("/api/")) {
            return false;
        }
        if (AppConstants.ROLE_USER.equals(role)) {
            return !lower.startsWith("/staff") && !lower.startsWith("/admin");
        }
        if (AppConstants.ROLE_STAFF.equals(role)) {
            return !lower.startsWith("/admin")
                    && !lower.startsWith("/cart")
                    && !lower.startsWith("/checkout")
                    && !lower.startsWith("/reservation")
                    && !lower.startsWith("/orders");
        }
        if (AppConstants.ROLE_ADMIN.equals(role)) {
            return !lower.startsWith("/cart")
                    && !lower.startsWith("/checkout")
                    && !lower.startsWith("/reservation")
                    && !lower.startsWith("/orders");
        }
        return false;
    }
}
