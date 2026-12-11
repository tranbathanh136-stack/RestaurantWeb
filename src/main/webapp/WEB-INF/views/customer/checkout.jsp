<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Đặt món Online - Giao hàng / Mang về" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container my-4">
    <div class="d-flex justify-content-between align-items-center mb-3">
        <h2 class="h4 fw-bold mb-0"><i class="bi bi-bag-check me-2 text-warning"></i>Thanh toán Đơn hàng Online</h2>
        <a href="${pageContext.request.contextPath}/cart" class="btn btn-outline-secondary btn-sm">
            <i class="bi bi-arrow-left me-1"></i>Quay lại giỏ hàng
        </a>
    </div>

    <form action="${pageContext.request.contextPath}/checkout" method="post" id="checkoutForm"
          data-subtotal="${subtotal}" data-base-ship="${baseShipFee}" data-free-threshold="${freeShipThreshold}">
        <div class="row g-4">
            <div class="col-lg-7">
                <div class="card shadow-sm border-0 mb-3">
                    <div class="card-header bg-white fw-semibold">1. Hình thức nhận món</div>
                    <div class="card-body">
                        <div class="row g-3">
                            <div class="col-md-6">
                                <div class="form-check border rounded p-3 h-100">
                                    <input class="form-check-input" type="radio" name="orderType" id="typeDelivery"
                                           value="DELIVERY" checked>
                                    <label class="form-check-label fw-semibold" for="typeDelivery">
                                        <i class="bi bi-truck me-1 text-primary"></i>Giao hàng tận nơi
                                    </label>
                                    <div class="small text-muted mt-1">
                                        Phí giao hàng <fmt:formatNumber value="${baseShipFee}" type="number" />đ.
                                        Miễn phí với đơn từ <fmt:formatNumber value="${freeShipThreshold}" type="number" />đ.
                                    </div>
                                </div>
                            </div>
                            <div class="col-md-6">
                                <div class="form-check border rounded p-3 h-100">
                                    <input class="form-check-input" type="radio" name="orderType" id="typeTakeaway"
                                           value="TAKEAWAY">
                                    <label class="form-check-label fw-semibold" for="typeTakeaway">
                                        <i class="bi bi-shop-window me-1 text-success"></i>Đến lấy mang về
                                    </label>
                                    <div class="small text-muted mt-1">Phí giao hàng 0đ. Chọn giờ đến lấy tại quầy.</div>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>

                <div class="card shadow-sm border-0 mb-3">
                    <div class="card-header bg-white fw-semibold">2. Thông tin người nhận</div>
                    <div class="card-body">
                        <div class="row g-3">
                            <div class="col-md-6">
                                <label class="form-label">Họ tên người nhận <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" name="receiverName" required
                                       value="<c:out value='${sessionScope.currentUser.fullName}' />">
                            </div>
                            <div class="col-md-6">
                                <label class="form-label">Số điện thoại <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" name="receiverPhone" required
                                       value="<c:out value='${sessionScope.currentUser.phone}' />">
                            </div>
                            <div class="col-12" id="deliveryAddressGroup">
                                <label class="form-label">Địa chỉ giao hàng <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" name="deliveryAddress" id="deliveryAddressInput" required
                                       placeholder="Số nhà, tên đường, phường/xã, quận/huyện..."
                                       value="<c:out value='${sessionScope.currentUser.address}' />">
                            </div>
                            <div class="col-12 d-none" id="pickupTimeGroup">
                                <label class="form-label">Giờ hẹn đến lấy tại quầy</label>
                                <input type="datetime-local" class="form-control" name="pickupTime" id="pickupTimeInput">
                            </div>
                            <div class="col-12">
                                <label class="form-label">Ghi chú đơn hàng</label>
                                <textarea class="form-control" name="orderNote" rows="2"
                                          placeholder="VD: Gọi trước khi giao, thêm đũa muỗng..."></textarea>
                            </div>
                        </div>
                    </div>
                </div>

                <div class="card shadow-sm border-0">
                    <div class="card-header bg-white fw-semibold">3. Phương thức thanh toán</div>
                    <div class="card-body">
                        <div class="form-check mb-2">
                            <input class="form-check-input" type="radio" name="paymentMethod" id="payCod" value="COD" checked>
                            <label class="form-check-label" for="payCod">
                                <strong>Tiền mặt (COD)</strong> — Thanh toán khi nhận hàng / tại quầy
                            </label>
                        </div>
                        <div class="form-check">
                            <input class="form-check-input" type="radio" name="paymentMethod" id="payBank" value="BANK_TRANSFER">
                            <label class="form-check-label" for="payBank">
                                <strong>Chuyển khoản ngân hàng (Mã QR tĩnh)</strong>
                            </label>
                        </div>
                        <div id="qrPreviewBox" class="alert alert-light border mt-3 d-none">
                            <div class="row align-items-center g-3">
                                <div class="col-auto">
                                    <img src="${pageContext.request.contextPath}<c:out value='${not empty settings.bank_qr_image ? settings.bank_qr_image : "/assets/images/default-qr.svg"}' />"
                                         alt="QR Chuyển khoản" width="120" class="border rounded">
                                </div>
                                <div class="col small">
                                    <div><strong>Ngân hàng:</strong> <c:out value="${settings.bank_name}" /></div>
                                    <div><strong>Số tài khoản:</strong> <c:out value="${settings.bank_account_no}" /></div>
                                    <div><strong>Chủ tài khoản:</strong> <c:out value="${settings.bank_account_name}" /></div>
                                    <div class="text-muted mt-1">Sau khi bấm <em>Đặt hàng</em>, bạn sẽ nhận mã đơn hàng để ghi nội dung chuyển khoản và gửi mã giao dịch xác nhận.</div>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <div class="col-lg-5">
                <div class="card shadow-sm border-0">
                    <div class="card-header bg-white fw-semibold">Tóm tắt đơn hàng</div>
                    <div class="card-body">
                        <ul class="list-group list-group-flush mb-3">
                            <c:forEach var="item" items="${cartItems}">
                                <li class="list-group-item px-0 d-flex justify-content-between align-items-start">
                                    <div>
                                        <div class="fw-semibold">
                                            <c:out value="${item.itemName}" /> <span class="text-muted">x<c:out value="${item.quantity}" /></span>
                                        </div>
                                        <c:if test="${not empty item.itemNote}">
                                            <div class="small text-muted">Ghi chú: <c:out value="${item.itemNote}" /></div>
                                        </c:if>
                                    </div>
                                    <span class="fw-semibold">
                                        <fmt:formatNumber value="${item.lineTotal}" type="number" />đ
                                    </span>
                                </li>
                            </c:forEach>
                        </ul>

                        <div class="d-flex justify-content-between mb-2">
                            <span>Tạm tính</span>
                            <strong><fmt:formatNumber value="${subtotal}" type="number" />đ</strong>
                        </div>
                        <div class="d-flex justify-content-between mb-2">
                            <span>Phí giao hàng</span>
                            <strong id="shippingFeeDisplay">
                                <fmt:formatNumber value="${deliveryShipFee}" type="number" />đ
                            </strong>
                        </div>
                        <hr>
                        <div class="d-flex justify-content-between fs-5 mb-3">
                            <strong>Tổng thanh toán</strong>
                            <strong class="text-danger" id="grandTotalDisplay">
                                <fmt:formatNumber value="${subtotal + deliveryShipFee}" type="number" />đ
                            </strong>
                        </div>

                        <button type="submit" class="btn btn-warning w-100 fw-bold py-2">
                            <i class="bi bi-check2-circle me-1"></i>Xác nhận Đặt hàng
                        </button>
                    </div>
                </div>
            </div>
        </div>
    </form>
