<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Sơ đồ Bàn - Nhân viên POS" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container my-4">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div>
            <h2 class="h4 fw-bold mb-0"><i class="bi bi-grid-3x3-gap me-2 text-warning"></i>Sơ đồ Bàn phục vụ</h2>
            <div class="small text-muted">Nhấn vào bàn trống để mở bàn mới, hoặc bàn đang có khách để vào màn hình POS.</div>
        </div>
        <div class="btn-group">
            <a href="${pageContext.request.contextPath}/staff/tables" class="btn btn-dark btn-sm active">Sơ đồ bàn</a>
            <a href="${pageContext.request.contextPath}/staff/reservations" class="btn btn-outline-dark btn-sm">Duyệt Đặt bàn</a>
            <a href="${pageContext.request.contextPath}/staff/orders" class="btn btn-outline-dark btn-sm">Đơn Giao hàng / Mang về</a>
        </div>
    </div>

    <form action="${pageContext.request.contextPath}/staff/tables" method="get" class="card shadow-sm border-0 mb-3">
        <div class="card-body py-2 d-flex flex-wrap align-items-center gap-2">
            <select name="area" class="form-select form-select-sm w-auto" onchange="this.form.submit()">
                <option value="">Tất cả khu vực</option>
                <c:forEach var="a" items="${areas}">
                    <option value="<c:out value='${a}' />" ${areaFilter == a ? 'selected' : ''}>
                        <c:out value="${a}" />
                    </option>
                </c:forEach>
            </select>
            <select name="status" class="form-select form-select-sm w-auto" onchange="this.form.submit()">
                <option value="">Tất cả trạng thái</option>
                <option value="AVAILABLE" ${statusFilter == 'AVAILABLE' ? 'selected' : ''}>Bàn trống</option>
                <option value="OCCUPIED" ${statusFilter == 'OCCUPIED' ? 'selected' : ''}>Đang có khách</option>
                <option value="RESERVED" ${statusFilter == 'RESERVED' ? 'selected' : ''}>Đã đặt trước</option>
                <option value="MAINTENANCE" ${statusFilter == 'MAINTENANCE' ? 'selected' : ''}>Đang bảo trì</option>
            </select>
            <div class="ms-auto d-flex flex-wrap gap-2 small">
                <span class="badge bg-success">Bàn trống</span>
                <span class="badge bg-danger">Đang có khách</span>
                <span class="badge bg-warning text-dark">Đã đặt trước</span>
                <span class="badge bg-secondary">Đang bảo trì</span>
            </div>
        </div>
    </form>

    <div class="row g-3">
        <c:forEach var="t" items="${tables}">
            <c:set var="openOrder" value="${openOrdersMap[t.id]}" />
            <c:set var="upcomingRes" value="${upcomingReservationsMap[t.id]}" />
            <c:set var="schedules" value="${tableSchedulesMap[t.id]}" />
            <c:set var="cardBorder" value="${t.status == 'OCCUPIED' ? 'border-danger' : (t.status == 'MAINTENANCE' ? 'border-secondary' : (t.status == 'RESERVED' or not empty upcomingRes or not empty schedules ? 'border-warning' : 'border-success'))}" />
            <c:set var="badgeClass" value="${t.status == 'OCCUPIED' ? 'bg-danger' : (t.status == 'MAINTENANCE' ? 'bg-secondary' : (t.status == 'RESERVED' ? 'bg-warning text-dark' : 'bg-success'))}" />

            <div class="col-6 col-md-4 col-lg-3">
                <div class="card table-card shadow-sm h-100 border-2 ${cardBorder}">
                    <div class="card-body d-flex flex-column">
                        <div class="d-flex justify-content-between align-items-start mb-2">
                            <div>
                                <h5 class="fw-bold mb-0"><c:out value="${t.tableCode}" /></h5>
                                <div class="small text-muted"><c:out value="${t.area}" /> • <c:out value="${t.capacity}" /> chỗ</div>
                            </div>
                            <span class="badge ${badgeClass}">
                                <c:choose>
                                    <c:when test="${t.status == 'AVAILABLE'}">Bàn trống</c:when>
                                    <c:when test="${t.status == 'OCCUPIED'}">Đang có khách</c:when>
                                    <c:when test="${t.status == 'RESERVED'}">Đã đặt trước</c:when>
                                    <c:when test="${t.status == 'MAINTENANCE'}">Đang bảo trì</c:when>
                                    <c:otherwise><c:out value="${t.status}" /></c:otherwise>
                                </c:choose>
                            </span>
                        </div>

                        <c:if test="${not empty openOrder}">
                            <div class="small bg-danger-subtle rounded p-2 mb-2">
                                <div class="fw-semibold"><c:out value="${openOrder.orderCode}" /></div>
                                <div class="text-muted"><i class="bi bi-clock me-1"></i>Mở lúc: <fmt:formatDate value="${openOrder.createdAt}" pattern="HH:mm dd/MM" /></div>
                                <div>Tạm tính: <strong class="text-danger"><fmt:formatNumber value="${openOrder.subtotal}" type="number" />đ</strong></div>
                                <c:if test="${openOrder.depositDeducted > 0}">
                                    <div class="text-success">Đã cọc: <fmt:formatNumber value="${openOrder.depositDeducted}" type="number" />đ</div>
                                </c:if>
                            </div>
                        </c:if>

                        <c:if test="${not empty schedules}">
                            <div class="small bg-warning-subtle rounded p-2 mb-2">
                                <div class="fw-semibold mb-1"><i class="bi bi-calendar-event me-1"></i>Lịch đặt trước:</div>
                                <c:forEach var="sr" items="${schedules}" varStatus="st">
                                    <c:if test="${st.index < 2}">
                                        <div class="mb-1">
                                            <strong><fmt:formatDate value="${sr.reservationDate}" pattern="dd/MM" /></strong>
                                            <fmt:formatDate value="${sr.reservationTime}" pattern="HH:mm" />–<c:out value="${scheduleEndTimeMap[sr.id]}" />
                                            (<c:out value="${sr.customerName}" /> • ${sr.guestCount} khách)
                                        </div>
                                    </c:if>
                                </c:forEach>
                            </div>
                        </c:if>

                        <div class="mt-auto pt-2">
                            <c:choose>
                                <c:when test="${t.status == 'OCCUPIED' and not empty openOrder}">
                                    <a href="${pageContext.request.contextPath}/staff/pos?tableId=${t.id}"
                                       class="btn btn-danger btn-sm w-100">
                                        <i class="bi bi-pencil-square me-1"></i>Vào POS gọi món
                                    </a>
                                </c:when>
                                <c:when test="${t.status == 'AVAILABLE' or t.status == 'RESERVED'}">
                                    <form action="${pageContext.request.contextPath}/staff/pos" method="post">
                                        <input type="hidden" name="action" value="open">
                                        <input type="hidden" name="tableId" value="${t.id}">
                                        <button type="submit" class="btn btn-success btn-sm w-100">
                                            <i class="bi bi-plus-circle me-1"></i>Mở bàn & Gọi món
                                        </button>
                                    </form>
                                </c:when>
                                <c:otherwise>
                                    <button type="button" class="btn btn-secondary btn-sm w-100" disabled>Đang bảo trì</button>
                                </c:otherwise>
                            </c:choose>
                        </div>
                    </div>
                </div>
            </div>
        </c:forEach>
    </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
