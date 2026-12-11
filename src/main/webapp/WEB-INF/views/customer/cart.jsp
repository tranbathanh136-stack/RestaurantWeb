<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main id="cart-page-root"
      class="container my-4"
      data-shipping-fee="${shippingFee}"
      data-free-threshold="${freeShippingThreshold}">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
        <div>
            <h1 class="h3 fw-bold mb-1">
                <i class="bi bi-cart3 text-warning me-2"></i>Giỏ hàng của bạn
            </h1>
            <p class="text-muted small mb-0">
                Kiểm tra món ăn, điều chỉnh số lượng hoặc thêm ghi chú chế biến trước khi đặt đơn.
            </p>
        </div>
        <a href="${pageContext.request.contextPath}/menu" class="btn btn-outline-dark btn-sm">
            <i class="bi bi-plus-circle me-1"></i>Chọn thêm món
        </a>
    </div>

    <c:if test="${not empty unavailableItemIds}">
        <div class="alert alert-warning" role="alert">
            <i class="bi bi-exclamation-triangle-fill me-2"></i>
            Một số món trong giỏ hàng hiện đã <strong>Tạm hết</strong> hoặc ngừng phục vụ. Vui lòng xóa các món đó trước khi thanh toán.
        </div>
    </c:if>

    <!-- Empty state -->
    <div id="cart-empty-wrapper" class="card border-0 shadow-sm text-center py-5 <c:if test='${not empty cartItems}'>d-none</c:if>">
        <div class="card-body">
            <i class="bi bi-cart-x fs-1 text-muted d-block mb-3"></i>
            <h2 class="h5 fw-bold">Giỏ hàng đang trống</h2>
            <p class="text-muted small mb-3">Hãy chọn những món ăn yêu thích từ thực đơn để bắt đầu đặt hàng hoặc đặt bàn kèm món.</p>
            <a href="${pageContext.request.contextPath}/menu" class="btn btn-warning fw-semibold">
                <i class="bi bi-book me-1"></i>Xem Thực đơn ngay
            </a>
        </div>
    </div>

    <!-- Cart Content -->
    <div id="cart-content-wrapper" class="row g-4 <c:if test='${empty cartItems}'>d-none</c:if>">
        <div class="col-lg-8">
            <div class="card border-0 shadow-sm">
                <div class="card-header bg-white py-3 d-flex justify-content-between align-items-center">
                    <span class="fw-bold">Danh sách món đã chọn</span>
                    <button type="button" id="btn-clear-cart" class="btn btn-outline-danger btn-sm">
                        <i class="bi bi-trash3 me-1"></i>Xóa tất cả
                    </button>
                </div>
                <div class="card-body p-0">
                    <div class="table-responsive">
                        <table class="table align-middle mb-0">
                            <thead class="table-light">
                                <tr>
                                    <th>Món ăn</th>
                                    <th>Ghi chú món</th>
                                    <th>Số lượng</th>
                                    <th class="text-end">Thành tiền</th>
                                    <th class="text-end">Xóa</th>
                                </tr>
                            </thead>
                            <tbody id="cart-items-tbody">
                                <c:forEach var="item" items="${cartItems}" varStatus="st">
                                    <c:set var="imgSrc" value="${not empty item.imageUrl ? item.imageUrl : '/assets/images/default-dish.svg'}" />
                                    <c:set var="isUnavailable" value="false" />
                                    <c:forEach var="uid" items="${unavailableItemIds}">
                                        <c:if test="${uid == item.menuItemId}">
                                            <c:set var="isUnavailable" value="true" />
                                        </c:if>
                                    </c:forEach>
                                    <tr data-cart-index="${st.index}" class="<c:if test='${isUnavailable}'>table-warning</c:if>">
                                        <td>
                                            <div class="d-flex align-items-center gap-3">
                                                <img src="${pageContext.request.contextPath}${imgSrc}"
                                                     alt="<c:out value='${item.itemName}' />"
                                                     class="rounded border"
                                                     style="width:64px;height:64px;object-fit:cover;"
                                                     onerror="this.src='${pageContext.request.contextPath}/assets/images/default-dish.svg'">
                                                <div>
                                                    <a href="${pageContext.request.contextPath}/menu/detail?id=${item.menuItemId}"
                                                       class="fw-semibold text-dark text-decoration-none">
                                                        <c:out value="${item.itemName}" />
                                                    </a>
                                                    <div class="small text-muted">
                                                        <fmt:formatNumber value="${item.unitPrice}" type="number" groupingUsed="true" />đ / phần
                                                    </div>
                                                    <c:if test="${isUnavailable}">
                                                        <span class="badge bg-danger">Tạm hết món</span>
                                                    </c:if>
                                                </div>
                                            </div>
                                        </td>
                                        <td>
                                            <div class="input-group input-group-sm">
                                                <input type="text" class="form-control js-cart-note-input" maxlength="255"
                                                       value="<c:out value='${item.itemNote}' />"
                                                       placeholder="Ít cay, không hành...">
                                                <button type="button" class="btn btn-outline-secondary js-cart-save-note" title="Lưu ghi chú">
                                                    <i class="bi bi-check2"></i>
                                                </button>
                                            </div>
                                        </td>
                                        <td style="width:140px;">
                                            <div class="input-group input-group-sm">
                                                <button type="button" class="btn btn-outline-secondary js-cart-qty-dec">-</button>
                                                <input type="number" class="form-control text-center js-cart-qty-input"
                                                       min="1" max="99" value="${item.quantity}">
                                                <button type="button" class="btn btn-outline-secondary js-cart-qty-inc">+</button>
                                            </div>
                                        </td>
                                        <td class="text-end fw-semibold text-nowrap">
                                            <fmt:formatNumber value="${item.lineTotal}" type="number" groupingUsed="true" />đ
                                        </td>
                                        <td class="text-end">
                                            <button type="button" class="btn btn-sm btn-outline-danger js-cart-remove" title="Xóa món">
                                                <i class="bi bi-trash"></i>
                                            </button>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </div>

        <div class="col-lg-4">
            <div class="card border-0 shadow-sm">
                <div class="card-header bg-dark text-white py-3 fw-bold">
                    Tóm tắt giỏ hàng
                </div>
                <div class="card-body">
                    <div class="d-flex justify-content-between mb-2">
                        <span class="text-muted">Tổng số phần:</span>
                        <span id="cart-total-items" class="fw-semibold">${cartTotalItems}</span>
                    </div>
                    <div class="d-flex justify-content-between mb-2">
                        <span class="text-muted">Tạm tính tiền món:</span>
                        <span id="cart-subtotal" class="fw-bold text-danger fs-5">
                            <fmt:formatNumber value="${cartSubtotal}" type="number" groupingUsed="true" />đ
                        </span>
                    </div>
                    <div class="d-flex justify-content-between mb-3 pb-3 border-bottom small">
                        <span class="text-muted">Phí giao hàng dự kiến (Delivery):</span>
                        <span id="cart-shipping-estimate" class="fw-semibold">
                            <c:choose>
                                <c:when test="${cartSubtotal >= freeShippingThreshold or cartSubtotal <= 0}">
                                    <span class="text-success">Miễn phí (0đ)</span>
                                </c:when>
                                <c:otherwise>
                                    <fmt:formatNumber value="${shippingFee}" type="number" groupingUsed="true" />đ
                                </c:otherwise>
                            </c:choose>
                        </span>
                    </div>

                    <div id="cart-freeship-hint"
                         class="alert alert-light border small py-2 mb-3 <c:if test='${cartSubtotal >= freeShippingThreshold or cartSubtotal <= 0}'>d-none</c:if>">
                        Mua thêm
                        <strong><fmt:formatNumber value="${freeShippingThreshold - cartSubtotal}" type="number" groupingUsed="true" />đ</strong>
                        để được miễn phí giao hàng (từ
                        <fmt:formatNumber value="${freeShippingThreshold}" type="number" groupingUsed="true" />đ).
                    </div>

                    <c:if test="${empty sessionScope.currentUser}">
                        <div class="alert alert-info small py-2 mb-3">
                            <i class="bi bi-info-circle me-1"></i>
                            Bạn đang xem ở chế độ <strong>Khách (Guest)</strong>. Khi bấm đặt đơn hoặc đặt bàn, hệ thống sẽ mời bạn đăng nhập và vẫn giữ nguyên giỏ hàng này.
                        </div>
                    </c:if>

                    <div class="d-grid gap-2">
                        <a href="${pageContext.request.contextPath}/checkout" class="btn btn-warning fw-semibold py-2">
                            <i class="bi bi-bag-check me-1"></i>Tiến hành Đặt Giao hàng / Mang về
                        </a>
                        <a href="${pageContext.request.contextPath}/reservation/create?fromCart=1" class="btn btn-outline-dark py-2">
                            <i class="bi bi-calendar2-check me-1"></i>Dùng giỏ hàng để Đặt bàn trước
                        </a>
                    </div>
                </div>
            </div>
        </div>
    </div>
</main>

<script defer src="${pageContext.request.contextPath}/assets/js/customer.js"></script>
<jsp:include page="/WEB-INF/views/common/footer.jsp" />
