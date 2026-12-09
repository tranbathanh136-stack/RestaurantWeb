/**
 * Shared client utilities (format VND, update cart badge).
 */
const AppUtil = {
    getContextPath() {
        return document.body.dataset.contextPath || '';
    },

    formatVnd(amount) {
        const value = Number(amount) || 0;
        return value.toLocaleString('vi-VN') + 'đ';
    },

    updateCartBadge(totalItems) {
        const badge = document.getElementById('navbar-cart-badge');
        if (badge) {
            badge.textContent = String(totalItems || 0);
        }
    }
};
