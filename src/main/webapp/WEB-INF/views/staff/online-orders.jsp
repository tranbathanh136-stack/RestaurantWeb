<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Quản lý Đơn Giao hàng & Mang về - Staff" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container my-4">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <h2 class="h4 fw-bold mb-0"><i class="bi bi-truck me-2 text-warning"></i>Đơn Giao hàng & Mang về</h2>
        <div class="btn-group">
            <a href="${pageContext.request.contextPath}/staff/tables" class="btn btn-outline-dark btn-sm">Sơ đồ bàn</a>
            <a href="${pageContext.request.contextPath}/staff/reservations" class="btn btn-outline-dark btn-sm">Duyệt Đặt bàn</a>
            <a href="${pageContext.request.contextPath}/staff/orders" class="btn btn-dark btn-sm active">Đơn Giao hàng / Mang về</a>
        </div>
    </div>

    <form action="${pageContext.request.contextPath}/staff/orders" method="get" class="card shadow-sm border-0 mb-3">
        <div class="card-body py-2 row g-2 align-items-center">
            <div class="col-md-3">
                <input type="text" name="keyword" class="form-control form-control-sm"
                       placeholder="Mã đơn, tên hoặc SĐT..." value="<c:out value='${keyword}' />">
            </div>
            <div class="col-md-2">
                <select name="orderType" class="form-select form-select-sm">
                    <option value="">Tất cả loại</option>
                    <option value="DELIVERY" ${orderTypeFilter == 'DELIVERY' ? 'selected' : ''}>Giao hàng</option>
                    <option value="TAKEAWAY" ${orderTypeFilter == 'TAKEAWAY' ? 'selected' : ''}>Mang về</option>
                </select>
            </div>
            <div class="col-md-3">
                <select name="status" class="form-select form-select-sm">
                    <option value="">Tất cả trạng thái</option>
                    <option value="PENDING" ${statusFilter == 'PENDING' ? 'selected' : ''}>PENDING</option>
                    <option value="CONFIRMED" ${statusFilter == 'CONFIRMED' ? 'selected' : ''}>CONFIRMED</option>
                    <option value="PREPARING" ${statusFilter == 'PREPARING' ? 'selected' : ''}>PREPARING</option>
                    <option value="READY" ${statusFilter == 'READY' ? 'selected' : ''}>READY (Mang về)</option>
                    <option value="DELIVERING" ${statusFilter == 'DELIVERING' ? 'selected' : ''}>DELIVERING (Giao hàng)</option>
                    <option value="COMPLETED" ${statusFilter == 'COMPLETED' ? 'selected' : ''}>COMPLETED</option>
                    <option value="CANCELLED" ${statusFilter == 'CANCELLED' ? 'selected' : ''}>CANCELLED</option>
                </select>
            </div>
            <div class="col-md-2">
                <input type="date" name="date" class="form-control form-control-sm" value="<c:out value='${dateFilter}' />">
            </div>
            <div class="col-md-2">
                <button type="submit" class="btn btn-warning btn-sm w-100 fw-semibold">Lọc</button>
            </div>
        </div>
    </form>

    <c:choose>
        <c:when test="${empty orders}">
            <div class="alert alert-light border text-center py-4 text-muted">Không có đơn hàng Online nào.</div>
        </c:when>
        <c:otherwise>
            <div class="row g-3">
                <c:forEach var="o" items="${orders}">
                    <c:set var="oItems" value="${itemsMap[o.id]}" />
                    <c:set var="lp" value="${latestPaymentsMap[o.id]}" />
                    <div class="col-12">
                        <div class="card shadow-sm border-0">
                            <div class="card-header bg-white d-flex flex-wrap justify-content-between align-items-center gap-2">
                                <div>
                                    <strong class="text-primary"><c:out value="${o.orderCode}" /></strong>
                                    <span class="badge ${o.orderType == 'DELIVERY' ? 'bg-primary' : 'bg-success'} ms-1">
                                        <c:out value="${o.orderType}" />
                                    </span>
                                    <span class="small text-muted ms-2">
                                        <fmt:formatDate value="${o.createdAt}" pattern="dd/MM/yyyy HH:mm" />
                                    </span>
                                </div>
                                <div class="d-flex gap-2 align-items-center">
                                    <span class="badge bg-dark"><c:out value="${o.status}" /></span>
                                    <span class="badge ${o.paymentStatus == 'PAID' ? 'bg-success' : 'bg-warning text-dark'}">
                                        <c:out value="${o.paymentStatus}" />
                                    </span>
                                    <a href="${pageContext.request.contextPath}/invoice?orderId=${o.id}" target="_blank"
                                       class="btn btn-sm btn-outline-dark">In Bill</a>
                                </div>
                            </div>
                            <div class="card-body small">
                                <div class="row g-3">
                                    <div class="col-md-5">
                                        <div><strong>Người nhận:</strong> <c:out value="${o.receiverName}" /> — <c:out value="${o.receiverPhone}" /></div>
                                        <c:if test="${o.orderType == 'DELIVERY'}">
                                            <div><strong>Địa chỉ:</strong> <c:out value="${o.deliveryAddress}" /></div>
                                        </c:if>
                                        <c:if test="${o.orderType == 'TAKEAWAY' and not empty o.pickupTime}">
                                            <div><strong>Giờ hẹn lấy:</strong> <fmt:formatDate value="${o.pickupTime}" pattern="dd/MM/yyyy HH:mm" /></div>
                                        </c:if>
                                        <c:if test="${not empty o.orderNote}">
                                            <div><strong>Ghi chú:</strong> <c:out value="${o.orderNote}" /></div>
                                        </c:if>
                                    </div>

                                    <div class="col-md-4">
                                        <div>Tạm tính: <fmt:formatNumber value="${o.subtotal}" type="number" />đ | Ship: <fmt:formatNumber value="${o.shippingFee}" type="number" />đ</div>
                                        <div class="fs-6 fw-bold text-danger">Tổng: <fmt:formatNumber value="${o.totalAmount}" type="number" />đ</div>
                                        <c:if test="${not empty lp}">
                                            <div>PT thanh toán: <strong><c:out value="${lp.paymentMethod}" /></strong> (<c:out value="${lp.status}" />)</div>
                                            <c:if test="${not empty lp.transferReference}">
                                                <div class="text-primary">Mã CK: <strong><c:out value="${lp.transferReference}" /></strong></div>
                                            </c:if>
                                        </c:if>
                                    </div>

                                    <div class="col-md-3 d-flex flex-column gap-1">
                                        <c:if test="${not empty lp and lp.paymentMethod == 'BANK_TRANSFER' and o.paymentStatus != 'PAID' and o.status != 'CANCELLED'}">
                                            <form action="${pageContext.request.contextPath}/staff/orders" method="post">
                                                <input type="hidden" name="action" value="verify-payment">
                                                <input type="hidden" name="orderId" value="${o.id}">
                                                <button type="submit" class="btn btn-sm btn-outline-primary w-100">Xác nhận đã chuyển khoản</button>
                                            </form>
                                        </c:if>

                                        <c:if test="${o.status == 'PENDING'}">
                                            <form action="${pageContext.request.contextPath}/staff/orders" method="post">
                                                <input type="hidden" name="action" value="update-status">
                                                <input type="hidden" name="orderId" value="${o.id}">
                                                <input type="hidden" name="nextStatus" value="CONFIRMED">
                                                <button type="submit" class="btn btn-sm btn-primary w-100">Duyệt đơn (CONFIRMED)</button>
                                            </form>
                                        </c:if>
                                        <c:if test="${o.status == 'CONFIRMED'}">
                                            <form action="${pageContext.request.contextPath}/staff/orders" method="post">
                                                <input type="hidden" name="action" value="update-status">
                                                <input type="hidden" name="orderId" value="${o.id}">
                                                <input type="hidden" name="nextStatus" value="PREPARING">
                                                <button type="submit" class="btn btn-sm btn-warning w-100">Chuyển bếp (PREPARING)</button>
                                            </form>
                                        </c:if>
                                        <c:if test="${o.status == 'PREPARING' and o.orderType == 'TAKEAWAY'}">
                                            <form action="${pageContext.request.contextPath}/staff/orders" method="post">
                                                <input type="hidden" name="action" value="update-status">
                                                <input type="hidden" name="orderId" value="${o.id}">
                                                <input type="hidden" name="nextStatus" value="READY">
                                                <button type="submit" class="btn btn-sm btn-info w-100">Sẵn sàng lấy (READY)</button>
                                            </form>
                                        </c:if>
                                        <c:if test="${o.status == 'PREPARING' and o.orderType == 'DELIVERY'}">
                                            <form action="${pageContext.request.contextPath}/staff/orders" method="post">
                                                <input type="hidden" name="action" value="update-status">
                                                <input type="hidden" name="orderId" value="${o.id}">
                                                <input type="hidden" name="nextStatus" value="DELIVERING">
                                                <button type="submit" class="btn btn-sm btn-info w-100">Bắt đầu giao (DELIVERING)</button>
                                            </form>
                                        </c:if>
                                        <c:if test="${o.status == 'READY' or o.status == 'DELIVERING'}">
                                            <form action="${pageContext.request.contextPath}/staff/orders" method="post">
                                                <input type="hidden" name="action" value="update-status">
                                                <input type="hidden" name="orderId" value="${o.id}">
                                                <input type="hidden" name="nextStatus" value="COMPLETED">
                                                <button type="submit" class="btn btn-sm btn-success w-100 fw-bold">Hoàn tất & Thu tiền</button>
                                            </form>
                                        </c:if>
                                        <c:if test="${o.status == 'PENDING' or o.status == 'CONFIRMED' or o.status == 'DELIVERING' or o.status == 'READY'}">
                                            <form action="${pageContext.request.contextPath}/staff/orders" method="post"
                                                  onsubmit="return confirm('Xác nhận hủy đơn hàng này?');">
                                                <input type="hidden" name="action" value="update-status">
                                                <input type="hidden" name="orderId" value="${o.id}">
                                                <input type="hidden" name="nextStatus" value="CANCELLED">
                                                <button type="submit" class="btn btn-sm btn-outline-danger w-100">Hủy đơn</button>
                                            </form>
                                        </c:if>
                                    </div>
                                </div>

                                <div class="mt-2 pt-2 border-top">
                                    <strong>Món đặt:</strong>
                                    <c:forEach var="it" items="${oItems}" varStatus="st">
                                        <c:out value="${it.itemName}" /> x<c:out value="${it.quantity}" />
                                        <c:if test="${not empty it.itemNote}"> (<em><c:out value="${it.itemNote}" /></em>)</c:if><c:if test="${!st.last}">, </c:if>
                                    </c:forEach>
                                </div>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
