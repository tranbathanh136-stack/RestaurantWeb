package model.bo;

import java.sql.SQLException;
import java.util.Locale;
import java.util.regex.Pattern;
import model.bean.User;
import model.dao.UserDAO;
import util.AppConstants;
import util.PasswordUtil;

public class AuthBO {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]{3,50}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9+\\-\\s]{9,20}$");

    private final UserDAO userDAO = new UserDAO();

    public User register(String username, String plainPassword, String confirmPassword,
            String fullName, String email, String phone, String address) throws SQLException {
        String cleanUsername = trimToNull(username);
        String cleanFullName = trimToNull(fullName);
        String cleanEmail = trimToNull(email);
        if (cleanEmail != null) {
            cleanEmail = cleanEmail.toLowerCase(Locale.ROOT);
        }
        String cleanPhone = trimToNull(phone);
        String cleanAddress = trimToNull(address);

        if (cleanUsername == null || !USERNAME_PATTERN.matcher(cleanUsername).matches()) {
            throw new IllegalArgumentException(
                    "Tên đăng nhập phải dài 3-50 ký tự và chỉ gồm chữ cái, số, dấu chấm (.), gạch dưới (_), gạch ngang (-).");
        }
        validateNewPassword(plainPassword, confirmPassword);
        validateProfileFields(cleanFullName, cleanPhone, cleanAddress);
        if (cleanEmail == null || cleanEmail.length() > 100 || !EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            throw new IllegalArgumentException("Địa chỉ email không hợp lệ (tối đa 100 ký tự).");
        }

        if (userDAO.existsByUsername(cleanUsername)) {
            throw new IllegalArgumentException("Tên đăng nhập đã được sử dụng. Vui lòng chọn tên khác.");
        }
        if (userDAO.existsByEmail(cleanEmail)) {
            throw new IllegalArgumentException("Email đã được đăng ký cho tài khoản khác.");
        }

        User user = new User();
        user.setUsername(cleanUsername);
        user.setPasswordHash(PasswordUtil.hashPassword(plainPassword));
        user.setFullName(cleanFullName);
        user.setEmail(cleanEmail);
        user.setPhone(cleanPhone);
        user.setAddress(cleanAddress);
        user.setRole(AppConstants.ROLE_USER);
        user.setActive(true);

        userDAO.insert(user);
        return sanitizeForSession(user);
    }

    public User login(String identifier, String plainPassword) throws SQLException {
        String cleanIdentifier = trimToNull(identifier);
        if (cleanIdentifier == null || plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ tên đăng nhập/email và mật khẩu.");
        }

        User user = userDAO.findByUsernameOrEmail(cleanIdentifier);
        if (user == null || !PasswordUtil.verifyPassword(plainPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Tên đăng nhập/email hoặc mật khẩu không chính xác.");
        }
        if (!user.isActive()) {
            throw new IllegalArgumentException("Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên.");
        }
        return sanitizeForSession(user);
    }

    public User getUserById(int userId) throws SQLException {
        if (userId <= 0) {
            return null;
        }
        return sanitizeForSession(userDAO.findById(userId));
    }

    public User updateProfile(int userId, String fullName, String phone, String address) throws SQLException {
        String cleanFullName = trimToNull(fullName);
        String cleanPhone = trimToNull(phone);
        String cleanAddress = trimToNull(address);

        validateProfileFields(cleanFullName, cleanPhone, cleanAddress);

        User existing = userDAO.findById(userId);
        if (existing == null || !existing.isActive()) {
            throw new IllegalArgumentException("Tài khoản không tồn tại hoặc đã bị khóa.");
        }

        userDAO.updateProfile(userId, cleanFullName, cleanPhone, cleanAddress);
        return sanitizeForSession(userDAO.findById(userId));
    }

    public void changePassword(int userId, String currentPassword, String newPassword, String confirmPassword)
            throws SQLException {
        if (currentPassword == null || currentPassword.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập mật khẩu hiện tại.");
        }
        validateNewPassword(newPassword, confirmPassword);
        if (currentPassword.equals(newPassword)) {
            throw new IllegalArgumentException("Mật khẩu mới phải khác mật khẩu hiện tại.");
        }

        User existing = userDAO.findById(userId);
        if (existing == null || !existing.isActive()) {
            throw new IllegalArgumentException("Tài khoản không tồn tại hoặc đã bị khóa.");
        }
        if (!PasswordUtil.verifyPassword(currentPassword, existing.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác.");
        }

        String newHash = PasswordUtil.hashPassword(newPassword);
        userDAO.updatePasswordHash(userId, newHash);
    }

    public String getDefaultLandingPath(User user) {
        if (user == null || user.getRole() == null) {
            return "/home";
        }
        String role = user.getRole().toUpperCase(Locale.ROOT);
        if (AppConstants.ROLE_ADMIN.equals(role)) {
            return "/admin/dashboard";
        }
        if (AppConstants.ROLE_STAFF.equals(role)) {
            return "/staff/tables";
        }
        return "/home";
    }

    private void validateNewPassword(String password, String confirmPassword) {
        if (password == null || password.length() < 6 || password.length() > 100) {
            throw new IllegalArgumentException("Mật khẩu phải có độ dài từ 6 đến 100 ký tự.");
        }
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
        }
    }

    private void validateProfileFields(String fullName, String phone, String address) {
        if (fullName == null || fullName.length() > 100) {
            throw new IllegalArgumentException("Họ và tên không được để trống (tối đa 100 ký tự).");
        }
        if (phone == null || phone.length() > 20 || !PHONE_PATTERN.matcher(phone).matches()) {
            throw new IllegalArgumentException("Số điện thoại không hợp lệ (9-20 ký tự số).");
        }
        if (address != null && address.length() > 255) {
            throw new IllegalArgumentException("Địa chỉ không được vượt quá 255 ký tự.");
        }
    }

    private User sanitizeForSession(User user) {
        if (user == null) {
            return null;
        }
        user.setPasswordHash(null);
        return user;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
