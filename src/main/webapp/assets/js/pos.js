document.addEventListener('DOMContentLoaded', function () {
    const root = document.getElementById('posRoot');
    if (!root) {
        return;
    }

    const contextPath = AppUtil.getContextPath();
    const orderId = root.dataset.orderId;
    const alertBox = document.getElementById('posAlertBox');
    const tbody = document.getElementById('posOrderItemsBody');
    const subtotalEl = document.getElementById('posSubtotal');
    const depositEl = document.getElementById('posDeposit');
    const totalEl = document.getElementById('posTotalAmount');
    const noteInput = document.getElementById('posDefaultNote');
    const searchInput = document.getElementById('posMenuSearch');
    const catFilter = document.getElementById('posCategoryFilter');
    const payMethod = document.getElementById('posPayMethod');
    const qrBox = document.getElementById('posQrBox');

    function showError(msg) {
        alertBox.textContent = msg || 'Có lỗi xảy ra khi cập nhật POS.';
        alertBox.classList.remove('d-none');
    }

    function clearError() {
        alertBox.classList.add('d-none');
    }

    function escapeHtml(str) {
        if (!str) return '';
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    async function callPosApi(params) {
        clearError();
        const body = new URLSearchParams(params);
        body.set('orderId', orderId);

        const res = await fetch(contextPath + '/api/staff/pos', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8' },
            body: body.toString()
        });
        const data = await res.json();
        if (!res.ok || !data.success) {
            showError(data.message || 'Thao tác thất bại.');
            return;
        }
        renderOrder(data);
    }

    function renderOrder(data) {
        subtotalEl.textContent = AppUtil.formatVnd(data.subtotal);
        depositEl.textContent = '-' + AppUtil.formatVnd(data.depositDeducted);
        totalEl.textContent = AppUtil.formatVnd(data.totalAmount);

        if (!data.items || data.items.length === 0) {
            tbody.innerHTML = '<tr><td colspan="5" class="text-center py-4 text-muted">Chưa có món nào. Chọn món ở cột trái để thêm.</td></tr>';
            return;
        }

        tbody.innerHTML = data.items.map(function (it) {
            const cancelled = it.itemStatus === 'CANCELLED';
            const rowClass = cancelled ? 'table-secondary text-decoration-line-through text-muted' : '';
            const noteHtml = it.itemNote
                ? '<div class="small text-muted fst-italic">' + escapeHtml(it.itemNote) + '</div>'
                : '';

            const qtyHtml = cancelled
                ? String(it.quantity)
                : '<div class="btn-group btn-group-sm">'
                    + '<button type="button" class="btn btn-outline-secondary pos-qty-btn" data-item-id="' + it.id + '" data-qty="' + (it.quantity - 1) + '"' + (it.quantity <= 1 ? ' disabled' : '') + '>-</button>'
                    + '<span class="btn btn-light disabled px-2">' + it.quantity + '</span>'
                    + '<button type="button" class="btn btn-outline-secondary pos-qty-btn" data-item-id="' + it.id + '" data-qty="' + (it.quantity + 1) + '">+</button>'
                    + '</div>';

            const statusHtml = cancelled
                ? '<span class="badge bg-secondary">CANCELLED</span>'
                : '<select class="form-select form-select-sm pos-status-select" data-item-id="' + it.id + '">'
                    + '<option value="PENDING"' + (it.itemStatus === 'PENDING' ? ' selected' : '') + '>PENDING</option>'
                    + '<option value="PREPARING"' + (it.itemStatus === 'PREPARING' ? ' selected' : '') + '>PREPARING</option>'
                    + '<option value="SERVED"' + (it.itemStatus === 'SERVED' ? ' selected' : '') + '>SERVED</option>'
                    + '</select>';

            const cancelBtnHtml = cancelled
                ? ''
                : '<button type="button" class="btn btn-sm btn-outline-danger pos-cancel-btn" data-item-id="' + it.id + '" title="Hủy món"><i class="bi bi-x-lg"></i></button>';

            return '<tr class="' + rowClass + '">'
                + '<td><div class="fw-semibold small">' + escapeHtml(it.itemName) + '</div>' + noteHtml + '</td>'
                + '<td class="text-center">' + qtyHtml + '</td>'
                + '<td>' + statusHtml + '</td>'
                + '<td class="text-end small fw-semibold">' + AppUtil.formatVnd(it.lineTotal) + '</td>'
                + '<td class="text-center">' + cancelBtnHtml + '</td>'
                + '</tr>';
        }).join('');
    }
    function calculateLargePrice(basePrice) {
        const raw = Math.round(basePrice * 1.4);
        const rounded = Math.round(raw / 5000) * 5000;
        return Math.max(basePrice + 5000, rounded);
    }

    const menuGrid = document.getElementById('posMenuGrid');
    menuGrid.addEventListener('change', function (e) {
        const sizeSel = e.target.closest('.pos-size-select');
        if (!sizeSel) return;
        const card = sizeSel.closest('.pos-menu-card');
        const priceEl = card ? card.querySelector('.pos-price-label') : null;
        if (!priceEl) return;
        const basePrice = Number(priceEl.dataset.basePrice || 0);
        const displayPrice = sizeSel.value === 'LARGE' ? calculateLargePrice(basePrice) : basePrice;
        priceEl.textContent = AppUtil.formatVnd(displayPrice);
    });

    menuGrid.addEventListener('click', function (e) {
        const btn = e.target.closest('.pos-add-btn');
        if (!btn) return;
        const menuItemId = btn.dataset.menuId;
        const card = btn.closest('.pos-menu-card');
        const sizeSel = card ? card.querySelector('.pos-size-select') : null;
        const size = sizeSel ? sizeSel.value : '';
        const rawNote = noteInput ? noteInput.value.trim() : '';
        callPosApi({
            action: 'add-item',
            menuItemId: menuItemId,
            quantity: 1,
            size: size,
            itemNote: rawNote
        });
        if (noteInput) noteInput.value = '';
    });
    tbody.addEventListener('click', function (e) {
        const qtyBtn = e.target.closest('.pos-qty-btn');
        if (qtyBtn && !qtyBtn.disabled) {
            callPosApi({
                action: 'update-qty',
                orderItemId: qtyBtn.dataset.itemId,
                quantity: qtyBtn.dataset.qty
            });
            return;
        }
        const cancelBtn = e.target.closest('.pos-cancel-btn');
        if (cancelBtn) {
            if (!confirm('Xác nhận hủy món này?')) return;
            callPosApi({
                action: 'cancel-item',
                orderItemId: cancelBtn.dataset.itemId
            });
        }
    });

    // Đổi trạng thái chế biến món
    tbody.addEventListener('change', function (e) {
        const sel = e.target.closest('.pos-status-select');
        if (!sel) return;
        callPosApi({
            action: 'update-status',
            orderItemId: sel.dataset.itemId,
            itemStatus: sel.value
        });
    });

    // Lọc nhanh thực đơn ở client
    function filterMenuCards() {
        const kw = (searchInput.value || '').trim().toLowerCase();
        const catId = catFilter.value;
        document.querySelectorAll('.pos-menu-card').forEach(function (card) {
            const name = (card.dataset.name || '').toLowerCase();
            const cId = card.dataset.categoryId;
            const matchName = !kw || name.includes(kw);
            const matchCat = !catId || cId === catId;
            card.classList.toggle('d-none', !(matchName && matchCat));
        });
    }

    if (searchInput) searchInput.addEventListener('input', filterMenuCards);
    if (catFilter) catFilter.addEventListener('change', filterMenuCards);

    if (payMethod && qrBox) {
        payMethod.addEventListener('change', function () {
            qrBox.classList.toggle('d-none', payMethod.value !== 'BANK_TRANSFER');
        });
    }
});
