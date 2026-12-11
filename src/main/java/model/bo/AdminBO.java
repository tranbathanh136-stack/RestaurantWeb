package model.bo;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.servlet.http.Part;
import model.bean.Category;
import model.bean.MenuItem;
import model.bean.RestaurantTable;
import model.bean.User;
import model.dao.CategoryDAO;
import model.dao.DashboardDAO;
import model.dao.MenuItemDAO;
import model.dao.SettingDAO;
import model.dao.TableDAO;
import model.dao.UserDAO;
import util.AppConstants;
import util.FileUploadUtil;
import util.PasswordUtil;

public class AdminBO {

    private static final String DEFAULT_DISH_IMAGE = "/assets/images/default-dish.svg";
    private static final String DEFAULT_QR_IMAGE = "/assets/images/default-qr.svg";
    private static final Set<String> VALID_ROLES = new HashSet<>(Arrays.asList(
            AppConstants.ROLE_USER, AppConstants.ROLE_STAFF, AppConstants.ROLE_ADMIN
    ));

    private final DashboardDAO dashboardDAO = new DashboardDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final MenuItemDAO menuItemDAO = new MenuItemDAO();
    private final TableDAO tableDAO = new TableDAO();
    private final UserDAO userDAO = new UserDAO();
    private final SettingDAO settingDAO = new SettingDAO();

    public Map<String, Object> getDashboardData(LocalDate fromDate, LocalDate toDate, int topLimit)
            throws SQLException {
        if (fromDate == null) {
            fromDate = LocalDate.now().withDayOfMonth(1);
        }
        if (toDate == null) {
            toDate = LocalDate.now();
        }
        if (fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("Ngày bắt đầu không được lớn hơn ngày kết thúc.");
        }
        int safeLimit = (topLimit == 10) ? 10 : 5;

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("fromDate", fromDate.toString());
        data.put("toDate", toDate.toString());
        data.put("topLimit", safeLimit);
        data.put("summary", dashboardDAO.getSummary(fromDate, toDate));
        data.put("dailyRevenue", dashboardDAO.getDailyRevenue(fromDate, toDate));
        data.put("channels", dashboardDAO.getChannelBreakdown(fromDate, toDate));
        data.put("topItems", dashboardDAO.getTopSellingItems(fromDate, toDate, safeLimit));
        return data;
    }

