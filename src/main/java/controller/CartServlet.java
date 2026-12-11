package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import model.bean.CartItem;
import model.bean.MenuItem;
import model.bo.OrderBO;
import model.dao.MenuItemDAO;
import model.dao.ReservationDAO;
import util.AppConstants;
import util.JsonUtil;

@WebServlet(name = "CartServlet", urlPatterns = {"/cart", "/api/cart", "/api/cart/*"})
public class CartServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final int MAX_ITEM_QTY = 99;
    private static final int MAX_NOTE_LENGTH = 255;

    private final MenuItemDAO menuItemDAO = new MenuItemDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        boolean isApi = "/api/cart".equals(request.getServletPath());
        HttpSession session = request.getSession(true);
        List<CartItem> cart = getOrCreateCart(session);

        try {
            Set<Integer> unavailableItemIds = syncCartWithDatabase(cart);
            session.setAttribute(AppConstants.SESSION_CART, cart);

            int totalItems = calculateTotalItems(cart);
            long subtotal = calculateSubtotal(cart);

            if (isApi) {
                Map<String, Object> payload = buildCartPayload("Tải giỏ hàng thành công.", cart, totalItems, subtotal);
                payload.put("unavailableItemIds", unavailableItemIds);
                JsonUtil.writeJson(response, HttpServletResponse.SC_OK, payload);
                return;
            }

            Map<String, String> settings = reservationDAO.findDepositSettings();
            long shippingFee = parseNonNegativeLong(
                    settings.get(AppConstants.SETTING_SHIPPING_FEE), AppConstants.DEFAULT_SHIPPING_FEE);
            long freeShippingThreshold = parseNonNegativeLong(
                    settings.get(AppConstants.SETTING_FREE_SHIPPING_THRESHOLD),
                    AppConstants.DEFAULT_FREE_SHIPPING_THRESHOLD);

            request.setAttribute("cartItems", cart);
            request.setAttribute("cartTotalItems", totalItems);
            request.setAttribute("cartSubtotal", subtotal);
            request.setAttribute("unavailableItemIds", unavailableItemIds);
            request.setAttribute("shippingFee", shippingFee);
            request.setAttribute("freeShippingThreshold", freeShippingThreshold);
            request.setAttribute("pageTitle", "Giỏ hàng — Nhà hàng Web Order");
            request.getRequestDispatcher("/WEB-INF/views/customer/cart.jsp").forward(request, response);
        } catch (SQLException e) {
            if (isApi) {
                JsonUtil.writeError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "Lỗi hệ thống khi tải giỏ hàng.");
                return;
            }
            throw new ServletException("Không thể tải giỏ hàng.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        boolean isApi = "/api/cart".equals(request.getServletPath());
        HttpSession session = request.getSession(true);
        List<CartItem> cart = getOrCreateCart(session);

        String action = resolveAction(request);
        try {
            String message;
            switch (action) {
                case "add":
                    message = handleAddItem(request, cart);
                    break;
                case "update":
                    message = handleUpdateItem(request, cart);
                    break;
                case "remove":
                    message = handleRemoveItem(request, cart);
                    break;
                case "clear":
                    cart.clear();
                    message = "Đã xóa toàn bộ giỏ hàng.";
                    break;
                default:
                    throw new IllegalArgumentException("Thao tác giỏ hàng không hợp lệ.");
            }

            session.setAttribute(AppConstants.SESSION_CART, cart);
            int totalItems = calculateTotalItems(cart);
            long subtotal = calculateSubtotal(cart);

            if (isApi) {
                JsonUtil.writeJson(response, HttpServletResponse.SC_OK,
                        buildCartPayload(message, cart, totalItems, subtotal));
                return;
            }

            session.setAttribute(AppConstants.SESSION_FLASH_SUCCESS, message);
            response.sendRedirect(request.getContextPath() + "/cart");
        } catch (IllegalArgumentException e) {
            if (isApi) {
                JsonUtil.writeError(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
                return;
            }
            session.setAttribute(AppConstants.SESSION_FLASH_ERROR, e.getMessage());
            response.sendRedirect(request.getContextPath() + "/cart");
        } catch (SQLException e) {
            if (isApi) {
                JsonUtil.writeError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "Lỗi hệ thống khi cập nhật giỏ hàng.");
                return;
            }
            throw new ServletException("Không thể cập nhật giỏ hàng.", e);
        }
    }

    private String handleAddItem(HttpServletRequest request, List<CartItem> cart) throws SQLException {
        Integer menuItemId = parsePositiveInt(request.getParameter("menuItemId"));
        if (menuItemId == null) {
            throw new IllegalArgumentException("Mã món ăn không hợp lệ.");
        }

        int quantity = 1;
        String rawQty = request.getParameter("quantity");
        if (rawQty != null && !rawQty.trim().isEmpty()) {
            Integer parsed = parsePositiveInt(rawQty);
            if (parsed == null || parsed > MAX_ITEM_QTY) {
                throw new IllegalArgumentException("Số lượng món phải từ 1 đến " + MAX_ITEM_QTY + ".");
            }
            quantity = parsed;
        }

        String itemNote = normalizeNote(request.getParameter("itemNote"));
        MenuItem dbItem = requireAvailableMenuItem(menuItemId);
        boolean isLarge = OrderBO.isLargeSelection(request.getParameter("size")) && OrderBO.supportsSizeOption(dbItem);
        String resolvedName = OrderBO.resolveDisplayName(dbItem, isLarge);
        long resolvedPrice = OrderBO.resolveUnitPrice(dbItem, isLarge);

        for (CartItem existing : cart) {
            if (existing.getMenuItemId() == menuItemId
                    && resolvedName.equals(existing.getItemName())
                    && safeNote(existing.getItemNote()).equals(itemNote)) {
                int newQty = Math.min(MAX_ITEM_QTY, existing.getQuantity() + quantity);
                existing.setQuantity(newQty);
                existing.setItemName(resolvedName);
                existing.setUnitPrice(resolvedPrice);
                existing.setImageUrl(dbItem.getImageUrl());
                return "Đã cập nhật số lượng \"" + resolvedName + "\" trong giỏ hàng.";
            }
        }

        cart.add(new CartItem(
                dbItem.getId(),
                resolvedName,
                resolvedPrice,
                dbItem.getImageUrl(),
                quantity,
                itemNote));
        return "Đã thêm \"" + resolvedName + "\" vào giỏ hàng.";
    }

    private String handleUpdateItem(HttpServletRequest request, List<CartItem> cart) throws SQLException {
        int idx = findCartItemIndex(request, cart);
        if (idx < 0) {
            throw new IllegalArgumentException("Không tìm thấy món cần cập nhật trong giỏ hàng.");
        }

        String rawQty = request.getParameter("quantity");
        int quantity;
        try {
            quantity = Integer.parseInt(rawQty == null ? "" : rawQty.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Số lượng cập nhật không hợp lệ.");
        }

        if (quantity <= 0) {
            CartItem removed = cart.remove(idx);
            return "Đã xóa \"" + removed.getItemName() + "\" khỏi giỏ hàng.";
        }
        if (quantity > MAX_ITEM_QTY) {
            throw new IllegalArgumentException("Số lượng tối đa cho mỗi dòng món là " + MAX_ITEM_QTY + ".");
        }

        CartItem target = cart.get(idx);
        MenuItem dbItem = requireAvailableMenuItem(target.getMenuItemId());
        boolean isLarge = OrderBO.isLargeSelection(target.getItemName()) && OrderBO.supportsSizeOption(dbItem);
        String resolvedName = OrderBO.resolveDisplayName(dbItem, isLarge);
        long resolvedPrice = OrderBO.resolveUnitPrice(dbItem, isLarge);

        String rawNote = request.getParameter("itemNote");
        String newNote = (rawNote != null) ? normalizeNote(rawNote) : safeNote(target.getItemNote());

        target.setQuantity(quantity);
        target.setItemNote(newNote);
        target.setItemName(resolvedName);
        target.setUnitPrice(resolvedPrice);
        target.setImageUrl(dbItem.getImageUrl());

        for (int i = 0; i < cart.size(); i++) {
            if (i != idx) {
                CartItem other = cart.get(i);
                if (other.getMenuItemId() == target.getMenuItemId()
                        && resolvedName.equals(other.getItemName())
                        && safeNote(other.getItemNote()).equals(newNote)) {
                    other.setQuantity(Math.min(MAX_ITEM_QTY, other.getQuantity() + target.getQuantity()));
                    other.setItemName(resolvedName);
                    other.setUnitPrice(resolvedPrice);
                    other.setImageUrl(dbItem.getImageUrl());
                    cart.remove(idx);
                    break;
                }
            }
        }
        return "Đã cập nhật giỏ hàng.";
    }

    private String handleRemoveItem(HttpServletRequest request, List<CartItem> cart) {
        int idx = findCartItemIndex(request, cart);
        if (idx < 0) {
            throw new IllegalArgumentException("Không tìm thấy món cần xóa trong giỏ hàng.");
        }
        CartItem removed = cart.remove(idx);
        return "Đã xóa \"" + removed.getItemName() + "\" khỏi giỏ hàng.";
    }

    private int findCartItemIndex(HttpServletRequest request, List<CartItem> cart) {
        String rawIndex = request.getParameter("index");
        if (rawIndex != null && !rawIndex.trim().isEmpty()) {
            try {
                int idx = Integer.parseInt(rawIndex.trim());
                if (idx >= 0 && idx < cart.size()) {
                    return idx;
                }
            } catch (NumberFormatException ignored) {
                return -1;
            }
            return -1;
        }

        Integer menuItemId = parsePositiveInt(request.getParameter("menuItemId"));
        if (menuItemId == null) {
            return -1;
        }
        String oldNote = request.getParameter("oldNote");
        if (oldNote == null) {
            oldNote = request.getParameter("itemNote");
        }
        String targetNote = safeNote(oldNote);
        for (int i = 0; i < cart.size(); i++) {
            CartItem ci = cart.get(i);
            if (ci.getMenuItemId() == menuItemId && safeNote(ci.getItemNote()).equals(targetNote)) {
                return i;
            }
        }
        return -1;
    }

    private MenuItem requireAvailableMenuItem(int menuItemId) throws SQLException {
        MenuItem dbItem = menuItemDAO.findById(menuItemId);
        if (dbItem == null || dbItem.isDeleted() || !dbItem.isAvailable()) {
            String name = (dbItem != null) ? dbItem.getName() : ("#" + menuItemId);
            throw new IllegalArgumentException("Món \"" + name + "\" hiện tạm hết hoặc ngừng phục vụ.");
        }
        return dbItem;
    }

    private Set<Integer> syncCartWithDatabase(List<CartItem> cart) throws SQLException {
        Set<Integer> unavailableIds = new LinkedHashSet<>();
        for (CartItem ci : cart) {
            MenuItem dbItem = menuItemDAO.findById(ci.getMenuItemId());
            if (dbItem == null || dbItem.isDeleted() || !dbItem.isAvailable()) {
                unavailableIds.add(ci.getMenuItemId());
            } else {
                boolean isLarge = OrderBO.isLargeSelection(ci.getItemName()) && OrderBO.supportsSizeOption(dbItem);
                ci.setItemName(OrderBO.resolveDisplayName(dbItem, isLarge));
                ci.setUnitPrice(OrderBO.resolveUnitPrice(dbItem, isLarge));
                ci.setImageUrl(dbItem.getImageUrl());
            }
        }
        return unavailableIds;
    }

    @SuppressWarnings("unchecked")
    private List<CartItem> getOrCreateCart(HttpSession session) {
        Object attr = session.getAttribute(AppConstants.SESSION_CART);
        if (attr instanceof List<?>) {
            return (List<CartItem>) attr;
        }
        List<CartItem> fresh = new ArrayList<>();
        session.setAttribute(AppConstants.SESSION_CART, fresh);
        return fresh;
    }

    private int calculateTotalItems(List<CartItem> cart) {
        int total = 0;
        for (CartItem ci : cart) {
            total += Math.max(0, ci.getQuantity());
        }
        return total;
    }

    private long calculateSubtotal(List<CartItem> cart) {
        long sum = 0L;
        for (CartItem ci : cart) {
            sum += ci.getLineTotal();
        }
        return sum;
    }

    private Map<String, Object> buildCartPayload(String message, List<CartItem> cart, int totalItems, long subtotal) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("success", true);
        payload.put("message", message);
        payload.put("totalItems", totalItems);
        payload.put("subtotal", subtotal);
        payload.put("items", cart);
        return payload;
    }

    private String resolveAction(HttpServletRequest request) {
        String action = request.getParameter("action");
        if (action != null && !action.trim().isEmpty()) {
            return action.trim().toLowerCase();
        }
        String pathInfo = request.getPathInfo();
        if (pathInfo != null && pathInfo.length() > 1) {
            return pathInfo.substring(1).trim().toLowerCase();
        }
        return "";
    }

    private String normalizeNote(String raw) {
        String note = safeNote(raw);
        if (note.length() > MAX_NOTE_LENGTH) {
            throw new IllegalArgumentException("Ghi chú từng món không được vượt quá " + MAX_NOTE_LENGTH + " ký tự.");
        }
        return note;
    }

    private String safeNote(String raw) {
        return raw == null ? "" : raw.trim();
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

    private long parseNonNegativeLong(String raw, long fallback) {
        if (raw == null || raw.trim().isEmpty()) {
            return fallback;
        }
        try {
            long val = Long.parseLong(raw.trim());
            return val >= 0 ? val : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