</main>

<script>
document.addEventListener('DOMContentLoaded', function () {
    const form = document.getElementById('checkoutForm');
    const subtotal = Number(form.dataset.subtotal) || 0;
    const baseShip = Number(form.dataset.baseShip) || 25000;
    const freeThreshold = Number(form.dataset.freeThreshold) || 300000;

    const deliveryRadio = document.getElementById('typeDelivery');
    const takeawayRadio = document.getElementById('typeTakeaway');
    const addrGroup = document.getElementById('deliveryAddressGroup');
    const addrInput = document.getElementById('deliveryAddressInput');
    const pickupGroup = document.getElementById('pickupTimeGroup');
    const shipDisplay = document.getElementById('shippingFeeDisplay');
    const totalDisplay = document.getElementById('grandTotalDisplay');
    const payBank = document.getElementById('payBank');
    const payCod = document.getElementById('payCod');
    const qrBox = document.getElementById('qrPreviewBox');

    function updateOrderTypeUI() {
        const isDelivery = deliveryRadio.checked;
        addrGroup.classList.toggle('d-none', !isDelivery);
        addrInput.required = isDelivery;
        pickupGroup.classList.toggle('d-none', isDelivery);

        const shipFee = (isDelivery && subtotal < freeThreshold) ? baseShip : 0;
        shipDisplay.textContent = shipFee.toLocaleString('vi-VN') + 'đ' + (isDelivery && shipFee === 0 ? ' (Miễn phí)' : '');
        totalDisplay.textContent = (subtotal + shipFee).toLocaleString('vi-VN') + 'đ';
    }

    function updatePaymentUI() {
        qrBox.classList.toggle('d-none', !payBank.checked);
    }

    deliveryRadio.addEventListener('change', updateOrderTypeUI);
    takeawayRadio.addEventListener('change', updateOrderTypeUI);
    payBank.addEventListener('change', updatePaymentUI);
    payCod.addEventListener('change', updatePaymentUI);
    updateOrderTypeUI();
    updatePaymentUI();
});
</script>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
