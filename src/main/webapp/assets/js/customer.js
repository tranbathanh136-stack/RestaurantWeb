document.addEventListener('DOMContentLoaded', () => {
    const CustomerApp = {
        getCtx() {
            if (typeof AppUtil !== 'undefined' && typeof AppUtil.getContextPath === 'function') {
                return AppUtil.getContextPath();
            }
            return document.body.dataset.contextPath || '';
        },

        formatVnd(amount) {
            if (typeof AppUtil !== 'undefined' && typeof AppUtil.formatVnd === 'function') {
                return AppUtil.formatVnd(amount);
            }
            const value = Number(amount) || 0;
            return value.toLocaleString('vi-VN') + 'đ';
        },

        calculateLargePrice(basePrice) {
            const base = Number(basePrice) || 0;
            const raw = Math.round(base * 1.4);
            const rounded = Math.round(raw / 5000) * 5000;
            return Math.max(base + 5000, rounded);
        },

        resolveSizePrice(basePrice, size) {
            const base = Number(basePrice) || 0;
            return size === 'LARGE' ? this.calculateLargePrice(base) : base;
        },

        initSizePricePreview() {
            document.addEventListener('change', (event) => {
                const cardSelect = event.target.closest('.js-customer-size-select');
                if (cardSelect) {
                    const card = cardSelect.closest('.js-dish-card');
                    const priceEl = card ? card.querySelector('.js-dish-price') : null;
                    if (priceEl) {
                        const basePrice = Number(priceEl.dataset.basePrice || 0);
                        priceEl.textContent = this.formatVnd(this.resolveSizePrice(basePrice, cardSelect.value));
                    }
                    return;
                }

                if (event.target && event.target.id === 'detailSize') {
                    const detailPriceEl = document.getElementById('detailDishPrice');
                    if (detailPriceEl) {
                        const basePrice = Number(detailPriceEl.dataset.basePrice || 0);
                        detailPriceEl.textContent = this.formatVnd(this.resolveSizePrice(basePrice, event.target.value));
                    }
                }
            });
        },

        escapeHtml(str) {
            if (str === null || str === undefined) {
                return '';
            }
            return String(str)
                .replace(/&/g, '&amp;')
                .replace(/</g, '&lt;')
                .replace(/>/g, '&gt;')
                .replace(/"/g, '&quot;')
                .replace(/'/g, '&#39;');
        },

        showToast(message, isError = false) {
            let container = document.getElementById('ajax-toast-container');
            if (!container) {
                container = document.createElement('div');
                container.id = 'ajax-toast-container';
                container.className = 'position-fixed bottom-0 end-0 p-3';
                container.style.zIndex = '1080';
                document.body.appendChild(container);
            }

            const alert = document.createElement('div');
            alert.className = `alert ${isError ? 'alert-danger' : 'alert-success'} alert-dismissible fade show shadow mb-2`;
            alert.role = 'alert';
            alert.innerHTML =
                `<i class="bi ${isError ? 'bi-exclamation-triangle-fill' : 'bi-check-circle-fill'} me-2"></i>` +
                `<span>${this.escapeHtml(message)}</span>` +
                `<button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>`;
            container.appendChild(alert);

            setTimeout(() => {
                alert.classList.remove('show');
                setTimeout(() => alert.remove(), 200);
            }, 3500);
        },

        async postCart(params) {
            const body = new URLSearchParams(params);
            const response = await fetch(`${this.getCtx()}/api/cart`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8'
                },
                body: body.toString()
            });

            let data = null;
            try {
                data = await response.json();
            } catch (e) {
                throw new Error('Phản hồi máy chủ không hợp lệ.');
            }

            if (!response.ok || !data || !data.success) {
                throw new Error((data && data.message) ? data.message : 'Không thể cập nhật giỏ hàng.');
            }
            if (typeof AppUtil !== 'undefined' && typeof AppUtil.updateCartBadge === 'function') {
                AppUtil.updateCartBadge(data.totalItems);
            }
            return data;
        },

        initQuickAddButtons() {
            document.addEventListener('click', async (event) => {
                const btn = event.target.closest('.js-quick-add');
                if (!btn) {
                    return;
                }
                event.preventDefault();
                const menuItemId = btn.dataset.itemId;
                if (!menuItemId) {
                    return;
                }
                const card = btn.closest('.js-dish-card');
                const sizeSel = card ? card.querySelector('.js-customer-size-select') : null;
                const size = sizeSel ? sizeSel.value : 'MEDIUM';
                const originalHtml = btn.innerHTML;
                btn.disabled = true;
                try {
                    const data = await this.postCart({
                        action: 'add',
                        menuItemId,
                        quantity: 1,
                        size,
                        itemNote: ''
                    });
                    this.showToast(data.message || 'Đã thêm vào giỏ hàng.');
                } catch (err) {
                    this.showToast(err.message, true);
                } finally {
                    btn.disabled = false;
                    btn.innerHTML = originalHtml;
                }
            });
        },

        initQuickNoteModal() {
            const modalEl = document.getElementById('quickNoteModal');
            const form = document.getElementById('quickNoteForm');
            if (!modalEl || !form) {
                return;
            }

            const idInput = document.getElementById('modalMenuItemId');
            const nameLabel = document.getElementById('modalDishName');
            const priceLabel = document.getElementById('modalDishPrice');
            const sizeGroup = document.getElementById('modalSizeGroup');
            const sizeSelect = document.getElementById('modalSize');
            const qtyInput = document.getElementById('modalQuantity');
            const noteInput = document.getElementById('modalItemNote');
            let activeBasePrice = 0;
            let activeHasSize = false;

            const updateModalPrice = () => {
                const chosenSize = (activeHasSize && sizeSelect) ? sizeSelect.value : 'MEDIUM';
                priceLabel.textContent = this.formatVnd(this.resolveSizePrice(activeBasePrice, chosenSize));
            };

            if (sizeSelect) {
                sizeSelect.addEventListener('change', updateModalPrice);
            }

            document.addEventListener('click', (event) => {
                const trigger = event.target.closest('.js-open-note-modal');
                if (!trigger) {
                    return;
                }
                idInput.value = trigger.dataset.itemId || '';
                nameLabel.textContent = trigger.dataset.itemName || '';
                activeBasePrice = Number(trigger.dataset.itemPrice || 0);
                activeHasSize = trigger.dataset.hasSize === 'true';

                const card = trigger.closest('.js-dish-card');
                const cardSelect = card ? card.querySelector('.js-customer-size-select') : null;
                if (sizeGroup) {
                    sizeGroup.classList.toggle('d-none', !activeHasSize);
                }
                if (sizeSelect) {
                    sizeSelect.value = (activeHasSize && cardSelect) ? cardSelect.value : 'MEDIUM';
                }
                updateModalPrice();
                qtyInput.value = '1';
                noteInput.value = '';
            });

            form.addEventListener('submit', async (event) => {
                event.preventDefault();
                const submitBtn = form.querySelector('button[type="submit"]');
                if (submitBtn) {
                    submitBtn.disabled = true;
                }
                try {
                    const data = await this.postCart({
                        action: 'add',
                        menuItemId: idInput.value,
                        quantity: qtyInput.value,
                        size: (activeHasSize && sizeSelect) ? sizeSelect.value : 'MEDIUM',
                        itemNote: noteInput.value
                    });
                    this.showToast(data.message || 'Đã thêm vào giỏ hàng.');
                    if (typeof bootstrap !== 'undefined') {
                        const modalInstance = bootstrap.Modal.getInstance(modalEl);
                        if (modalInstance) {
                            modalInstance.hide();
                        }
                    }
                } catch (err) {
                    this.showToast(err.message, true);
                } finally {
                    if (submitBtn) {
                        submitBtn.disabled = false;
                    }
                }
            });
        },

        initDishDetailForm() {
            const form = document.getElementById('dish-add-cart-form');
            if (!form) {
                return;
            }
            form.addEventListener('submit', async (event) => {
                event.preventDefault();
                const submitBtn = form.querySelector('button[type="submit"]');
                if (submitBtn) {
                    submitBtn.disabled = true;
                }
                const formData = new FormData(form);
                try {
                    const data = await this.postCart({
                        action: 'add',
                        menuItemId: formData.get('menuItemId') || '',
                        quantity: formData.get('quantity') || '1',
                        size: formData.get('size') || 'MEDIUM',
                        itemNote: formData.get('itemNote') || ''
                    });
                    this.showToast(data.message || 'Đã thêm vào giỏ hàng.');
                } catch (err) {
                    this.showToast(err.message, true);
                } finally {
                    if (submitBtn) {
                        submitBtn.disabled = false;
                    }
                }
            });
        },

        initCartPage() {
            const root = document.getElementById('cart-page-root');
            if (!root) {
                return;
            }

            const shippingFee = Number(root.dataset.shippingFee || 25000);
            const freeThreshold = Number(root.dataset.freeThreshold || 300000);

            const refreshCartDom = (data) => {
                const items = Array.isArray(data.items) ? data.items : [];
                const totalItems = Number(data.totalItems || 0);
                const subtotal = Number(data.subtotal || 0);

                const countEl = document.getElementById('cart-total-items');
                const subtotalEl = document.getElementById('cart-subtotal');
                const shippingEl = document.getElementById('cart-shipping-estimate');
                const freeshipHintEl = document.getElementById('cart-freeship-hint');
                const tbody = document.getElementById('cart-items-tbody');
                const contentWrap = document.getElementById('cart-content-wrapper');
                const emptyWrap = document.getElementById('cart-empty-wrapper');

                if (countEl) {
                    countEl.textContent = String(totalItems);
                }
                if (subtotalEl) {
                    subtotalEl.textContent = this.formatVnd(subtotal);
                }
                if (shippingEl) {
                    if (subtotal <= 0 || subtotal >= freeThreshold) {
                        shippingEl.innerHTML = '<span class="text-success fw-semibold">Miễn phí (0đ)</span>';
                    } else {
                        shippingEl.textContent = this.formatVnd(shippingFee);
                    }
                }
                if (freeshipHintEl) {
                    if (subtotal > 0 && subtotal < freeThreshold) {
                        const remain = freeThreshold - subtotal;
                        freeshipHintEl.textContent =
                            `Mua thêm ${this.formatVnd(remain)} để được miễn phí giao hàng (từ ${this.formatVnd(freeThreshold)}).`;
                        freeshipHintEl.classList.remove('d-none');
                    } else {
                        freeshipHintEl.classList.add('d-none');
                    }
                }

                if (items.length === 0) {
                    if (contentWrap) {
                        contentWrap.classList.add('d-none');
                    }
                    if (emptyWrap) {
                        emptyWrap.classList.remove('d-none');
                    }
                    return;
                }

                if (contentWrap) {
                    contentWrap.classList.remove('d-none');
                }
                if (emptyWrap) {
                    emptyWrap.classList.add('d-none');
                }

                if (tbody) {
                    const ctx = this.getCtx();
                    tbody.innerHTML = items.map((item, idx) => {
                        const rawImg = item.imageUrl && item.imageUrl.trim() ? item.imageUrl.trim() : '/assets/images/default-dish.svg';
                        const imgUrl = rawImg.startsWith('http') ? rawImg : (ctx + rawImg);
                        const lineTotal = Number(item.unitPrice || 0) * Number(item.quantity || 0);
                        return `
                            <tr data-cart-index="${idx}">
                                <td>
                                    <div class="d-flex align-items-center gap-3">
                                        <img src="${this.escapeHtml(imgUrl)}" alt="${this.escapeHtml(item.itemName)}"
                                             class="rounded border" style="width:64px;height:64px;object-fit:cover;">
                                        <div>
                                            <a href="${ctx}/menu/detail?id=${item.menuItemId}" class="fw-semibold text-dark text-decoration-none">
                                                ${this.escapeHtml(item.itemName)}
                                            </a>
                                            <div class="small text-muted">${this.formatVnd(item.unitPrice)} / phần</div>
                                        </div>
                                    </div>
                                </td>
                                <td>
                                    <div class="input-group input-group-sm">
                                        <input type="text" class="form-control js-cart-note-input" maxlength="255"
                                               value="${this.escapeHtml(item.itemNote || '')}" placeholder="Ít cay, không hành...">
                                        <button type="button" class="btn btn-outline-secondary js-cart-save-note" title="Lưu ghi chú">
                                            <i class="bi bi-check2"></i>
                                        </button>
                                    </div>
                                </td>
                                <td style="width:140px;">
                                    <div class="input-group input-group-sm">
                                        <button type="button" class="btn btn-outline-secondary js-cart-qty-dec">-</button>
                                        <input type="number" class="form-control text-center js-cart-qty-input"
                                               min="1" max="99" value="${Number(item.quantity || 1)}">
                                        <button type="button" class="btn btn-outline-secondary js-cart-qty-inc">+</button>
                                    </div>
                                </td>
                                <td class="text-end fw-semibold text-nowrap">${this.formatVnd(lineTotal)}</td>
                                <td class="text-end">
                                    <button type="button" class="btn btn-sm btn-outline-danger js-cart-remove" title="Xóa món">
                                        <i class="bi bi-trash"></i>
                                    </button>
                                </td>
                            </tr>`;
                    }).join('');
                }
            };

            const updateRow = async (row, quantityOverride = null) => {
                const index = row.dataset.cartIndex;
                const qtyInput = row.querySelector('.js-cart-qty-input');
                const noteInput = row.querySelector('.js-cart-note-input');
                const quantity = quantityOverride !== null ? quantityOverride : Number(qtyInput ? qtyInput.value : 1);
                const itemNote = noteInput ? noteInput.value : '';
                try {
                    const data = await this.postCart({
                        action: 'update',
                        index,
                        quantity,
                        itemNote
                    });
                    refreshCartDom(data);
                    this.showToast(data.message || 'Đã cập nhật giỏ hàng.');
                } catch (err) {
                    this.showToast(err.message, true);
                }
            };

            root.addEventListener('click', async (event) => {
                const clearBtn = event.target.closest('#btn-clear-cart');
                if (clearBtn) {
                    event.preventDefault();
                    try {
                        const data = await this.postCart({ action: 'clear' });
                        refreshCartDom(data);
                        this.showToast(data.message || 'Đã xóa giỏ hàng.');
                    } catch (err) {
                        this.showToast(err.message, true);
                    }
                    return;
                }

                const row = event.target.closest('tr[data-cart-index]');
                if (!row) {
                    return;
                }

                if (event.target.closest('.js-cart-qty-dec')) {
                    const current = Number(row.querySelector('.js-cart-qty-input').value || 1);
                    await updateRow(row, current - 1);
                } else if (event.target.closest('.js-cart-qty-inc')) {
                    const current = Number(row.querySelector('.js-cart-qty-input').value || 1);
                    await updateRow(row, current + 1);
                } else if (event.target.closest('.js-cart-save-note')) {
                    await updateRow(row);
                } else if (event.target.closest('.js-cart-remove')) {
                    try {
                        const data = await this.postCart({
                            action: 'remove',
                            index: row.dataset.cartIndex
                        });
                        refreshCartDom(data);
                        this.showToast(data.message || 'Đã xóa món khỏi giỏ.');
                    } catch (err) {
                        this.showToast(err.message, true);
                    }
                }
            });

            root.addEventListener('change', async (event) => {
                const qtyInput = event.target.closest('.js-cart-qty-input');
                if (!qtyInput) {
                    return;
                }
                const row = qtyInput.closest('tr[data-cart-index]');
                if (row) {
                    await updateRow(row);
                }
            });
        },

        initReservationForm() {
            const form = document.getElementById('reservation-form');
            if (!form) {
                return;
            }

            const depositRate = Number(form.dataset.depositRate || 30);
            const enableCheckbox = document.getElementById('enablePreorder');
            const preorderSection = document.getElementById('preorder-section');
            const searchInput = document.getElementById('preorder-search');
            const categorySelect = document.getElementById('preorder-category-filter');
            const catalogRows = Array.from(document.querySelectorAll('.preorder-menu-row'));
            const selectedBody = document.getElementById('preorder-selected-body');
            const emptySelectedRow = document.getElementById('preorder-empty-row');
            const subtotalEl = document.getElementById('preorder-subtotal-preview');
            const depositEl = document.getElementById('preorder-deposit-preview');

            const catalogById = new Map();
            catalogRows.forEach((row) => {
                catalogById.set(String(row.dataset.id), {
                    id: String(row.dataset.id),
                    name: row.dataset.name || '',
                    price: Number(row.dataset.price || 0),
                    hasSize: row.dataset.hasSize === 'true'
                });
            });

            const selectedItems = [];

            const renderSelected = () => {
                if (!selectedBody) {
                    return;
                }
                const existingDynamic = selectedBody.querySelectorAll('tr.js-selected-preorder-row');
                existingDynamic.forEach((el) => el.remove());

                let subtotal = 0;
                if (selectedItems.length === 0) {
                    if (emptySelectedRow) {
                        emptySelectedRow.classList.remove('d-none');
                    }
                } else {
                    if (emptySelectedRow) {
                        emptySelectedRow.classList.add('d-none');
                    }
                    selectedItems.forEach((item, idx) => {
                        const lineTotal = item.price * item.qty;
                        subtotal += lineTotal;
                        const tr = document.createElement('tr');
                        tr.className = 'js-selected-preorder-row';
                        tr.dataset.selectedIndex = String(idx);
                        tr.innerHTML = `
                            <td>
                                <div class="fw-semibold">${this.escapeHtml(item.name)}</div>
                                <div class="small text-muted">${this.formatVnd(item.price)}</div>
                                <input type="hidden" name="preorderItemId" value="${this.escapeHtml(item.id)}">
                                <input type="hidden" name="preorderSize" value="${this.escapeHtml(item.size)}">
                            </td>
                            <td style="width:105px;">
                                <input type="number" name="preorderQty" class="form-control form-control-sm js-sel-qty"
                                       min="1" max="99" value="${item.qty}">
                            </td>
                            <td>
                                <input type="text" name="preorderNote" class="form-control form-control-sm js-sel-note"
                                       maxlength="255" value="${this.escapeHtml(item.note)}" placeholder="Ghi chú món">
                            </td>
                            <td class="text-end fw-semibold text-nowrap">${this.formatVnd(lineTotal)}</td>
                            <td class="text-end">
                                <button type="button" class="btn btn-sm btn-outline-danger js-sel-remove" title="Bỏ món">
                                    <i class="bi bi-x-lg"></i>
                                </button>
                            </td>`;
                        selectedBody.appendChild(tr);
                    });
                }

                const deposit = Math.round(subtotal * depositRate / 100);
                if (subtotalEl) {
                    subtotalEl.textContent = this.formatVnd(subtotal);
                }
                if (depositEl) {
                    depositEl.textContent = this.formatVnd(deposit);
                }
            };

            const addSelectedItem = (menuItemId, qty = 1, note = '', size = 'MEDIUM') => {
                const catalog = catalogById.get(String(menuItemId));
                if (!catalog) {
                    return;
                }
                const effectiveSize = (catalog.hasSize && size === 'LARGE') ? 'LARGE' : 'MEDIUM';
                const unitPrice = this.resolveSizePrice(catalog.price, effectiveSize);
                const displayName = effectiveSize === 'LARGE' ? `${catalog.name} (Cỡ lớn)` : catalog.name;
                const cleanNote = String(note || '').trim();
                const cleanQty = Math.max(1, Math.min(99, Number(qty) || 1));
                const existing = selectedItems.find(
                    (it) => it.id === catalog.id && it.size === effectiveSize && it.note === cleanNote
                );
                if (existing) {
                    existing.qty = Math.min(99, existing.qty + cleanQty);
                } else {
                    selectedItems.push({
                        id: catalog.id,
                        name: displayName,
                        size: effectiveSize,
                        price: unitPrice,
                        qty: cleanQty,
                        note: cleanNote
                    });
                }
                renderSelected();
            };

            const togglePreorderVisibility = () => {
                if (!enableCheckbox || !preorderSection) {
                    return;
                }
                preorderSection.classList.toggle('d-none', !enableCheckbox.checked);
            };

            const filterCatalog = () => {
                const keyword = (searchInput ? searchInput.value : '').trim().toLowerCase();
                const catId = categorySelect ? categorySelect.value : '';
                catalogRows.forEach((row) => {
                    const rowCat = row.dataset.categoryId || '';
                    const rowText = (row.dataset.search || '').toLowerCase();
                    const matchCat = !catId || rowCat === catId;
                    const matchKeyword = !keyword || rowText.includes(keyword);
                    row.classList.toggle('d-none', !(matchCat && matchKeyword));
                });
            };

            const prefillEls = document.querySelectorAll('.js-prefill-preorder-item');
            if (prefillEls.length > 0) {
                prefillEls.forEach((el) => {
                    addSelectedItem(el.dataset.id, el.dataset.qty, el.dataset.note, el.dataset.size || 'MEDIUM');
                });
                if (enableCheckbox) {
                    enableCheckbox.checked = true;
                }
            }

            if (enableCheckbox) {
                enableCheckbox.addEventListener('change', togglePreorderVisibility);
                togglePreorderVisibility();
            }
            if (searchInput) {
                searchInput.addEventListener('input', filterCatalog);
            }
            if (categorySelect) {
                categorySelect.addEventListener('change', filterCatalog);
            }

            document.addEventListener('change', (event) => {
                const sizeSel = event.target.closest('.js-preorder-size-select');
                if (!sizeSel) {
                    return;
                }
                const row = sizeSel.closest('.preorder-menu-row');
                const priceCell = row ? row.querySelector('.js-preorder-row-price') : null;
                if (priceCell) {
                    const basePrice = Number(priceCell.dataset.basePrice || 0);
                    priceCell.textContent = this.formatVnd(this.resolveSizePrice(basePrice, sizeSel.value));
                }
            });

            document.addEventListener('click', (event) => {
                const addBtn = event.target.closest('.js-preorder-add');
                if (addBtn) {
                    const catalogRow = addBtn.closest('.preorder-menu-row');
                    if (catalogRow) {
                        const sizeSel = catalogRow.querySelector('.js-preorder-size-select');
                        const chosenSize = sizeSel ? sizeSel.value : 'MEDIUM';
                        addSelectedItem(catalogRow.dataset.id, 1, '', chosenSize);
                        if (enableCheckbox && !enableCheckbox.checked) {
                            enableCheckbox.checked = true;
                            togglePreorderVisibility();
                        }
                    }
                    return;
                }

                const removeBtn = event.target.closest('.js-sel-remove');
                if (removeBtn) {
                    const row = removeBtn.closest('tr.js-selected-preorder-row');
                    if (row) {
                        const idx = Number(row.dataset.selectedIndex);
                        if (!Number.isNaN(idx) && idx >= 0 && idx < selectedItems.length) {
                            selectedItems.splice(idx, 1);
                            renderSelected();
                        }
                    }
                }
            });

            if (selectedBody) {
                selectedBody.addEventListener('input', (event) => {
                    const row = event.target.closest('tr.js-selected-preorder-row');
                    if (!row) {
                        return;
                    }
                    const idx = Number(row.dataset.selectedIndex);
                    if (Number.isNaN(idx) || idx < 0 || idx >= selectedItems.length) {
                        return;
                    }
                    if (event.target.classList.contains('js-sel-qty')) {
                        const val = Math.max(1, Math.min(99, Number(event.target.value) || 1));
                        selectedItems[idx].qty = val;
                        const subtotal = selectedItems.reduce((acc, it) => acc + it.price * it.qty, 0);
                        const lineCell = row.children[3];
                        if (lineCell) {
                            lineCell.textContent = this.formatVnd(selectedItems[idx].price * val);
                        }
                        if (subtotalEl) {
                            subtotalEl.textContent = this.formatVnd(subtotal);
                        }
                        if (depositEl) {
                            depositEl.textContent = this.formatVnd(Math.round(subtotal * depositRate / 100));
                        }
                    } else if (event.target.classList.contains('js-sel-note')) {
                        selectedItems[idx].note = event.target.value;
                    }
                });
            }

            renderSelected();
        },

        initMenuPriceFilterValidation() {
            const form = document.getElementById('menuFilterForm');
            const minInput = document.getElementById('minPrice');
            const maxInput = document.getElementById('maxPrice');
            const alertBox = document.getElementById('priceRangeAlert');
            const alertText = document.getElementById('priceRangeAlertText');
            if (!form || !minInput || !maxInput || !alertBox || !alertText) {
                return;
            }

            const validateRange = () => {
                const rawMin = minInput.value.trim();
                const rawMax = maxInput.value.trim();
                const hasMin = rawMin !== '';
                const hasMax = rawMax !== '';
                const minVal = hasMin ? Number(rawMin) : null;
                const maxVal = hasMax ? Number(rawMax) : null;

                let err = '';
                if ((hasMin && minVal < 0) || (hasMax && maxVal < 0)) {
                    err = 'Giá lọc không được nhỏ hơn 0đ.';
                } else if (hasMin && hasMax && minVal > maxVal) {
                    err = 'Khoảng giá không hợp lệ: "Giá từ" không được lớn hơn "Đến giá".';
                }

                if (err) {
                    minInput.classList.add('is-invalid');
                    maxInput.classList.add('is-invalid');
                    alertText.textContent = err;
                    alertBox.classList.remove('d-none');
                    return false;
                }

                minInput.classList.remove('is-invalid');
                maxInput.classList.remove('is-invalid');
                alertText.textContent = '';
                alertBox.classList.add('d-none');
                return true;
            };

            minInput.addEventListener('input', validateRange);
            maxInput.addEventListener('input', validateRange);
            form.addEventListener('submit', (event) => {
                if (!validateRange()) {
                    event.preventDefault();
                    this.showToast(alertText.textContent, true);
                    maxInput.focus();
                }
            });
        },

        init() {
            this.initMenuPriceFilterValidation();
            this.initSizePricePreview();
            this.initQuickAddButtons();
            this.initQuickNoteModal();
            this.initDishDetailForm();
            this.initCartPage();
            this.initReservationForm();
        }
    };

    CustomerApp.init();
});
