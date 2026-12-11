package controller;

import java.io.IOException;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Time;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.bean.CartItem;
import model.bean.MenuItem;
import model.bean.Payment;
import model.bean.Reservation;
import model.bean.ReservationItem;
import model.bean.User;
import model.bo.ReservationBO;
import model.dao.CategoryDAO;
import model.dao.MenuItemDAO;
import util.AppConstants;

@WebServlet(name = "ReservationServlet", urlPatterns = {"/reservation", "/reservation/*"})
public class ReservationServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final ReservationBO reservationBO = new ReservationBO();
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final MenuItemDAO menuItemDAO = new MenuItemDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User currentUser = getCurrentUser(request);
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String pathInfo = normalizePathInfo(request.getPathInfo());
        try {
            switch (pathInfo) {
                case "/create":
                    showCreateForm(request, response);
                    break;
                case "/list":
                    showMyReservations(request, response, currentUser);
                    break;
                case "/detail":
                    handleDetailRedirect(request, response, currentUser);
                    break;
                default:
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    break;
            }
        } catch (SQLException e) {
            throw new ServletException("Không thể tải dữ liệu đặt bàn.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User currentUser = getCurrentUser(request);
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String pathInfo = normalizePathInfo(request.getPathInfo());
        switch (pathInfo) {
            case "/create":
                handleCreate(request, response, currentUser);
                break;
            case "/deposit":
                handleSubmitDeposit(request, response, currentUser);
                break;
            case "/cancel":
                handleCancel(request, response, currentUser);
                break;
            default:
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                break;
        }
    }

    @SuppressWarnings("unchecked")
    private void showCreateForm(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        loadCreateFormReferenceData(request);

        HttpSession session = request.getSession(false);
        if ("1".equals(request.getParameter("fromCart")) && session != null) {
            Object cartObj = session.getAttribute(AppConstants.SESSION_CART);
            if (cartObj instanceof List<?>) {
                request.setAttribute("prefillCartItems", (List<CartItem>) cartObj);
                request.setAttribute("fromCart", true);
            }
        }

        request.setAttribute("pageTitle", "Đặt bàn trước — Nhà hàng Web Order");
        request.getRequestDispatcher("/WEB-INF/views/customer/reservation-form.jsp").forward(request, response);
    }

    private void showMyReservations(HttpServletRequest request, HttpServletResponse response, User currentUser)
            throws SQLException, ServletException, IOException {
        String rawStatus = request.getParameter("status");
        String selectedStatus = (rawStatus != null && !rawStatus.trim().isEmpty())
                ? rawStatus.trim().toUpperCase()
                : null;
        Integer highlightId = parsePositiveInt(request.getParameter("highlightId"));

        List<Reservation> reservations = reservationBO.getReservationsByUser(currentUser.getId(), selectedStatus);
        Map<Integer, List<ReservationItem>> itemsMap = new LinkedHashMap<>();
        Map<Integer, Payment> latestPaymentMap = new LinkedHashMap<>();
        Map<Integer, String> endTimeMap = new LinkedHashMap<>();

        for (Reservation r : reservations) {
            endTimeMap.put(r.getId(), model.bo.OrderBO.formatEndTime(r.getReservationTime(), r.getDurationMinutes()));
            itemsMap.put(r.getId(), reservationBO.getReservationItems(r.getId()));
            if (r.isHasPreorder()) {
                latestPaymentMap.put(r.getId(), reservationBO.getLatestDepositPayment(r.getId()));
            }
        }

        Map<String, String> depositSettings = reservationBO.getDepositSettings();
        int depositRate = reservationBO.getDepositRate(depositSettings);

        request.setAttribute("reservations", reservations);
        request.setAttribute("itemsMap", itemsMap);
        request.setAttribute("latestPaymentMap", latestPaymentMap);
        request.setAttribute("endTimeMap", endTimeMap);
        request.setAttribute("depositSettings", depositSettings);
        request.setAttribute("depositRate", depositRate);
        request.setAttribute("selectedStatus", selectedStatus);
        request.setAttribute("highlightId", highlightId);
        request.setAttribute("pageTitle", "Lịch đặt bàn của tôi — Nhà hàng Web Order");
        request.getRequestDispatcher("/WEB-INF/views/customer/my-reservations.jsp").forward(request, response);
    }

    private void handleDetailRedirect(HttpServletRequest request, HttpServletResponse response, User currentUser)
            throws SQLException, IOException {
        Integer id = parsePositiveInt(request.getParameter("id"));
        if (id == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        Reservation res = reservationBO.getReservationDetailForUser(id, currentUser.getId());
        if (res == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.sendRedirect(request.getContextPath() + "/reservation/list?highlightId=" + res.getId());
    }

    private void handleCreate(HttpServletRequest request, HttpServletResponse response, User currentUser)
            throws ServletException, IOException {
        String rawDate = request.getParameter("reservationDate");
        String rawTime = request.getParameter("reservationTime");
        String rawGuestCount = request.getParameter("guestCount");
        String areaPreference = request.getParameter("areaPreference");
        String customerName = request.getParameter("customerName");
        String customerPhone = request.getParameter("customerPhone");
        String note = request.getParameter("note");
        boolean enablePreorder = isTruthy(request.getParameter("enablePreorder"));
        boolean fromCart = "1".equals(request.getParameter("fromCart"));

        List<ReservationBO.PreorderRequestItem> preorderItems = enablePreorder
                ? parsePreorderItems(request)
                : new ArrayList<>();

        try {
            Date reservationDate = parseDate(rawDate);
            Time reservationTime = parseTime(rawTime);
            Integer guestCount = parsePositiveInt(rawGuestCount);
            if (guestCount == null) {
                throw new IllegalArgumentException("Số lượng khách không hợp lệ.");
            }

            Reservation created = reservationBO.createReservation(
                    currentUser,
                    reservationDate,
                    reservationTime,
                    guestCount,
                    areaPreference,
                    customerName,
                    customerPhone,
                    note,
                    preorderItems);

            HttpSession session = request.getSession(true);
            if (fromCart && created.isHasPreorder()) {
                session.removeAttribute(AppConstants.SESSION_CART);
            }

            String successMessage = created.isHasPreorder()
                    ? String.format(
                            "Đặt bàn %s thành công! Vui lòng chuyển khoản cọc %,dđ và gửi mã giao dịch để nhân viên xác nhận.",
                            created.getReservationCode(), created.getDepositRequired())
                    : String.format(
                            "Đặt bàn %s thành công! Nhân viên sẽ sớm duyệt và gán bàn phù hợp cho bạn.",
                            created.getReservationCode());
            session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, successMessage);
            response.sendRedirect(request.getContextPath() + "/reservation/list?highlightId=" + created.getId());
        } catch (IllegalArgumentException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("reservationDate", rawDate);
            request.setAttribute("reservationTime", rawTime);
            request.setAttribute("guestCount", rawGuestCount);
            request.setAttribute("areaPreference", areaPreference);
            request.setAttribute("customerName", customerName);
            request.setAttribute("customerPhone", customerPhone);
            request.setAttribute("note", note);
            request.setAttribute("enablePreorder", enablePreorder);
            request.setAttribute("fromCart", fromCart);
            request.setAttribute("submittedPreorderItems", preorderItems);
            request.setAttribute("pageTitle", "Đặt bàn trước — Nhà hàng Web Order");
            try {
                loadCreateFormReferenceData(request);
            } catch (SQLException sqlEx) {
                throw new ServletException("Không thể tải lại dữ liệu biểu mẫu đặt bàn.", sqlEx);
            }
            request.getRequestDispatcher("/WEB-INF/views/customer/reservation-form.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Lỗi hệ thống khi tạo phiếu đặt bàn.", e);
        }
    }

    private void handleSubmitDeposit(HttpServletRequest request, HttpServletResponse response, User currentUser)
            throws ServletException, IOException {
        HttpSession session = request.getSession(true);
        Integer reservationId = parsePositiveInt(request.getParameter("reservationId"));
        String transferReference = request.getParameter("transferReference");

        if (reservationId == null) {
            session.setAttribute(AppConstants.SESSION_FLASH_ERROR, "Mã phiếu đặt bàn không hợp lệ.");
            response.sendRedirect(request.getContextPath() + "/reservation/list");
            return;
        }

        try {
            reservationBO.submitDepositProof(reservationId, currentUser.getId(), transferReference);
            session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS,
                    "Đã gửi thông tin chuyển khoản tiền cọc. Nhân viên sẽ kiểm tra và xác nhận trong ít phút.");
        } catch (IllegalArgumentException e) {
            session.setAttribute(AppConstants.SESSION_FLASH_ERROR, e.getMessage());
        } catch (SQLException e) {
            throw new ServletException("Lỗi hệ thống khi gửi minh chứng chuyển khoản cọc.", e);
        }

        response.sendRedirect(request.getContextPath() + "/reservation/list?highlightId=" + reservationId);
    }

    private void handleCancel(HttpServletRequest request, HttpServletResponse response, User currentUser)
            throws ServletException, IOException {
        HttpSession session = request.getSession(true);
        Integer reservationId = parsePositiveInt(request.getParameter("reservationId"));

        if (reservationId == null) {
            session.setAttribute(AppConstants.SESSION_FLASH_ERROR, "Mã phiếu đặt bàn không hợp lệ.");
            response.sendRedirect(request.getContextPath() + "/reservation/list");
            return;
        }

        try {
            reservationBO.cancelReservationByUser(reservationId, currentUser.getId());
            session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, "Đã hủy phiếu đặt bàn thành công.");
        } catch (IllegalArgumentException e) {
            session.setAttribute(AppConstants.SESSION_FLASH_ERROR, e.getMessage());
        } catch (SQLException e) {
            throw new ServletException("Lỗi hệ thống khi hủy phiếu đặt bàn.", e);
        }

        response.sendRedirect(request.getContextPath() + "/reservation/list");
    }

    private void loadCreateFormReferenceData(HttpServletRequest request) throws SQLException {
        List<MenuItem> availableMenuItems = menuItemDAO.findAllAvailable();
        Map<String, String> depositSettings = reservationBO.getDepositSettings();
        int depositRate = reservationBO.getDepositRate(depositSettings);

        request.setAttribute("categories", categoryDAO.findAllActive());
        request.setAttribute("availableMenuItems", availableMenuItems);
        request.setAttribute("depositSettings", depositSettings);
        request.setAttribute("depositRate", depositRate);
    }

    private List<ReservationBO.PreorderRequestItem> parsePreorderItems(HttpServletRequest request) {
        String[] itemIds = request.getParameterValues("preorderItemId");
        String[] qtys = request.getParameterValues("preorderQty");
        String[] notes = request.getParameterValues("preorderNote");
        String[] sizes = request.getParameterValues("preorderSize");

        List<ReservationBO.PreorderRequestItem> list = new ArrayList<>();
        if (itemIds == null || qtys == null) {
            return list;
        }

        int len = Math.min(itemIds.length, qtys.length);
        for (int i = 0; i < len; i++) {
            Integer itemId = parsePositiveInt(itemIds[i]);
            Integer qty = parsePositiveInt(qtys[i]);
            if (itemId != null && qty != null) {
                String itemNote = (notes != null && i < notes.length) ? notes[i] : "";
                String itemSize = (sizes != null && i < sizes.length) ? sizes[i] : "MEDIUM";
                list.add(new ReservationBO.PreorderRequestItem(itemId, qty, itemNote, itemSize));
            }
        }
        return list;
    }

    private User getCurrentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return (session != null) ? (User) session.getAttribute(AppConstants.SESSION_CURRENT_USER) : null;
    }

    private String normalizePathInfo(String pathInfo) {
        if (pathInfo == null || pathInfo.trim().isEmpty() || "/".equals(pathInfo.trim())) {
            return "/list";
        }
        return pathInfo.trim();
    }

    private Date parseDate(String rawDate) {
        if (rawDate == null || rawDate.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn ngày đặt bàn.");
        }
        try {
            return Date.valueOf(rawDate.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Định dạng ngày đặt bàn không hợp lệ.");
        }
    }

    private Time parseTime(String rawTime) {
        if (rawTime == null || rawTime.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn giờ đến.");
        }
        String trimmed = rawTime.trim();
        if (trimmed.length() == 5) {
            trimmed = trimmed + ":00";
        }
        try {
            return Time.valueOf(trimmed);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Định dạng giờ đến không hợp lệ.");
        }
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

    private boolean isTruthy(String raw) {
        if (raw == null) {
            return false;
        }
        String val = raw.trim();
        return "1".equals(val) || "true".equalsIgnoreCase(val) || "on".equalsIgnoreCase(val);
    }
}
