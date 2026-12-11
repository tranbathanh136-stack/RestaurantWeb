<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="Đối soát & Truy vết nhân viên - Quản trị" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container-fluid px-3 px-lg-4 my-4">
    <div class="row g-4">
        <div class="col-12 col-lg-3 col-xl-2">
            <jsp:include page="/WEB-INF/views/admin/_sidebar.jsp" />
        </div>
        <div class="col-12 col-lg-9 col-xl-10">

            <div class="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-3">
                <div>
                    <h2 class="h4 fw-bold mb-0">
                        <i class="bi bi-shield-check me-2 text-warning"></i>Đối soát &amp; Truy vết trách nhiệm nhân viên
                    </h2>
                    <div class="small text-muted">
                        Theo dõi chính xác nhân viên nào đã duyệt đặt bàn, xác nhận tiền cọc, hoàn tất đơn và thu tiền.
                    </div>
                </div>
            </div>

            <form action="${pageContext.request.contextPath}/admin/audit" method="get"
                  class="card border-0 shadow-sm mb-4">
                <div class="card-body py-3 row g-2 align-items-end">
                    <div class="col-6 col-md-2">
                        <label class="form-label small fw-semibold mb-1">Từ ngày</label>
                        <input type="date" name="fromDate" class="form-control form-control-sm"
                               value="<c:out value='${fromDate}' />" required>
                    </div>
                    <div class="col-6 col-md-2">
                        <label class="form-label small fw-semibold mb-1">Đến ngày</label>
                        <input type="date" name="toDate" class="form-control form-control-sm"
                               value="<c:out value='${toDate}' />" required>
                    </div>
                    <div class="col-12 col-md-3">
                        <label class="form-label small fw-semibold mb-1">Nhân viên / Quản trị</label>
                        <select name="staffId" class="form-select form-select-sm">
                            <option value="">Tất cả nhân viên</option>
                            <c:forEach var="st" items="${staffSummaries}">
                                <option value="${st.staffId}" ${staffIdFilter == st.staffId ? 'selected' : ''}>
                                    <c:out value="${st.fullName}" /> (@<c:out value="${st.username}" />)
                                </option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="col-6 col-md-2">
                        <label class="form-label small fw-semibold mb-1">Loại đơn</label>
                        <select name="orderType" class="form-select form-select-sm">
                            <option value="">Tất cả loại</option>
                            <option value="DINE_IN" ${orderTypeFilter == 'DINE_IN' ? 'selected' : ''}>Tại bàn</option>
                            <option value="DELIVERY" ${orderTypeFilter == 'DELIVERY' ? 'selected' : ''}>Giao hàng</option>
                            <option value="TAKEAWAY" ${orderTypeFilter == 'TAKEAWAY' ? 'selected' : ''}>Mang về</option>
                        </select>
                    </div>
                    <div class="col-6 col-md-2">
                        <div class="form-check mb-1">
                            <input class="form-check-input" type="checkbox" id="anomaliesOnly" name="anomaliesOnly"
                                   value="1" ${anomaliesOnly ? 'checked' : ''}>
                            <label class="form-check-label small fw-semibold text-danger" for="anomaliesOnly">
                                Chỉ xem bất thường
                            </label>
                        </div>
                    </div>
                    <div class="col-12 col-md-1">
                        <button type="submit" class="btn btn-dark btn-sm w-100">
                            <i class="bi bi-funnel"></i> Lọc
                        </button>
                    </div>
                </div>
            </form>

            <div class="row g-3 mb-4">
                <div class="col-12 col-sm-6 col-xl-3">
                    <div class="card border-0 shadow-sm h-100 border-start border-4 ${anomalyTotal > 0 ? 'border-danger' : 'border-success'}">
                        <div class="card-body">
                            <div class="text-muted small fw-semibold text-uppercase">Giao dịch bất thường</div>
                            <div class="fs-4 fw-bold mt-1 ${anomalyTotal > 0 ? 'text-danger' : 'text-success'}">
                                ${anomalyTotal}
                            </div>
                            <div class="small text-muted mt-1">
                                ${anomalyTotal > 0 ? 'Cần kiểm tra lại nhân viên xác nhận' : 'Không phát hiện sai lệch'}
                            </div>
                        </div>
                    </div>
                </div>
                <div class="col-12 col-sm-6 col-xl-3">
                    <div class="card border-0 shadow-sm h-100 border-start border-4 border-primary">
                        <div class="card-body">
                            <div class="text-muted small fw-semibold text-uppercase">Đơn hàng đang đối soát</div>
                            <div class="fs-4 fw-bold text-primary mt-1">${fn:length(orderAudits)}</div>
                            <div class="small text-muted mt-1">Tại bàn, Giao hàng &amp; Mang về</div>
                        </div>
                    </div>
                </div>
                <div class="col-12 col-sm-6 col-xl-3">
                    <div class="card border-0 shadow-sm h-100 border-start border-4 border-warning">
                        <div class="card-body">
                            <div class="text-muted small fw-semibold text-uppercase">Phiếu đặt bàn đối soát</div>
                            <div class="fs-4 fw-bold text-dark mt-1">${fn:length(reservationAudits)}</div>
                            <div class="small text-muted mt-1">Kèm trạng thái duyệt &amp; cọc 30%</div>
                        </div>
                    </div>
                </div>
                <div class="col-12 col-sm-6 col-xl-3">
                    <div class="card border-0 shadow-sm h-100 border-start border-4 border-success">
                        <div class="card-body">
                            <div class="text-muted small fw-semibold text-uppercase">Tiền đã xác nhận thu</div>
                            <div class="fs-4 fw-bold text-success mt-1">
                                <fmt:formatNumber value="${totalVerifiedMoney}" type="number" groupingUsed="true" />đ
                            </div>
                            <div class="small text-muted mt-1">Tổng giao dịch thanh toán &amp; cọc</div>
                        </div>
                    </div>
                </div>
            </div>

            <div class="card border-0 shadow-sm mb-4">
                <div class="card-header bg-white py-3 d-flex justify-content-between align-items-center">
                    <h5 class="mb-0 fw-bold">
                        <i class="bi bi-people me-2 text-warning"></i>Tổng hợp trách nhiệm theo từng nhân viên
                    </h5>
                    <span class="badge bg-light text-dark border">${fromDate} → ${toDate}</span>
                </div>
                <div class="card-body p-0">
                    <div class="table-responsive">
                        <table class="table table-hover align-middle mb-0 small">
                            <thead class="table-light">
                                <tr>
                                    <th>Nhân viên</th>
                                    <th>Vai trò</th>
                                    <th class="text-center">Đơn xử lý</th>
                                    <th class="text-center">Đơn hoàn tất / Hủy</th>
                                    <th class="text-center">Lượt xác nhận tiền</th>
                                    <th class="text-end">Tổng tiền đã xác nhận</th>
                                    <th class="text-center">Đặt bàn duyệt / Hủy</th>
                                    <th class="text-center">Cảnh báo</th>
                                    <th class="text-end">Truy vết</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="s" items="${staffSummaries}">
                                    <tr class="${s.anomalyCount > 0 ? 'table-danger' : ''}">
                                        <td>
                                            <div class="fw-semibold"><c:out value="${s.fullName}" /></div>
                                            <div class="text-muted">@<c:out value="${s.username}" /></div>
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${s.role == 'ADMIN'}"><span class="badge bg-dark">Quản trị</span></c:when>
                                                <c:otherwise><span class="badge bg-primary">Nhân viên</span></c:otherwise>
                                            </c:choose>
                                            <c:if test="${not s.active}">
                                                <span class="badge bg-secondary ms-1">Đã khóa</span>
                                            </c:if>
                                        </td>
                                        <td class="text-center fw-semibold">${s.ordersHandled}</td>
                                        <td class="text-center">
                                            <span class="text-success fw-semibold">${s.ordersCompleted}</span> /
                                            <span class="text-danger">${s.ordersCancelled}</span>
                                        </td>
                                        <td class="text-center fw-semibold">${s.paymentsVerifiedCount}</td>
                                        <td class="text-end fw-bold text-success">
                                            <fmt:formatNumber value="${s.paymentsVerifiedAmount}" type="number" groupingUsed="true" />đ
                                        </td>
                                        <td class="text-center">
                                            <span class="text-success fw-semibold">${s.reservationsApproved}</span> /
                                            <span class="text-danger">${s.reservationsCancelled}</span>
                                        </td>
                                        <td class="text-center">
                                            <c:choose>
                                                <c:when test="${s.anomalyCount > 0}">
                                                    <span class="badge bg-danger">${s.anomalyCount} bất thường</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="badge bg-success-subtle text-success border border-success-subtle">Bình thường</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="text-end">
                                            <a href="${pageContext.request.contextPath}/admin/audit?fromDate=${fromDate}&toDate=${toDate}&staffId=${s.staffId}"
                                               class="btn btn-outline-dark btn-sm py-0">Xem chi tiết</a>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

            <div class="card border-0 shadow-sm mb-4">
                <div class="card-header bg-white py-3 d-flex justify-content-between align-items-center">
                    <h5 class="mb-0 fw-bold">
                        <i class="bi bi-receipt-cutoff me-2 text-warning"></i>Chi tiết đối soát Đơn hàng
                    </h5>
                    <span class="badge bg-light text-dark border">${fn:length(orderAudits)} đơn</span>
                </div>
                <div class="card-body p-0">
                    <div class="table-responsive">
                        <table class="table table-hover align-middle mb-0 small">
                            <thead class="table-light">
                                <tr>
                                    <th>Mã đơn &amp; Thời gian</th>
                                    <th>Loại / Khách</th>
                                    <th class="text-end">Tổng tiền</th>
                                    <th>Trạng thái đơn</th>
                                    <th>Thanh toán</th>
                                    <th>NV xử lý / Hoàn tất</th>
                                    <th>NV xác nhận thu tiền</th>
                                    <th>Đối soát</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:choose>
                                    <c:when test="${empty orderAudits}">
                                        <tr>
                                            <td colspan="8" class="text-center text-muted py-4">Không có đơn hàng nào khớp bộ lọc.</td>
                                        </tr>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach var="o" items="${orderAudits}">
                                            <tr class="${o.anomaly ? 'table-danger' : ''}">
                                                <td>
                                                    <a href="${pageContext.request.contextPath}/invoice?orderId=${o.orderId}"
                                                       target="_blank" class="fw-bold text-decoration-none">
                                                        <c:out value="${o.orderCode}" />
                                                    </a>
                                                    <div class="text-muted">
                                                        Tạo: <fmt:formatDate value="${o.createdAt}" pattern="dd/MM HH:mm" />
                                                        <c:if test="${not empty o.completedAt}">
                                                            <br>Xong: <fmt:formatDate value="${o.completedAt}" pattern="dd/MM HH:mm" />
                                                        </c:if>
                                                    </div>
                                                </td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${o.orderType == 'DINE_IN'}">
                                                            <span class="badge bg-dark">Tại bàn <c:out value="${o.tableCode}" /></span>
                                                        </c:when>
                                                        <c:when test="${o.orderType == 'DELIVERY'}">
                                                            <span class="badge bg-primary">Giao hàng</span>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <span class="badge bg-success">Mang về</span>
                                                        </c:otherwise>
                                                    </c:choose>
                                                    <div class="mt-1"><c:out value="${o.customerInfo}" /></div>
                                                </td>
                                                <td class="text-end fw-bold text-danger">
                                                    <fmt:formatNumber value="${o.totalAmount}" type="number" groupingUsed="true" />đ
                                                </td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${o.status == 'OPEN'}"><span class="badge bg-info text-dark">Đang phục vụ</span></c:when>
                                                        <c:when test="${o.status == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ xác nhận</span></c:when>
                                                        <c:when test="${o.status == 'CONFIRMED'}"><span class="badge bg-primary">Đã xác nhận</span></c:when>
                                                        <c:when test="${o.status == 'PREPARING'}"><span class="badge bg-info text-dark">Đang chế biến</span></c:when>
                                                        <c:when test="${o.status == 'READY'}"><span class="badge bg-success">Sẵn sàng lấy</span></c:when>
                                                        <c:when test="${o.status == 'DELIVERING'}"><span class="badge bg-primary">Đang giao</span></c:when>
                                                        <c:when test="${o.status == 'COMPLETED'}"><span class="badge bg-success">Hoàn thành</span></c:when>
                                                        <c:when test="${o.status == 'CANCELLED'}"><span class="badge bg-secondary">Đã hủy</span></c:when>
                                                        <c:otherwise><span class="badge bg-dark"><c:out value="${o.status}" /></span></c:otherwise>
                                                    </c:choose>
                                                </td>
                                                <td>
                                                    <div>
                                                        <c:choose>
                                                            <c:when test="${o.paymentStatus == 'PAID'}"><span class="badge bg-success">Đã thanh toán</span></c:when>
                                                            <c:when test="${o.paymentStatus == 'PARTIAL'}"><span class="badge bg-info text-dark">Đã đặt cọc</span></c:when>
                                                            <c:otherwise><span class="badge bg-warning text-dark">Chưa thanh toán</span></c:otherwise>
                                                        </c:choose>
                                                    </div>
                                                    <c:if test="${not empty o.paymentMethod}">
                                                        <div class="text-muted mt-1">
                                                            <c:choose>
                                                                <c:when test="${o.paymentMethod == 'BANK_TRANSFER'}">Chuyển khoản QR</c:when>
                                                                <c:when test="${o.paymentMethod == 'COD'}">COD</c:when>
                                                                <c:otherwise>Tiền mặt</c:otherwise>
                                                            </c:choose>
                                                            <c:if test="${not empty o.transferReference}">
                                                                (<code><c:out value="${o.transferReference}" /></code>)
                                                            </c:if>
                                                        </div>
                                                    </c:if>
                                                </td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${not empty o.staffName}">
                                                            <div class="fw-semibold"><c:out value="${o.staffName}" /></div>
                                                            <div class="text-muted">@<c:out value="${o.staffUsername}" /></div>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <span class="text-muted">Chưa phân công</span>
                                                        </c:otherwise>
                                                    </c:choose>
                                                </td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${not empty o.verifierName}">
                                                            <div class="fw-semibold text-success"><c:out value="${o.verifierName}" /></div>
                                                            <div class="text-muted">
                                                                @<c:out value="${o.verifierUsername}" />
                                                                <c:if test="${not empty o.verifiedAt}">
                                                                    • <fmt:formatDate value="${o.verifiedAt}" pattern="dd/MM HH:mm" />
                                                                </c:if>
                                                            </div>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <span class="text-muted">Chưa xác nhận</span>
                                                        </c:otherwise>
                                                    </c:choose>
                                                </td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${o.anomaly}">
                                                            <span class="badge bg-danger"><i class="bi bi-exclamation-triangle-fill me-1"></i>Bất thường</span>
                                                            <div class="text-danger fw-semibold mt-1"><c:out value="${o.anomalyReason}" /></div>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <span class="badge bg-success-subtle text-success border border-success-subtle">Hợp lệ</span>
                                                        </c:otherwise>
                                                    </c:choose>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

            <div class="card border-0 shadow-sm">
                <div class="card-header bg-white py-3 d-flex justify-content-between align-items-center">
                    <h5 class="mb-0 fw-bold">
                        <i class="bi bi-calendar-check me-2 text-warning"></i>Chi tiết đối soát Đặt bàn &amp; Tiền cọc
                    </h5>
                    <span class="badge bg-light text-dark border">${fn:length(reservationAudits)} phiếu</span>
                </div>
                <div class="card-body p-0">
                    <div class="table-responsive">
                        <table class="table table-hover align-middle mb-0 small">
                            <thead class="table-light">
                                <tr>
                                    <th>Mã đặt bàn</th>
                                    <th>Lịch hẹn &amp; Bàn</th>
                                    <th>Khách hàng</th>
                                    <th>Tiền cọc</th>
                                    <th>Trạng thái</th>
                                    <th>NV duyệt / Xử lý</th>
                                    <th>NV xác nhận cọc</th>
                                    <th>Đối soát</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:choose>
                                    <c:when test="${empty reservationAudits}">
                                        <tr>
                                            <td colspan="8" class="text-center text-muted py-4">Không có phiếu đặt bàn nào khớp bộ lọc.</td>
                                        </tr>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach var="r" items="${reservationAudits}">
                                            <tr class="${r.anomaly ? 'table-danger' : ''}">
                                                <td>
                                                    <div class="fw-bold text-primary"><c:out value="${r.reservationCode}" /></div>
                                                    <div class="text-muted">Đặt: <fmt:formatDate value="${r.createdAt}" pattern="dd/MM HH:mm" /></div>
                                                </td>
                                                <td>
                                                    <div>
                                                        <strong><fmt:formatDate value="${r.reservationDate}" pattern="dd/MM/yyyy" /></strong>
                                                        lúc <strong><fmt:formatDate value="${r.reservationTime}" pattern="HH:mm" /></strong>
                                                    </div>
                                                    <c:if test="${not empty r.tableCode}">
                                                        <span class="badge bg-dark">Bàn <c:out value="${r.tableCode}" /></span>
                                                    </c:if>
                                                </td>
                                                <td>
                                                    <div class="fw-semibold"><c:out value="${r.customerName}" /></div>
                                                    <div class="text-muted"><c:out value="${r.customerPhone}" /></div>
                                                </td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${r.hasPreorder}">
                                                            <div class="fw-bold text-danger">
                                                                <fmt:formatNumber value="${r.depositRequired}" type="number" groupingUsed="true" />đ
                                                            </div>
                                                            <c:choose>
                                                                <c:when test="${r.depositStatus == 'PAID'}"><span class="badge bg-success">Đã nhận cọc</span></c:when>
                                                                <c:when test="${r.depositStatus == 'UNPAID'}"><span class="badge bg-danger">Chưa nhận cọc</span></c:when>
                                                                <c:when test="${r.depositStatus == 'REFUNDED'}"><span class="badge bg-secondary">Đã hoàn cọc</span></c:when>
                                                                <c:otherwise><span class="badge bg-dark">Mất cọc</span></c:otherwise>
                                                            </c:choose>
                                                            <c:if test="${not empty r.transferReference}">
                                                                <div class="text-muted">CK: <code><c:out value="${r.transferReference}" /></code></div>
                                                            </c:if>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <span class="text-muted">Không cần cọc</span>
                                                        </c:otherwise>
                                                    </c:choose>
                                                </td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${r.status == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ duyệt</span></c:when>
                                                        <c:when test="${r.status == 'CONFIRMED'}"><span class="badge bg-success">Đã duyệt</span></c:when>
                                                        <c:when test="${r.status == 'CHECKED_IN'}"><span class="badge bg-info text-dark">Đã nhận bàn</span></c:when>
                                                        <c:when test="${r.status == 'COMPLETED'}"><span class="badge bg-primary">Hoàn tất</span></c:when>
                                                        <c:when test="${r.status == 'CANCELLED'}"><span class="badge bg-secondary">Đã hủy</span></c:when>
                                                        <c:when test="${r.status == 'NO_SHOW'}"><span class="badge bg-dark">Không đến</span></c:when>
                                                        <c:otherwise><span class="badge bg-secondary"><c:out value="${r.status}" /></span></c:otherwise>
                                                    </c:choose>
                                                </td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${not empty r.handlerName}">
                                                            <div class="fw-semibold"><c:out value="${r.handlerName}" /></div>
                                                            <div class="text-muted">@<c:out value="${r.handlerUsername}" /></div>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <span class="text-muted">Chưa xử lý</span>
                                                        </c:otherwise>
                                                    </c:choose>
                                                </td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${not empty r.depositVerifierName}">
                                                            <div class="fw-semibold text-success"><c:out value="${r.depositVerifierName}" /></div>
                                                            <div class="text-muted">
                                                                @<c:out value="${r.depositVerifierUsername}" />
                                                                <c:if test="${not empty r.depositVerifiedAt}">
                                                                    • <fmt:formatDate value="${r.depositVerifiedAt}" pattern="dd/MM HH:mm" />
                                                                </c:if>
                                                            </div>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <span class="text-muted">—</span>
                                                        </c:otherwise>
                                                    </c:choose>
                                                </td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${r.anomaly}">
                                                            <span class="badge bg-danger"><i class="bi bi-exclamation-triangle-fill me-1"></i>Bất thường</span>
                                                            <div class="text-danger fw-semibold mt-1"><c:out value="${r.anomalyReason}" /></div>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <span class="badge bg-success-subtle text-success border border-success-subtle">Hợp lệ</span>
                                                        </c:otherwise>
                                                    </c:choose>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

        </div>
    </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