    public Map<String, Object> getAuditData(LocalDate fromDate, LocalDate toDate,
            Integer staffId, String orderType, boolean anomaliesOnly) throws SQLException {
        if (fromDate == null) {
            fromDate = LocalDate.now().withDayOfMonth(1);
        }
        if (toDate == null) {
            toDate = LocalDate.now();
        }
        if (fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("Ngày bắt đầu không được lớn hơn ngày kết thúc.");
        }

        List<DashboardDAO.StaffAuditSummary> staffSummaries = dashboardDAO.getStaffAuditSummaries(fromDate, toDate);
        List<DashboardDAO.OrderAuditRow> orderAudits = dashboardDAO.getOrderAuditRows(
                fromDate, toDate, staffId, orderType, anomaliesOnly);
        List<DashboardDAO.ReservationAuditRow> reservationAudits = dashboardDAO.getReservationAuditRows(
                fromDate, toDate, staffId, anomaliesOnly);

        int anomalyTotal = 0;
        for (DashboardDAO.OrderAuditRow r : orderAudits) {
            if (r.isAnomaly()) {
                anomalyTotal++;
            }
        }
        for (DashboardDAO.ReservationAuditRow r : reservationAudits) {
            if (r.isAnomaly()) {
                anomalyTotal++;
            }
        }

        long totalVerifiedMoney = 0L;
        for (DashboardDAO.StaffAuditSummary s : staffSummaries) {
            if (staffId == null || staffId == s.getStaffId()) {
                totalVerifiedMoney += s.getPaymentsVerifiedAmount();
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("fromDate", fromDate.toString());
        data.put("toDate", toDate.toString());
        data.put("staffIdFilter", staffId);
        data.put("orderTypeFilter", orderType);
        data.put("anomaliesOnly", anomaliesOnly);
        data.put("staffSummaries", staffSummaries);
        data.put("orderAudits", orderAudits);
        data.put("reservationAudits", reservationAudits);
        data.put("anomalyTotal", anomalyTotal);
        data.put("totalVerifiedMoney", totalVerifiedMoney);
        return data;
    }

    public List<Category> searchCategories(String keyword) throws SQLException {
        return categoryDAO.search(keyword, false);
    }

    public Map<Integer, Integer> getCategoryMenuCountMap(List<Category> categories) throws SQLException {
        Map<Integer, Integer> map = new LinkedHashMap<>();
        for (Category c : categories) {
            map.put(c.getId(), categoryDAO.countMenuItems(c.getId()));
        }
        return map;
    }

    public void createCategory(String name, String description, int displayOrder, boolean active)
            throws SQLException {
        String cleanName = requireText(name, "Tên danh mục không được để trống.", 100);
        if (displayOrder < 0) {
            throw new IllegalArgumentException("Thứ tự hiển thị phải >= 0.");
        }
        if (categoryDAO.existsByName(cleanName, null)) {
            throw new IllegalArgumentException("Tên danh mục \"" + cleanName + "\" đã tồn tại.");
        }
        Category c = new Category();
        c.setName(cleanName);
        c.setDescription(trimToNull(description, 255));
        c.setDisplayOrder(displayOrder);
        c.setActive(active);
        categoryDAO.insert(c);
    }

    public void updateCategory(int id, String name, String description, int displayOrder, boolean active)
            throws SQLException {
        Category existing = categoryDAO.findById(id);
        if (existing == null) {
            throw new IllegalArgumentException("Không tìm thấy danh mục cần sửa.");
        }
        String cleanName = requireText(name, "Tên danh mục không được để trống.", 100);
        if (displayOrder < 0) {
            throw new IllegalArgumentException("Thứ tự hiển thị phải >= 0.");
        }
        if (categoryDAO.existsByName(cleanName, id)) {
            throw new IllegalArgumentException("Tên danh mục \"" + cleanName + "\" đã tồn tại.");
        }
        existing.setName(cleanName);
        existing.setDescription(trimToNull(description, 255));
        existing.setDisplayOrder(displayOrder);
        existing.setActive(active);
        categoryDAO.update(existing);
    }

    public void toggleCategoryActive(int id) throws SQLException {
        Category existing = categoryDAO.findById(id);
        if (existing == null) {
            throw new IllegalArgumentException("Không tìm thấy danh mục.");
        }
        categoryDAO.updateActive(id, !existing.isActive());
    }

    public void deleteCategory(int id) throws SQLException {
        Category existing = categoryDAO.findById(id);
        if (existing == null) {
            throw new IllegalArgumentException("Không tìm thấy danh mục cần xóa.");
        }
        if (categoryDAO.countMenuItems(id) > 0) {
            throw new IllegalArgumentException("Không thể xóa danh mục đang có món ăn.");
        }
        if (categoryDAO.countAllMenuItemsIncludingDeleted(id) > 0) {
            throw new IllegalArgumentException(
                    "Không thể xóa vĩnh viễn danh mục vì vẫn còn món ăn cũ tham chiếu trong lịch sử hóa đơn. Hãy tắt hiển thị thay vì xóa.");
        }
        categoryDAO.delete(id);
    }

    public List<MenuItem> searchMenuItems(String keyword, Integer categoryId) throws SQLException {
        return menuItemDAO.search(keyword, categoryId, false);
    }

    public List<Category> getAllCategories() throws SQLException {
        return categoryDAO.findAll(false);
    }

    public void createMenuItem(int categoryId, String name, String description, long price,
            boolean available, Part imagePart) throws SQLException, IOException {
        if (categoryDAO.findById(categoryId) == null) {
            throw new IllegalArgumentException("Danh mục món ăn không hợp lệ.");
        }
        String cleanName = requireText(name, "Tên món ăn không được để trống.", 150);
        if (price < 0) {
            throw new IllegalArgumentException("Giá món ăn phải >= 0.");
        }

        String imageUrl = DEFAULT_DISH_IMAGE;
        if (imagePart != null && imagePart.getSize() > 0) {
            imageUrl = FileUploadUtil.saveImage(imagePart, "menu");
        }

        MenuItem item = new MenuItem();
        item.setCategoryId(categoryId);
        item.setName(cleanName);
        item.setDescription(trimToNull(description, 2000));
        item.setPrice(price);
        item.setImageUrl(imageUrl);
        item.setAvailable(available);
        menuItemDAO.insert(item);
    }

    public void updateMenuItem(int id, int categoryId, String name, String description, long price,
            boolean available, Part imagePart) throws SQLException, IOException {
        MenuItem existing = menuItemDAO.findById(id);
        if (existing == null) {
            throw new IllegalArgumentException("Không tìm thấy món ăn cần cập nhật.");
        }
        if (categoryDAO.findById(categoryId) == null) {
            throw new IllegalArgumentException("Danh mục món ăn không hợp lệ.");
        }
        String cleanName = requireText(name, "Tên món ăn không được để trống.", 150);
        if (price < 0) {
            throw new IllegalArgumentException("Giá món ăn phải >= 0.");
        }

        String imageUrl = existing.getImageUrl();
        if (imagePart != null && imagePart.getSize() > 0) {
            imageUrl = FileUploadUtil.saveImage(imagePart, "menu");
        }
        if (imageUrl == null || imageUrl.trim().isEmpty()) {
            imageUrl = DEFAULT_DISH_IMAGE;
        }

        existing.setCategoryId(categoryId);
        existing.setName(cleanName);
        existing.setDescription(trimToNull(description, 2000));
        existing.setPrice(price);
        existing.setImageUrl(imageUrl);
        existing.setAvailable(available);
        menuItemDAO.update(existing);
    }

    public void toggleMenuItemAvailable(int id) throws SQLException {
        MenuItem existing = menuItemDAO.findById(id);
        if (existing == null) {
            throw new IllegalArgumentException("Không tìm thấy món ăn.");
        }
        menuItemDAO.updateAvailability(id, !existing.isAvailable());
    }

    public void softDeleteMenuItem(int id) throws SQLException {
        if (menuItemDAO.findById(id) == null) {
            throw new IllegalArgumentException("Không tìm thấy món ăn cần xóa.");
        }
        menuItemDAO.softDelete(id);
    }

    public List<RestaurantTable> searchTables(String area, String status) throws SQLException {
        return tableDAO.search(area, status, null, false);
    }

    public List<String> getAllTableAreas() throws SQLException {
        return tableDAO.findAllAreas();
    }

    public void createTable(String tableCode, String area, int capacity) throws SQLException {
        String cleanCode = requireText(tableCode, "Mã bàn không được để trống.", 20).toUpperCase();
        String cleanArea = requireText(area, "Khu vực không được để trống.", 50);
        if (capacity <= 0) {
            throw new IllegalArgumentException("Số chỗ ngồi phải lớn hơn 0.");
        }
        if (tableDAO.existsByTableCode(cleanCode, null)) {
            throw new IllegalArgumentException("Mã bàn \"" + cleanCode + "\" đã tồn tại.");
        }

        RestaurantTable table = new RestaurantTable();
        table.setTableCode(cleanCode);
        table.setArea(cleanArea);
        table.setCapacity(capacity);
        table.setStatus("AVAILABLE");
        table.setActive(true);
        tableDAO.insert(table);
    }

    public void updateTable(int id, String tableCode, String area, int capacity, boolean active)
            throws SQLException {
        RestaurantTable existing = tableDAO.findById(id);
        if (existing == null) {
            throw new IllegalArgumentException("Không tìm thấy bàn cần sửa.");
        }
        String cleanCode = requireText(tableCode, "Mã bàn không được để trống.", 20).toUpperCase();
        String cleanArea = requireText(area, "Khu vực không được để trống.", 50);
        if (capacity <= 0) {
            throw new IllegalArgumentException("Số chỗ ngồi phải lớn hơn 0.");
        }
        if (tableDAO.existsByTableCode(cleanCode, id)) {
            throw new IllegalArgumentException("Mã bàn \"" + cleanCode + "\" đã tồn tại.");
        }
        if (!active && ("OCCUPIED".equals(existing.getStatus()) || tableDAO.hasOpenUsage(id))) {
            throw new IllegalArgumentException("Bàn đang có khách hoặc có lịch đặt đã duyệt, không thể ngừng kích hoạt.");
        }

        existing.setTableCode(cleanCode);
        existing.setArea(cleanArea);
        existing.setCapacity(capacity);
        existing.setActive(active);
        tableDAO.update(existing);
    }

    public void toggleTableMaintenance(int id) throws SQLException {
        RestaurantTable existing = tableDAO.findById(id);
        if (existing == null) {
            throw new IllegalArgumentException("Không tìm thấy bàn.");
        }
        if ("MAINTENANCE".equals(existing.getStatus())) {
            tableDAO.updateStatus(id, "AVAILABLE");
            return;
        }
        if ("OCCUPIED".equals(existing.getStatus()) || tableDAO.hasOpenUsage(id)) {
            throw new IllegalArgumentException("Bàn đang có khách hoặc có lịch đặt đã duyệt, không thể bật chế độ Bảo trì.");
        }
        tableDAO.updateStatus(id, "MAINTENANCE");
    }

    public void deleteTable(int id) throws SQLException {
        RestaurantTable existing = tableDAO.findById(id);
        if (existing == null) {
            throw new IllegalArgumentException("Không tìm thấy bàn cần xóa.");
        }
        if ("OCCUPIED".equals(existing.getStatus()) || tableDAO.hasOpenUsage(id)) {
            throw new IllegalArgumentException("Không thể xóa bàn đang có khách hoặc có lịch đặt đã duyệt.");
        }
        try {
            tableDAO.delete(id);
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException(
                    "Bàn này đã gắn với hóa đơn/lịch đặt trong lịch sử nên không thể xóa khỏi DB. Hãy bật chế độ Bảo trì thay thế.");
        }
    }

    public List<User> searchUsers(String keyword, String roleFilter) throws SQLException {
        return userDAO.search(keyword, roleFilter);
    }

    public void createStaffOrAdmin(String username, String rawPassword, String fullName,
            String email, String phone, String address, String role) throws SQLException {
        String cleanUsername = requireText(username, "Username không được để trống.", 50);
        if (!cleanUsername.matches("^[a-zA-Z0-9_.-]{3,50}$")) {
            throw new IllegalArgumentException("Username chỉ gồm chữ, số, dấu '.', '_', '-' (từ 3-50 ký tự).");
        }
        if (rawPassword == null || rawPassword.length() < 6) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự.");
        }
        String cleanFullName = requireText(fullName, "Họ tên không được để trống.", 100);
        String cleanEmail = requireText(email, "Email không được để trống.", 100);
        if (!cleanEmail.contains("@")) {
            throw new IllegalArgumentException("Email không hợp lệ.");
        }
        String cleanPhone = requireText(phone, "Số điện thoại không được để trống.", 20);

        String targetRole = (role != null) ? role.trim().toUpperCase() : "";
        if (!AppConstants.ROLE_STAFF.equals(targetRole) && !AppConstants.ROLE_ADMIN.equals(targetRole)) {
            throw new IllegalArgumentException("Chỉ được tạo mới tài khoản vai trò STAFF hoặc ADMIN.");
        }
        if (userDAO.existsByUsername(cleanUsername)) {
            throw new IllegalArgumentException("Username \"" + cleanUsername + "\" đã tồn tại.");
        }
        if (userDAO.existsByEmail(cleanEmail, null)) {
            throw new IllegalArgumentException("Email \"" + cleanEmail + "\" đã được sử dụng.");
        }

        User user = new User();
        user.setUsername(cleanUsername);
        user.setPasswordHash(PasswordUtil.hashPassword(rawPassword));
        user.setFullName(cleanFullName);
        user.setEmail(cleanEmail);
        user.setPhone(cleanPhone);
        user.setAddress(trimToNull(address, 255));
        user.setRole(targetRole);
        user.setActive(true);
        userDAO.insert(user);
    }

    public void changeUserRole(int targetUserId, String newRole, User currentAdmin) throws SQLException {
        if (currentAdmin != null && targetUserId == currentAdmin.getId()) {
            throw new IllegalArgumentException("Không được phép tự thay đổi hoặc tự hạ quyền tài khoản đang đăng nhập.");
        }
        String normalizedRole = (newRole != null) ? newRole.trim().toUpperCase() : "";
        if (!VALID_ROLES.contains(normalizedRole)) {
            throw new IllegalArgumentException("Vai trò không hợp lệ.");
        }
        if (userDAO.findById(targetUserId) == null) {
            throw new IllegalArgumentException("Không tìm thấy tài khoản.");
        }
        userDAO.updateRole(targetUserId, normalizedRole);
    }

    public void toggleUserActive(int targetUserId, User currentAdmin) throws SQLException {
        if (currentAdmin != null && targetUserId == currentAdmin.getId()) {
            throw new IllegalArgumentException("Không được phép tự khóa tài khoản đang đăng nhập.");
        }
        User target = userDAO.findById(targetUserId);
        if (target == null) {
            throw new IllegalArgumentException("Không tìm thấy tài khoản.");
        }
        userDAO.updateActive(targetUserId, !target.isActive());
    }

    public Map<String, String> getAllSettingsWithDefaults() throws SQLException {
        Map<String, String> settings = settingDAO.findAllAsMap();
        settings.putIfAbsent(AppConstants.SETTING_DEPOSIT_RATE, String.valueOf(AppConstants.DEFAULT_DEPOSIT_RATE));
        settings.putIfAbsent(AppConstants.SETTING_SHIPPING_FEE, String.valueOf(AppConstants.DEFAULT_SHIPPING_FEE));
        settings.putIfAbsent(AppConstants.SETTING_FREE_SHIPPING_THRESHOLD,
                String.valueOf(AppConstants.DEFAULT_FREE_SHIPPING_THRESHOLD));
        settings.putIfAbsent(AppConstants.SETTING_RESERVATION_DURATION,
                String.valueOf(AppConstants.DEFAULT_RESERVATION_DURATION_MINUTES));
        settings.putIfAbsent(AppConstants.SETTING_BANK_NAME, "");
        settings.putIfAbsent(AppConstants.SETTING_BANK_ACCOUNT_NO, "");
        settings.putIfAbsent(AppConstants.SETTING_BANK_ACCOUNT_NAME, "");
        settings.putIfAbsent(AppConstants.SETTING_BANK_QR_IMAGE, DEFAULT_QR_IMAGE);
        return settings;
    }

    public void updateSettings(int depositRate, long shippingFee, long freeShippingThreshold,
            int reservationDurationMinutes, String bankName, String bankAccountNo,
            String bankAccountName, Part qrPart) throws SQLException, IOException {
        if (depositRate < 0 || depositRate > 100) {
            throw new IllegalArgumentException("Tỷ lệ đặt cọc phải nằm trong khoảng 0% - 100%.");
        }
        if (shippingFee < 0) {
            throw new IllegalArgumentException("Phí giao hàng phải >= 0.");
        }
        if (freeShippingThreshold < 0) {
            throw new IllegalArgumentException("Ngưỡng miễn phí giao hàng phải >= 0.");
        }
        if (reservationDurationMinutes <= 0) {
            throw new IllegalArgumentException("Thời lượng giữ bàn phải > 0 phút.");
        }

        String cleanBankName = requireText(bankName, "Tên ngân hàng không được để trống.", 100);
        String cleanAccountNo = requireText(bankAccountNo, "Số tài khoản không được để trống.", 50);
        String cleanAccountName = requireText(bankAccountName, "Tên chủ tài khoản không được để trống.", 100);

        String qrImage = settingDAO.getValue(AppConstants.SETTING_BANK_QR_IMAGE);
        if (qrPart != null && qrPart.getSize() > 0) {
            qrImage = FileUploadUtil.saveImage(qrPart, "qr");
        }
        if (qrImage == null || qrImage.trim().isEmpty()) {
            qrImage = DEFAULT_QR_IMAGE;
        }

        Map<String, String> values = new LinkedHashMap<>();
        values.put(AppConstants.SETTING_DEPOSIT_RATE, String.valueOf(depositRate));
        values.put(AppConstants.SETTING_SHIPPING_FEE, String.valueOf(shippingFee));
        values.put(AppConstants.SETTING_FREE_SHIPPING_THRESHOLD, String.valueOf(freeShippingThreshold));
        values.put(AppConstants.SETTING_RESERVATION_DURATION, String.valueOf(reservationDurationMinutes));
        values.put(AppConstants.SETTING_BANK_NAME, cleanBankName);
        values.put(AppConstants.SETTING_BANK_ACCOUNT_NO, cleanAccountNo);
        values.put(AppConstants.SETTING_BANK_ACCOUNT_NAME, cleanAccountName);
        values.put(AppConstants.SETTING_BANK_QR_IMAGE, qrImage);

        settingDAO.updateSettings(values);
    }

    private String requireText(String input, String errorMsg, int maxLen) {
        if (input == null || input.trim().isEmpty()) {
            throw new IllegalArgumentException(errorMsg);
        }
        String trimmed = input.trim();
        if (trimmed.length() > maxLen) {
            return trimmed.substring(0, maxLen);
        }
        return trimmed;
    }

    private String trimToNull(String input, int maxLen) {
        if (input == null) {
            return null;
        }
        String trimmed = input.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.length() > maxLen ? trimmed.substring(0, maxLen) : trimmed;
    }
}
