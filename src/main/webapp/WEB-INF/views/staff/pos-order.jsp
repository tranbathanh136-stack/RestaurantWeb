<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="POS Bàn ${table.tableCode}" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container-fluid px-lg-4 my-3" id="posRoot"
      data-order-id="${order.id}" data-table-id="${table.id}">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div>
            <h2 class="h4 fw-bold mb-0">
                <i class="bi bi-terminal me-2 text-warning"></i>
                POS Bàn <c:out value="${table.tableCode}" /> (<c:out value="${table.area}" />)
                — <span class="text-primary"><c:out value="${order.orderCode}" /></span>
            </h2>
            <div class="small text-muted">
                <i class="bi bi-clock me-1"></i>Mở bàn &amp; gọi món lúc: <strong><fmt:formatDate value="${order.createdAt}" pattern="dd/MM/yyyy HH:mm" /></strong>
                <c:if test="${not empty order.updatedAt}">
                    | Cập nhật gần nhất: <fmt:formatDate value="${order.updatedAt}" pattern="HH:mm" />
                </c:if>
                <c:if test="${not empty order.staffName}">
                    | <span class="text-dark fw-semibold"><i class="bi bi-person-check me-1 text-success"></i>NV phụ trách: <c:out value="${order.staffName}" /> (@<c:out value="${order.staffUsername}" />)</span>
                </c:if>
            </div>
        </div>
        <div class="d-flex gap-2">
            <a href="${pageContext.request.contextPath}/invoice?orderId=${order.id}" target="_blank"
               class="btn btn-outline-dark btn-sm">
                <i class="bi bi-printer me-1"></i>Xem tạm tính / In bill
            </a>
            <a href="${pageContext.request.contextPath}/staff/tables" class="btn btn-outline-secondary btn-sm">
                <i class="bi bi-arrow-left me-1"></i>Về Sơ đồ bàn
            </a>
        </div>
    </div>

    <div id="posAlertBox" class="alert alert-danger d-none py-2 small" role="alert"></div>

    <div class="row g-3">
        <div class="col-lg-6">
            <div class="card shadow-sm border-0 h-100">
                <div class="card-header bg-white">
                    <div class="row g-2 align-items-center">
                        <div class="col-md-7">
                            <input type="text" id="posMenuSearch" class="form-control form-control-sm"
                                   placeholder="Tìm nhanh tên món...">
                        </div>
                        <div class="col-md-5">
                            <select id="posCategoryFilter" class="form-select form-select-sm">
                                <option value="">Tất cả danh mục</option>
                                <c:forEach var="cat" items="${categories}">
                                    <option value="${cat.id}"><c:out value="${cat.name}" /></option>
                                </c:forEach>
                            </select>
                        </div>
                    </div>
                    <div class="mt-2">
                        <input type="text" id="posDefaultNote" class="form-control form-control-sm"
                               placeholder="Ghi chú chế biến áp dụng khi bấm Thêm (VD: ít cay, không hành)...">
                    </div>
                </div>
                <div class="card-body" style="max-height: 70vh; overflow-y: auto;">
                    <div class="row g-2" id="posMenuGrid">
                        <c:forEach var="m" items="${menuItems}">
                            <div class="col-6 col-md-4 pos-menu-card"
                                 data-category-id="${m.categoryId}"
                                 data-name="<c:out value='${m.name}' />">
                                <div class="card h-100 border">
                                    <img src="${pageContext.request.contextPath}<c:out value='${not empty m.imageUrl ? m.imageUrl : "/assets/images/default-dish.svg"}' />"
                                         class="card-img-top" style="height: 95px; object-fit: cover;" alt="<c:out value='${m.name}' />">
                                    <div class="card-body p-2 d-flex flex-column">
                                        <div class="small fw-semibold"><c:out value="${m.name}" /></div>
                                        <div class="small text-danger fw-bold mb-2 pos-price-label" data-base-price="${m.price}">
                                            <fmt:formatNumber value="${m.price}" type="number" />đ
                                        </div>
                                        <c:set var="hasSize" value="${m.categoryId != 6 or fn:contains(m.name, 'Trà') or fn:contains(m.name, 'Nước ép') or fn:contains(m.name, 'Cà phê')}" />
                                        <div class="d-flex align-items-center gap-1 mt-auto">
                                            <c:if test="${hasSize}">
                                                <select class="form-select form-select-sm pos-size-select" style="width:auto;min-width:74px;" aria-label="Chọn cỡ phần">
                                                    <option value="MEDIUM" selected>Vừa</option>
                                                    <option value="LARGE">Lớn</option>
                                                </select>
                                            </c:if>
                                            <button type="button" class="btn btn-warning btn-sm flex-grow-1 text-nowrap pos-add-btn"
                                                    data-menu-id="${m.id}">
                                                <i class="bi bi-plus-lg"></i> Thêm
                                            </button>
                                        </div>
                                    </div>
                                </div>
                            </div>
                        </c:forEach>
                    </div>
                </div>
            </div>
        </div>

        <div class="col-lg-6">
            <div class="card shadow-sm border-0">
                <div class="card-header bg-dark text-white d-flex justify-content-between align-items-center">
                    <span><i class="bi bi-list-ul me-1"></i>Danh sách món đã gọi</span>
                    <span class="badge bg-warning text-dark">AJAX Realtime</span>
                </div>
                <div class="table-responsive" style="max-height: 45vh; overflow-y: auto;">
                    <table class="table table-sm table-hover align-middle mb-0">
                        <thead class="table-light sticky-top">
                            <tr>
                                <th>Món</th>
                                <th class="text-center" style="width: 110px;">SL</th>
                                <th style="width: 125px;">Trạng thái</th>
                                <th class="text-end">Thành tiền</th>
                                <th class="text-center" style="width: 45px;">Hủy</th>
                            </tr>
                        </thead>
                        <tbody id="posOrderItemsBody">
                            <c:choose>
                                <c:when test="${empty orderItems}">
                                    <tr>
                                        <td colspan="5" class="text-center py-4 text-muted">Chưa có món nào. Chọn món ở cột trái để thêm.</td>
                                    </tr>
                                </c:when>
                                <c:otherwise>
                                    <c:forEach var="it" items="${orderItems}">
                                        <tr class="${it.itemStatus == 'CANCELLED' ? 'table-secondary text-decoration-line-through text-muted' : ''}">
                                            <td>
                                                <div class="fw-semibold small"><c:out value="${it.itemName}" /></div>
                                                <c:if test="${not empty it.itemNote}">
                                                    <div class="small text-muted fst-italic"><c:out value="${it.itemNote}" /></div>
                                                </c:if>
                                            </td>
                                            <td class="text-center">
                                                <c:if test="${it.itemStatus != 'CANCELLED'}">
                                                    <div class="btn-group btn-group-sm">
                                                        <button type="button" class="btn btn-outline-secondary pos-qty-btn"
                                                                data-item-id="${it.id}" data-qty="${it.quantity - 1}"
                                                                ${it.quantity <= 1 ? 'disabled' : ''}>-</button>
                                                        <span class="btn btn-light disabled px-2"><c:out value="${it.quantity}" /></span>
                                                        <button type="button" class="btn btn-outline-secondary pos-qty-btn"
                                                                data-item-id="${it.id}" data-qty="${it.quantity + 1}">+</button>
                                                    </div>
                                                </c:if>
                                                <c:if test="${it.itemStatus == 'CANCELLED'}">
                                                    <c:out value="${it.quantity}" />
                                                </c:if>
                                            </td>
                                            <td>
                                                <c:choose>
                                                    <c:when test="${it.itemStatus == 'CANCELLED'}">
                                                        <span class="badge bg-secondary">Đã hủy</span>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <select class="form-select form-select-sm pos-status-select" data-item-id="${it.id}">
                                                            <option value="PENDING" ${it.itemStatus == 'PENDING' ? 'selected' : ''}>Chờ chế biến</option>
                                                            <option value="PREPARING" ${it.itemStatus == 'PREPARING' ? 'selected' : ''}>Đang làm</option>
                                                            <option value="SERVED" ${it.itemStatus == 'SERVED' ? 'selected' : ''}>Đã lên món</option>
                                                        </select>
                                                    </c:otherwise>
                                                </c:choose>
                                            </td>
                                            <td class="text-end small fw-semibold">
                                                <fmt:formatNumber value="${it.lineTotal}" type="number" />đ
                                            </td>
                                            <td class="text-center">
                                                <c:if test="${it.itemStatus != 'CANCELLED'}">
                                                    <button type="button" class="btn btn-sm btn-outline-danger pos-cancel-btn"
                                                            data-item-id="${it.id}" title="Hủy món">
                                                        <i class="bi bi-x-lg"></i>
                                                    </button>
                                                </c:if>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                </c:otherwise>
                            </c:choose>
                        </tbody>
                    </table>
                </div>

                <div class="card-body border-top">
                    <div class="d-flex justify-content-between mb-1">
                        <span>Tổng tiền món (Tạm tính):</span>
                        <strong id="posSubtotal"><fmt:formatNumber value="${order.subtotal}" type="number" />đ</strong>
                    </div>
                    <div class="d-flex justify-content-between mb-1 text-success">
                        <span>Tiền cọc đã khấu trừ:</span>
                        <strong id="posDeposit">-<fmt:formatNumber value="${order.depositDeducted}" type="number" />đ</strong>
                    </div>
                    <div class="d-flex justify-content-between fs-5 fw-bold text-danger mb-3">
                        <span>Còn phải thu:</span>
                        <span id="posTotalAmount"><fmt:formatNumber value="${order.totalAmount}" type="number" />đ</span>
                    </div>

                    <form action="${pageContext.request.contextPath}/staff/pos/checkout" method="post"
                          data-staff-name="<c:out value='${sessionScope.currentUser.fullName}' />"
                          onsubmit="return confirm('Xác nhận bạn (' + this.dataset.staffName + ') đã thu đủ tiền, chốt thanh toán và giải phóng bàn này?');">
                        <input type="hidden" name="action" value="checkout">
                        <input type="hidden" name="orderId" value="${order.id}">
                        <input type="hidden" name="tableId" value="${table.id}">

                        <div class="row g-2 align-items-center mb-3">
                            <div class="col-sm-6">
                                <select name="paymentMethod" id="posPayMethod" class="form-select form-select-sm">
                                    <option value="CASH">Tiền mặt tại quầy</option>
                                    <option value="BANK_TRANSFER">Chuyển khoản QR</option>
                                </select>
                            </div>
                            <div class="col-sm-6">
                                <button type="submit" class="btn btn-success btn-sm w-100 fw-bold">
                                    <i class="bi bi-cash-coin me-1"></i>Chốt thanh toán & Giải phóng bàn
                                </button>
                            </div>
                        </div>

                        <div id="posQrBox" class="alert alert-light border small d-none mb-2">
                            <div class="d-flex align-items-center gap-3">
                                <img src="${pageContext.request.contextPath}<c:out value='${not empty settings.bank_qr_image ? settings.bank_qr_image : "/assets/images/default-qr.svg"}' />"
                                     alt="QR" width="80" class="border rounded">
                                <div>
                                    <strong><c:out value="${settings.bank_name}" /></strong> - <c:out value="${settings.bank_account_no}" /><br>
                                    <c:out value="${settings.bank_account_name}" /> | Nội dung: <strong><c:out value="${order.orderCode}" /></strong>
                                </div>
                            </div>
                        </div>
                    </form>

                    <c:if test="${empty order.reservationId and order.depositDeducted == 0}">
                        <form action="${pageContext.request.contextPath}/staff/pos" method="post" class="text-end"
                              onsubmit="return confirm('Hủy mở bàn trống này và trả về trạng thái Bàn trống?');">
                            <input type="hidden" name="action" value="cancel-empty">
                            <input type="hidden" name="orderId" value="${order.id}">
                            <input type="hidden" name="tableId" value="${table.id}">
                            <button type="submit" class="btn btn-link btn-sm text-muted p-0">Đóng bàn trống (nếu mở nhầm)</button>
                        </form>
                    </c:if>
                </div>
            </div>
        </div>
    </div>
</main>

<script src="${pageContext.request.contextPath}/assets/js/pos.js"></script>
<jsp:include page="/WEB-INF/views/common/footer.jsp" />
