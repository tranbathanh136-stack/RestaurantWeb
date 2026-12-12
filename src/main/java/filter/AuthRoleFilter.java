package filter;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Locale;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.bean.User;
import model.bo.AuthBO;
import util.AppConstants;
import util.JsonUtil;

public class AuthRoleFilter implements Filter {

    private final AuthBO authBO = new AuthBO();

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {

    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String contextPath = request.getContextPath();
        String uri = request.getRequestURI();
        String path = uri.substring(contextPath.length());
        if (path.isEmpty()) {
            path = "/";
        }

        if (isStaticPath(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = request.getSession(false);
        User currentUser = (session != null)
                ? (User) session.getAttribute(AppConstants.SESSION_CURRENT_USER)
                : null;
        boolean isApi = path.startsWith("/api/");

        if (currentUser != null && !"/logout".equals(path)) {
            User freshUser;
            try {
                freshUser = authBO.getUserById(currentUser.getId());
            } catch (SQLException e) {
                throw new ServletException("Lỗi xác thực phiên người dùng.", e);
            }
            if (freshUser == null || !freshUser.isActive()) {
                session.invalidate();
                if (isApi) {
                    JsonUtil.writeError(response, HttpServletResponse.SC_UNAUTHORIZED,
                            "Tài khoản của bạn đã bị khóa hoặc không còn tồn tại.");
                    return;
                }
                request.getSession(true).setAttribute(AppConstants.SESSION_FLASH_ERROR,
                        "Tài khoản của bạn đã bị khóa. Vui lòng liên hệ quản trị viên.");
                response.sendRedirect(request.getContextPath() + "/login");
                return;
            }
            session.setAttribute(AppConstants.SESSION_CURRENT_USER, freshUser);
            currentUser = freshUser;
            if (AppConstants.ROLE_STAFF.equalsIgnoreCase(freshUser.getRole())
                    || AppConstants.ROLE_ADMIN.equalsIgnoreCase(freshUser.getRole())) {
                session.removeAttribute(AppConstants.SESSION_CART);
            }
        }

        if (isPublicPath(path)) {
            chain.doFilter(request, response);
            return;
        }

        String role = (currentUser != null && currentUser.getRole() != null)
                ? currentUser.getRole().toUpperCase(Locale.ROOT)
                : null;

        if (isCartPath(path)) {
            if (role == null || AppConstants.ROLE_USER.equals(role)) {
                chain.doFilter(request, response);
                return;
            }
            handleForbidden(request, response, isApi);
            return;
        }

        if (isProtectedPath(path)) {
            if (currentUser == null) {
                handleUnauthenticated(request, response, isApi, path);
                return;
            }

            if (path.equals("/logout") || path.equals("/profile") || path.equals("/invoice")) {
                chain.doFilter(request, response);
                return;
            }

            if (isUserOnlyPath(path)) {
                if (AppConstants.ROLE_USER.equals(role)) {
                    chain.doFilter(request, response);
                } else {
                    handleForbidden(request, response, isApi);
                }
                return;
            }

            if (isStaffPath(path)) {
                if (AppConstants.ROLE_STAFF.equals(role) || AppConstants.ROLE_ADMIN.equals(role)) {
                    chain.doFilter(request, response);
                } else {
                    handleForbidden(request, response, isApi);
                }
                return;
            }

            if (isAdminPath(path)) {
                if (AppConstants.ROLE_ADMIN.equals(role)) {
                    chain.doFilter(request, response);
                } else {
                    handleForbidden(request, response, isApi);
                }
                return;
            }
        }

        chain.doFilter(request, response);
    }

    private boolean isStaticPath(String path) {
        return path.startsWith("/assets/")
                || path.startsWith("/uploads/");
    }

    private boolean isPublicPath(String path) {
        return path.equals("/")
                || path.equals("/home")
                || path.equals("/about")
                || path.equals("/menu")
                || path.equals("/menu/detail")
                || path.equals("/login")
                || path.equals("/register");
    }

    private boolean isCartPath(String path) {
        return path.equals("/cart")
                || path.equals("/api/cart")
                || path.startsWith("/api/cart/");
    }

    private boolean isUserOnlyPath(String path) {
        return path.equals("/checkout")
                || path.equals("/reservation")
                || path.startsWith("/reservation/")
                || path.equals("/orders")
                || path.startsWith("/orders/");
    }

    private boolean isStaffPath(String path) {
        return path.equals("/staff")
                || path.startsWith("/staff/")
                || path.equals("/api/staff")
                || path.startsWith("/api/staff/");
    }

    private boolean isAdminPath(String path) {
        return path.equals("/admin") || path.startsWith("/admin/");
    }

    private boolean isProtectedPath(String path) {
        return path.equals("/logout")
                || path.equals("/profile")
                || path.equals("/invoice")
                || isUserOnlyPath(path)
                || isStaffPath(path)
                || isAdminPath(path);
    }

    private void handleUnauthenticated(HttpServletRequest request, HttpServletResponse response,
                                       boolean isApi, String path) throws IOException {
        if (isApi) {
            JsonUtil.writeError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Phiên đăng nhập đã hết hạn hoặc chưa đăng nhập.");
            return;
        }

        HttpSession session = request.getSession(true);
        if ("GET".equalsIgnoreCase(request.getMethod())) {
            String query = request.getQueryString();
            String target = (query != null && !query.isEmpty()) ? (path + "?" + query) : path;
            session.setAttribute(AppConstants.SESSION_REDIRECT_AFTER_LOGIN, target);
        }
        response.sendRedirect(request.getContextPath() + "/login");
    }

    private void handleForbidden(HttpServletRequest request, HttpServletResponse response,
                                 boolean isApi) throws IOException, ServletException {
        if (isApi) {
            JsonUtil.writeError(response, HttpServletResponse.SC_FORBIDDEN,
                    "Bạn không có quyền truy cập chức năng này.");
            return;
        }
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/WEB-INF/views/shared/error-403.jsp").forward(request, response);
    }

    @Override
    public void destroy() {

    }
}
