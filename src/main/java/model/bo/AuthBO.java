package model.bo;

import java.sql.SQLException;
import model.bean.User;
import model.dao.UserDAO;
import util.PasswordUtil;

/**
 * Nghiệp vụ Đăng nhập / Xác thực tài khoản (FR-02).
 */
public class AuthBO {

    private final UserDAO userDAO = new UserDAO();

    public User login(String usernameOrEmail, String rawPassword) throws SQLException {
        if (usernameOrEmail == null || usernameOrEmail.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập tên đăng nhập hoặc email.");
        }
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập mật khẩu.");
        }

        User user = userDAO.findByUsernameOrEmail(usernameOrEmail.trim());
        if (user == null || !PasswordUtil.verifyPassword(rawPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Tên đăng nhập hoặc mật khẩu không đúng.");
        }
        if (!user.isActive()) {
            throw new IllegalArgumentException("Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên.");
        }
        return user;
    }
}
