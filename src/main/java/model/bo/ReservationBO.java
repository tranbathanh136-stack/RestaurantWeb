package model.bo;

import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import model.bean.CartItem;
import model.bean.MenuItem;
import model.bean.Payment;
import model.bean.Reservation;
import model.bean.ReservationItem;
import model.bean.User;
import model.dao.MenuItemDAO;
import model.dao.ReservationDAO;
import util.AppConstants;
import util.DBContext;

public class ReservationBO {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9+\\-\\s]{9,20}$");
    private static final DateTimeFormatter CODE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final MenuItemDAO menuItemDAO = new MenuItemDAO();

    public static class PreorderRequestItem {
        private final int menuItemId;
        private final int quantity;
        private final String itemNote;
        private final String sizeOption;

        public PreorderRequestItem(int menuItemId, int quantity, String itemNote) {
            this(menuItemId, quantity, itemNote, "MEDIUM");
        }

        public PreorderRequestItem(int menuItemId, int quantity, String itemNote, String sizeOption) {
            this.menuItemId = menuItemId;
            this.quantity = quantity;
            this.itemNote = itemNote == null ? "" : itemNote.trim();
            this.sizeOption = OrderBO.isLargeSelection(sizeOption) ? "LARGE" : "MEDIUM";
        }

        public int getMenuItemId() {
            return menuItemId;
        }

        public int getQuantity() {
            return quantity;
        }

        public String getItemNote() {
            return itemNote;
        }

        public String getSizeOption() {
            return sizeOption;
        }

        public static List<PreorderRequestItem> fromCartItems(List<CartItem> cartItems) {
            List<PreorderRequestItem> list = new ArrayList<>();
            if (cartItems == null) {
                return list;
            }
            for (CartItem ci : cartItems) {
                if (ci != null && ci.getMenuItemId() > 0 && ci.getQuantity() > 0) {
                    String size = OrderBO.isLargeSelection(ci.getItemName()) ? "LARGE" : "MEDIUM";
                    list.add(new PreorderRequestItem(ci.getMenuItemId(), ci.getQuantity(), ci.getItemNote(), size));
                }
            }
            return list;
        }
    }

    public Reservation createReservation(User user, Date reservationDate, Time reservationTime,
            int guestCount, String areaPreference, String customerName, String customerPhone,
            String note, List<PreorderRequestItem> preorderItems) throws SQLException {
        if (user == null || !AppConstants.ROLE_USER.equalsIgnoreCase(user.getRole())) {
            throw new IllegalArgumentException("Chỉ tài khoản Khách hàng (USER) mới có quyền đặt bàn.");
        }
        if (reservationDate == null || reservationTime == null) {
            throw new IllegalArgumentException("Vui lòng chọn đầy đủ ngày và giờ đến.");
        }
        LocalDateTime targetDateTime = LocalDateTime.of(
                reservationDate.toLocalDate(),
                reservationTime.toLocalTime());
        if (!targetDateTime.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Ngày giờ đặt bàn phải ở tương lai so với thời điểm hiện tại.");
        }
        if (guestCount < 1 || guestCount > 50) {
            throw new IllegalArgumentException("Số lượng khách phải từ 1 đến 50 người.");
        }

        String cleanName = trimToNull(customerName);
        String cleanPhone = trimToNull(customerPhone);
        String cleanArea = trimToNull(areaPreference);
        if ("Bất kỳ".equalsIgnoreCase(cleanArea)) {
            cleanArea = null;
        }
        String cleanNote = trimToNull(note);

        if (cleanName == null || cleanName.length() > 100) {
            throw new IllegalArgumentException("Tên người nhận bàn không được để trống (tối đa 100 ký tự).");
        }
        if (cleanPhone == null || cleanPhone.length() > 20 || !PHONE_PATTERN.matcher(cleanPhone).matches()) {
            throw new IllegalArgumentException("Số điện thoại liên hệ không hợp lệ (9-20 ký tự số).");
        }
        if (cleanArea != null && cleanArea.length() > 50) {
            throw new IllegalArgumentException("Tên khu vực mong muốn không được vượt quá 50 ký tự.");
        }
        if (cleanNote != null && cleanNote.length() > 1000) {
            throw new IllegalArgumentException("Ghi chú đặt bàn không được vượt quá 1000 ký tự.");
        }

        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Map<String, String> settings = mergeDefaultSettings(reservationDAO.findDepositSettings(conn));
            int depositRate = getDepositRate(settings);
            int durationMinutes = parsePositiveInt(
                    settings.get(AppConstants.SETTING_RESERVATION_DURATION),
                    AppConstants.DEFAULT_RESERVATION_DURATION_MINUTES);

            List<PreorderRequestItem> mergedRequests = mergeDuplicateRequests(preorderItems);
            List<ReservationItem> resolvedItems = new ArrayList<>();
            long preorderSubtotal = 0L;

            for (PreorderRequestItem req : mergedRequests) {
                if (req.getQuantity() <= 0) {
                    throw new IllegalArgumentException("Số lượng món đặt trước phải lớn hơn 0.");
                }
                if (req.getItemNote().length() > 255) {
                    throw new IllegalArgumentException("Ghi chú từng món không được vượt quá 255 ký tự.");
                }

                MenuItem dbItem = menuItemDAO.findById(conn, req.getMenuItemId());
                if (dbItem == null || dbItem.isDeleted() || !dbItem.isAvailable()) {
                    String badName = (dbItem != null) ? dbItem.getName() : ("#" + req.getMenuItemId());
                    throw new IllegalArgumentException("Món \"" + badName + "\" hiện tạm hết hoặc không còn phục vụ.");
                }

                boolean isLarge = OrderBO.isLargeSelection(req.getSizeOption()) && OrderBO.supportsSizeOption(dbItem);
                long unitPrice = OrderBO.resolveUnitPrice(dbItem, isLarge);
                String displayName = OrderBO.resolveDisplayName(dbItem, isLarge);
                long lineTotal = unitPrice * req.getQuantity();

                ReservationItem resItem = new ReservationItem();
                resItem.setMenuItemId(dbItem.getId());
                resItem.setItemName(displayName);
                resItem.setUnitPrice(unitPrice);
                resItem.setQuantity(req.getQuantity());
                resItem.setItemNote(req.getItemNote().isEmpty() ? null : req.getItemNote());
                resItem.setLineTotal(lineTotal);

                resolvedItems.add(resItem);
                preorderSubtotal += lineTotal;
            }

            boolean hasPreorder = !resolvedItems.isEmpty();
            long depositRequired = hasPreorder ? calculateDepositAmount(preorderSubtotal, depositRate) : 0L;
            String depositStatus = (hasPreorder && depositRequired > 0) ? "UNPAID" : "NOT_REQUIRED";

            Reservation reservation = new Reservation();
            reservation.setReservationCode(generateCode("RES"));
            reservation.setUserId(user.getId());
            reservation.setTableId(null);
            reservation.setReservationDate(reservationDate);
            reservation.setReservationTime(reservationTime);
            reservation.setDurationMinutes(durationMinutes);
            reservation.setGuestCount(guestCount);
            reservation.setAreaPreference(cleanArea);
            reservation.setCustomerName(cleanName);
            reservation.setCustomerPhone(cleanPhone);
            reservation.setNote(cleanNote);
            reservation.setHasPreorder(hasPreorder);
            reservation.setPreorderSubtotal(preorderSubtotal);
            reservation.setDepositRequired(depositRequired);
            reservation.setDepositPaid(0L);
            reservation.setDepositStatus(depositStatus);
            reservation.setStatus("PENDING");
            reservation.setHandledBy(null);

            int reservationId = reservationDAO.insert(conn, reservation);
            if (reservationId <= 0) {
                throw new SQLException("Không thể tạo phiếu đặt bàn mới.");
            }

            for (ReservationItem resItem : resolvedItems) {
                resItem.setReservationId(reservationId);
                reservationDAO.insertItem(conn, resItem);
            }

            conn.commit();
            return reservationDAO.findById(reservationId);
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public Payment submitDepositProof(int reservationId, int userId, String transferReference) throws SQLException {
        String cleanRef = trimToNull(transferReference);
        if (cleanRef == null || cleanRef.length() < 3 || cleanRef.length() > 100) {
            throw new IllegalArgumentException("Mã tham chiếu giao dịch chuyển khoản phải dài 3-100 ký tự.");
        }

        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Reservation res = reservationDAO.findById(conn, reservationId);
            if (res == null || res.getUserId() != userId) {
                throw new IllegalArgumentException("Không tìm thấy phiếu đặt bàn thuộc tài khoản của bạn.");
            }
            if (!res.isHasPreorder() || res.getDepositRequired() <= 0) {
                throw new IllegalArgumentException("Phiếu đặt bàn này không yêu cầu đặt cọc.");
            }
            if (!"PENDING".equals(res.getStatus())) {
                throw new IllegalArgumentException("Chỉ có thể gửi xác nhận cọc khi phiếu đặt bàn đang chờ duyệt.");
            }
            if (!"UNPAID".equals(res.getDepositStatus())) {
                throw new IllegalArgumentException("Tiền cọc của phiếu đặt bàn này đã được xử lý trước đó.");
            }

            Payment payment = new Payment();
            payment.setPaymentCode(generateCode("PAY"));
            payment.setPaymentPurpose("DEPOSIT");
            payment.setReservationId(res.getId());
            payment.setOrderId(null);
            payment.setPaymentMethod("BANK_TRANSFER");
            payment.setAmount(res.getDepositRequired());
            payment.setTransferReference(cleanRef);
            payment.setStatus("PENDING");

            reservationDAO.insertDepositPayment(conn, payment);
            conn.commit();
            return payment;
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public void cancelReservationByUser(int reservationId, int userId) throws SQLException {
        Connection conn = null;
        try {
            conn = DBContext.getConnection();
            conn.setAutoCommit(false);

            Reservation res = reservationDAO.findById(conn, reservationId);
            if (res == null || res.getUserId() != userId) {
                throw new IllegalArgumentException("Không tìm thấy phiếu đặt bàn thuộc tài khoản của bạn.");
            }
            if (!"PENDING".equals(res.getStatus())) {
                throw new IllegalArgumentException(
                        "Chỉ có thể tự hủy phiếu đặt bàn khi đang ở trạng thái Chờ duyệt (PENDING).");
            }

            boolean updated = reservationDAO.cancelByUser(conn, reservationId, userId);
            if (!updated) {
                throw new IllegalArgumentException("Không thể hủy phiếu đặt bàn này. Vui lòng thử lại.");
            }
            conn.commit();
        } catch (SQLException | RuntimeException e) {
            DBContext.rollbackQuietly(conn);
            throw e;
        } finally {
            DBContext.closeQuietly(conn);
        }
    }

    public List<Reservation> getReservationsByUser(int userId, String statusFilter) throws SQLException {
        return reservationDAO.findByUserId(userId, statusFilter);
    }

    public Reservation getReservationDetailForUser(int reservationId, int userId) throws SQLException {
        Reservation res = reservationDAO.findById(reservationId);
        if (res == null || res.getUserId() != userId) {
            return null;
        }
        return res;
    }

    public List<ReservationItem> getReservationItems(int reservationId) throws SQLException {
        return reservationDAO.findItemsByReservationId(reservationId);
    }

    public Payment getLatestDepositPayment(int reservationId) throws SQLException {
        return reservationDAO.findLatestDepositPayment(reservationId);
    }

    public List<Payment> getDepositPayments(int reservationId) throws SQLException {
        return reservationDAO.findDepositPaymentsByReservationId(reservationId);
    }

    public Map<String, String> getDepositSettings() throws SQLException {
        return mergeDefaultSettings(reservationDAO.findDepositSettings());
    }

    public int getDepositRate(Map<String, String> settings) {
        if (settings == null) {
            return AppConstants.DEFAULT_DEPOSIT_RATE;
        }
        return parsePositiveInt(settings.get(AppConstants.SETTING_DEPOSIT_RATE), AppConstants.DEFAULT_DEPOSIT_RATE);
    }

    public long calculateDepositAmount(long preorderSubtotal, int depositRate) {
        if (preorderSubtotal <= 0 || depositRate <= 0) {
            return 0L;
        }
        return Math.round(preorderSubtotal * depositRate / 100.0);
    }

    private List<PreorderRequestItem> mergeDuplicateRequests(List<PreorderRequestItem> preorderItems) {
        Map<String, PreorderRequestItem> merged = new LinkedHashMap<>();
        if (preorderItems == null) {
            return new ArrayList<>();
        }
        for (PreorderRequestItem item : preorderItems) {
            if (item == null || item.getMenuItemId() <= 0 || item.getQuantity() <= 0) {
                continue;
            }
            String key = item.getMenuItemId() + "|" + item.getSizeOption() + "|" + item.getItemNote();
            PreorderRequestItem existing = merged.get(key);
            if (existing == null) {
                merged.put(key, new PreorderRequestItem(
                        item.getMenuItemId(), item.getQuantity(), item.getItemNote(), item.getSizeOption()));
            } else {
                merged.put(key, new PreorderRequestItem(
                        item.getMenuItemId(),
                        existing.getQuantity() + item.getQuantity(),
                        item.getItemNote(),
                        item.getSizeOption()));
            }
        }
        return new ArrayList<>(merged.values());
    }

    private Map<String, String> mergeDefaultSettings(Map<String, String> dbSettings) {
        Map<String, String> result = new LinkedHashMap<>();
        result.put(AppConstants.SETTING_DEPOSIT_RATE, String.valueOf(AppConstants.DEFAULT_DEPOSIT_RATE));
        result.put(AppConstants.SETTING_RESERVATION_DURATION,
                String.valueOf(AppConstants.DEFAULT_RESERVATION_DURATION_MINUTES));
        result.put(AppConstants.SETTING_BANK_NAME, "Vietcombank");
        result.put(AppConstants.SETTING_BANK_ACCOUNT_NO, "0123456789");
        result.put(AppConstants.SETTING_BANK_ACCOUNT_NAME, "NHA HANG VIET ORDER");
        result.put(AppConstants.SETTING_BANK_QR_IMAGE, "/assets/images/default-qr.svg");
        if (dbSettings != null) {
            result.putAll(dbSettings);
        }
        return result;
    }

    private int parsePositiveInt(String raw, int fallback) {
        if (raw == null || raw.trim().isEmpty()) {
            return fallback;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private String generateCode(String prefix) {
        String datePart = LocalDate.now().format(CODE_DATE_FORMAT);
        int randomPart = ThreadLocalRandom.current().nextInt(1000, 10000);
        return prefix + "-" + datePart + "-" + randomPart;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
