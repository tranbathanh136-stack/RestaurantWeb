<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Quản lý Đặt bàn trước - Staff" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container my-4">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <h2 class="h4 fw-bold mb-0"><i class="bi bi-calendar-check me-2 text-warning"></i>Duyệt Đặt bàn & Check-in</h2>
        <div class="btn-group">
            <a href="${pageContext.request.contextPath}/staff/tables" class="btn btn-outline-dark btn-sm">Sơ đồ bàn</a>
            <a href="${pageContext.request.contextPath}/staff/reservations" class="btn btn-dark btn-sm active">Duyệt Đặt bàn</a>
            <a href="${pageContext.request.contextPath}/staff/orders" class="btn btn-outline-dark btn-sm">Đơn Giao hàng / Mang về</a>
        </div>
    </div>

    <form action="${pageContext.request.contextPath}/staff/reservations" method="get" class="card shadow-sm border-0 mb-3">
        <div class="card-body py-2 row g-2 align-items-center">
            <div class="col-md-4">
                <input type="text" name="keyword" class="form-control form-control-sm"
                       placeholder="Tìm mã đặt bàn, tên hoặc SĐT khách..." value="<c:out value='${keyword}' />">
            </div>
            <div class="col-md-3">
                <input type="date" name="date" class="form-control form-control-sm" value="<c:out value='${dateFilter}' />">
            </div>
            <div class="col-md-3">
                <select name="status" class="form-select form-select-sm">
                    <option value="">Tất cả trạng thái</option>
                    <option value="PENDING" ${statusFilter == 'PENDING' ? 'selected' : ''}>Chờ duyệt (PENDING)</option>
                    <option value="CONFIRMED" ${statusFilter == 'CONFIRMED' ? 'selected' : ''}>Đã duyệt (CONFIRMED)</option>
                    <option value="CHECKED_IN" ${statusFilter == 'CHECKED_IN' ? 'selected' : ''}>Đã Check-in</option>
                    <option value="COMPLETED" ${statusFilter == 'COMPLETED' ? 'selected' : ''}>Hoàn tất</option>
                    <option value="CANCELLED" ${statusFilter == 'CANCELLED' ? 'selected' : ''}>Đã hủy</option>
                    <option value="NO_SHOW" ${statusFilter == 'NO_SHOW' ? 'selected' : ''}>Không đến (NO_SHOW)</option>
                </select>
            </div>
            <div class="col-md-2">
                <button type="submit" class="btn btn-warning btn-sm w-100 fw-semibold">Lọc</button>
            </div>
        </div>
    </form>

    <c:choose>
        <c:when test="${empty reservations}">
            <div class="alert alert-light border text-center py-4 text-muted">Không tìm thấy phiếu đặt bàn nào.</div>
        </c:when>
        <c:otherwise>
            <div class="row g-3">
                <c:forEach var="r" items="${reservations}">
                    <c:set var="rItems" value="${itemsMap[r.id]}" />
                    <c:set var="rPayments" value="${paymentsMap[r.id]}" />
                    <c:set var="availTables" value="${availableTablesMap[r.id]}" />
                    <div class="col-12">
                        <div class="card shadow-sm border-0">
                            <div class="card-header bg-white d-flex flex-wrap justify-content-between align-items-center gap-2">
                                <div>
                                    <strong class="text-primary"><c:out value="${r.reservationCode}" /></strong>
                                    — <fmt:formatDate value="${r.reservationDate}" pattern="dd/MM/yyyy" />
                                    lúc <strong><fmt:formatDate value="${r.reservationTime}" pattern="HH:mm" /></strong>
                                    (<c:out value="${r.guestCount}" /> khách)
                                </div>
                                <div class="d-flex gap-2 align-items-center">
                                    <c:if test="${not empty r.tableCode}">
                                        <span class="badge bg-dark">Bàn: <c:out value="${r.tableCode}" /></span>
                                    </c:if>
                                    <span class="badge ${r.status == 'CONFIRMED' ? 'bg-success' : (r.status == 'PENDING' ? 'bg-warning text-dark' : 'bg-secondary')}">
                                        <c:out value="${r.status}" />
                                    </span>
                                </div>
                            </div>
                            <div class="card-body">
                                <div class="row g-3 small">
                                    <div class="col-md-5">
                                        <div><strong>Khách hàng:</strong> <c:out value="${r.customerName}" /> — <c:out value="${r.customerPhone}" /></div>
                                        <div><strong>Khu vực mong muốn:</strong> <c:out value="${not empty r.areaPreference ? r.areaPreference : 'Bất kỳ'}" /></div>
                                        <c:if test="${not empty r.note}">
                                            <div><strong>Ghi chú:</strong> <c:out value="${r.note}" /></div>
                                        </c:if>
                                    </div>
                                    <div class="col-md-4">
                                        <c:choose>
                                            <c:when test="${r.hasPreorder}">
                                                <div><strong>Đặt món trước:</strong> <fmt:formatNumber value="${r.preorderSubtotal}" type="number" />đ</div>
                                                <div>
                                                    <strong>Tiền cọc (30%):</strong>
                                                    <span class="text-danger fw-bold"><fmt:formatNumber value="${r.depositRequired}" type="number" />đ</span>
                                                    <span class="badge ${r.depositStatus == 'PAID' ? 'bg-success' : 'bg-danger'} ms-1">
                                                        <c:out value="${r.depositStatus}" />
                                                    </span>
                                                </div>
                                                <c:forEach var="p" items="${rPayments}">
                                                    <c:if test="${not empty p.transferReference}">
                                                        <div class="text-primary">Mã CK khách gửi: <strong><c:out value="${p.transferReference}" /></strong> (<c:out value="${p.status}" />)</div>
                                                    </c:if>
                                                </c:forEach>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="text-muted">Chỉ đặt bàn (không đặt món trước, không cần cọc).</span>
                                            </c:otherwise>
                                        </c:choose>
                                    </div>
                                    <div class="col-md-3 text-md-end">
                                        <c:if test="${r.status == 'PENDING' and r.hasPreorder and r.depositStatus == 'UNPAID'}">
                                            <form action="${pageContext.request.contextPath}/staff/reservations" method="post" class="mb-2">
                                                <input type="hidden" name="action" value="verify-deposit">
                                                <input type="hidden" name="reservationId" value="${r.id}">
                                                <button type="submit" class="btn btn-sm btn-primary w-100">
                                                    <i class="bi bi-check-circle me-1"></i>Xác nhận đã nhận cọc
                                                </button>
                                            </form>
                                        </c:if>

                                        <c:if test="${r.status == 'PENDING' and (not r.hasPreorder or r.depositStatus == 'PAID')}">
                                            <form action="${pageContext.request.contextPath}/staff/reservations" method="post" class="mb-2">
                                                <input type="hidden" name="action" value="approve">
                                                <input type="hidden" name="reservationId" value="${r.id}">
                                                <div class="input-group input-group-sm">
                                                    <select name="tableId" class="form-select" required>
                                                        <option value="">Chọn bàn trống...</option>
                                                        <c:forEach var="tb" items="${availTables}">
                                                            <option value="${tb.id}">
                                                                <c:out value="${tb.tableCode}" /> (<c:out value="${tb.area}" />, <c:out value="${tb.capacity}" /> chỗ)
                                                            </option>
                                                        </c:forEach>
                                                    </select>
                                                    <button type="submit" class="btn btn-success">Duyệt</button>
                                                </div>
                                                <c:if test="${empty availTables}">
                                                    <div class="text-danger small mt-1">Hết bàn trống đủ chỗ trong khung giờ 120 phút!</div>
                                                </c:if>
                                            </form>
                                        </c:if>

                                        <c:if test="${r.status == 'CONFIRMED'}">
                                            <form action="${pageContext.request.contextPath}/staff/reservations/checkin" method="post" class="mb-2">
                                                <input type="hidden" name="action" value="checkin">
                                                <input type="hidden" name="reservationId" value="${r.id}">
                                                <button type="submit" class="btn btn-sm btn-success w-100 fw-bold">
                                                    <i class="bi bi-box-arrow-in-right me-1"></i>Check-in nhận bàn
                                                </button>
                                            </form>
                                            <form action="${pageContext.request.contextPath}/staff/reservations" method="post" class="d-inline"
                                                  onsubmit="return confirm('Đánh dấu khách không đến (NO_SHOW)?');">
                                                <input type="hidden" name="action" value="no-show">
                                                <input type="hidden" name="reservationId" value="${r.id}">
                                                <button type="submit" class="btn btn-sm btn-outline-secondary">No-Show</button>
                                            </form>
                                        </c:if>

                                        <c:if test="${r.status == 'PENDING' or r.status == 'CONFIRMED'}">
                                            <form action="${pageContext.request.contextPath}/staff/reservations" method="post" class="d-inline"
                                                  onsubmit="return confirm('Hủy phiếu đặt bàn này?');">
                                                <input type="hidden" name="action" value="cancel">
                                                <input type="hidden" name="reservationId" value="${r.id}">
                                                <button type="submit" class="btn btn-sm btn-outline-danger">Hủy</button>
                                            </form>
                                        </c:if>
                                    </div>
                                </div>

                                <c:if test="${not empty rItems}">
                                    <div class="mt-2 pt-2 border-top small">
                                        <strong>Món đặt trước:</strong>
                                        <c:forEach var="ri" items="${rItems}" varStatus="st">
                                            <c:out value="${ri.itemName}" /> x<c:out value="${ri.quantity}" />
                                            <c:if test="${not empty ri.itemNote}"> (<em><c:out value="${ri.itemNote}" /></em>)</c:if><c:if test="${!st.last}">, </c:if>
                                        </c:forEach>
                                    </div>
                                </c:if>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
