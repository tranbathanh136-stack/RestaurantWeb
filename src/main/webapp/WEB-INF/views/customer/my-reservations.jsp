<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<c:set var="qrRaw" value="${depositSettings['bank_qr_image']}" />
<c:set var="qrPath" value="${not empty qrRaw ? qrRaw : '/assets/images/default-qr.svg'}" />

<main class="container my-4">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
        <div>
            <h1 class="h3 fw-bold mb-1">
                <i class="bi bi-calendar-check text-warning me-2"></i>Lịch đặt bàn của tôi
            </h1>
            <p class="text-muted small mb-0">Theo dõi trạng thái duyệt bàn, chuyển khoản cọc pre-order và quản lý đặt bàn.</p>
        </div>
        <a href="${pageContext.request.contextPath}/reservation/create" class="btn btn-warning fw-semibold btn-sm">
            <i class="bi bi-plus-lg me-1"></i>Đặt bàn mới
        </a>
    </div>

    <div class="d-flex flex-wrap gap-2 mb-4">
        <a href="${pageContext.request.contextPath}/reservation/list"
           class="btn btn-sm <c:choose><c:when test='${empty selectedStatus}'>btn-dark</c:when><c:otherwise>btn-outline-dark</c:otherwise></c:choose>">
            Tất cả
        </a>
        <a href="${pageContext.request.contextPath}/reservation/list?status=PENDING"
           class="btn btn-sm <c:choose><c:when test='${selectedStatus == "PENDING"}'>btn-warning text-dark fw-semibold</c:when><c:otherwise>btn-outline-secondary</c:otherwise></c:choose>">
            Chờ duyệt
        </a>
        <a href="${pageContext.request.contextPath}/reservation/list?status=CONFIRMED"
           class="btn btn-sm <c:choose><c:when test='${selectedStatus == "CONFIRMED"}'>btn-primary</c:when><c:otherwise>btn-outline-secondary</c:otherwise></c:choose>">
            Đã xác nhận
        </a>
        <a href="${pageContext.request.contextPath}/reservation/list?status=CHECKED_IN"
           class="btn btn-sm <c:choose><c:when test='${selectedStatus == "CHECKED_IN"}'>btn-info text-dark</c:when><c:otherwise>btn-outline-secondary</c:otherwise></c:choose>">
            Đang phục vụ
        </a>
        <a href="${pageContext.request.contextPath}/reservation/list?status=COMPLETED"
           class="btn btn-sm <c:choose><c:when test='${selectedStatus == "COMPLETED"}'>btn-success</c:when><c:otherwise>btn-outline-secondary</c:otherwise></c:choose>">
            Hoàn tất
        </a>
        <a href="${pageContext.request.contextPath}/reservation/list?status=CANCELLED"
           class="btn btn-sm <c:choose><c:when test='${selectedStatus == "CANCELLED"}'>btn-secondary</c:when><c:otherwise>btn-outline-secondary</c:otherwise></c:choose>">
            Đã hủy
        </a>
    </div>

    <c:choose>
        <c:when test="${empty reservations}">
            <div class="card border-0 shadow-sm text-center py-5">
                <div class="card-body">
                    <i class="bi bi-calendar-x fs-1 text-muted d-block mb-3"></i>
                    <h2 class="h5 fw-bold">Chưa có phiếu đặt bàn nào</h2>
                    <p class="text-muted small mb-3">Bạn có thể đặt bàn trước và chọn sẵn món ăn để nhà hàng phục vụ nhanh hơn.</p>
                    <a href="${pageContext.request.contextPath}/reservation/create" class="btn btn-warning fw-semibold">
                        Đặt bàn ngay
                    </a>
                </div>
            </div>
        </c:when>
        <c:otherwise>
            <div class="d-grid gap-4">
                <c:forEach var="r" items="${reservations}">
                    <c:set var="items" value="${itemsMap[r.id]}" />
                    <c:set var="latestPay" value="${latestPaymentMap[r.id]}" />
                    <c:set var="endTimeStr" value="${endTimeMap[r.id]}" />
                    <div class="card shadow-sm <c:choose><c:when test='${r.id == highlightId}'>border-warning border-2</c:when><c:otherwise>border-0</c:otherwise></c:choose>">
                        <div class="card-header bg-white py-3 d-flex flex-wrap justify-content-between align-items-center gap-2">
                            <div class="d-flex flex-wrap align-items-center gap-2">
                                <span class="fw-bold fs-6"><c:out value="${r.reservationCode}" /></span>
                                <c:choose>
                                    <c:when test="${r.status == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ duyệt</span></c:when>
                                    <c:when test="${r.status == 'CONFIRMED'}"><span class="badge bg-primary">Đã duyệt &amp; Gán bàn</span></c:when>
                                    <c:when test="${r.status == 'CHECKED_IN'}"><span class="badge bg-info text-dark">Đã nhận bàn</span></c:when>
                                    <c:when test="${r.status == 'COMPLETED'}"><span class="badge bg-success">Hoàn tất</span></c:when>
                                    <c:when test="${r.status == 'CANCELLED'}"><span class="badge bg-secondary">Đã hủy</span></c:when>
                                    <c:when test="${r.status == 'NO_SHOW'}"><span class="badge bg-dark">Khách không đến</span></c:when>
                                </c:choose>
                                <c:if test="${r.hasPreorder}">
                                    <c:choose>
                                        <c:when test="${r.depositStatus == 'PAID'}"><span class="badge bg-success-subtle text-success border border-success-subtle">Đã nhận cọc</span></c:when>
                                        <c:when test="${r.depositStatus == 'UNPAID'}"><span class="badge bg-danger-subtle text-danger border border-danger-subtle">Chưa xác nhận cọc</span></c:when>
                                        <c:when test="${r.depositStatus == 'REFUNDED'}"><span class="badge bg-secondary-subtle text-secondary">Đã hoàn cọc</span></c:when>
                                        <c:when test="${r.depositStatus == 'FORFEITED'}"><span class="badge bg-dark">Mất cọc</span></c:when>
                                    </c:choose>
                                </c:if>
                            </div>

                            <c:if test="${r.status == 'PENDING'}">
                                <form method="post" action="${pageContext.request.contextPath}/reservation/cancel"
                                      onsubmit="return confirm('Bạn chắc chắn muốn hủy phiếu đặt bàn này?');">
                                    <input type="hidden" name="reservationId" value="${r.id}">
                                    <button type="submit" class="btn btn-outline-danger btn-sm">
                                        <i class="bi bi-x-circle me-1"></i>Hủy đặt bàn
                                    </button>
                                </form>
                            </c:if>
                        </div>

                        <div class="card-body">
                            <div class="row g-3 mb-3 small">
                                <div class="col-sm-6 col-md-3">
                                    <div class="text-muted">Khung giờ hẹn đến</div>
                                    <div class="fw-semibold">
                                        <fmt:formatDate value="${r.reservationDate}" pattern="dd/MM/yyyy" />
                                        | <fmt:formatDate value="${r.reservationTime}" pattern="HH:mm" /><c:if test="${not empty endTimeStr}">–<c:out value="${endTimeStr}" /></c:if>
                                    </div>
                                    <div class="text-muted" style="font-size:0.78rem;">
                                        Đặt lúc: <fmt:formatDate value="${r.createdAt}" pattern="dd/MM/yyyy HH:mm" />
                                    </div>
                                </div>
                                <div class="col-sm-6 col-md-3">
                                    <div class="text-muted">Số khách &amp; Khu vực</div>
                                    <div class="fw-semibold">
                                        ${r.guestCount} khách —
                                        <c:out value="${not empty r.areaPreference ? r.areaPreference : 'Bất kỳ'}" />
                                    </div>
                                    <c:if test="${not empty r.updatedAt}">
                                        <div class="text-muted" style="font-size:0.78rem;">
                                            Cập nhật: <fmt:formatDate value="${r.updatedAt}" pattern="dd/MM/yyyy HH:mm" />
                                        </div>
                                    </c:if>
                                </div>
                                <div class="col-sm-6 col-md-3">
                                    <div class="text-muted">Bàn được gán</div>
                                    <div class="fw-semibold">
                                        <c:choose>
                                            <c:when test="${not empty r.tableCode}">
                                                <span class="badge bg-dark"><c:out value="${r.tableCode}" /></span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="text-muted">Chờ nhân viên xếp bàn</span>
                                            </c:otherwise>
                                        </c:choose>
                                    </div>
                                </div>
                                <div class="col-sm-6 col-md-3">
                                    <div class="text-muted">Người nhận bàn</div>
                                    <div class="fw-semibold">
                                        <c:out value="${r.customerName}" /> (<c:out value="${r.customerPhone}" />)
                                    </div>
                                </div>
                                <c:if test="${not empty r.note}">
                                    <div class="col-12">
                                        <div class="alert alert-light border py-2 px-3 mb-0" style="white-space: pre-line;">
                                            <strong><i class="bi bi-chat-left-text me-1 text-primary"></i>Ghi chú &amp; Phản hồi từ nhà hàng:</strong><br>
                                            <c:out value="${r.note}" />
                                        </div>
                                    </div>
                                </c:if>
                            </div>

                            <c:if test="${r.hasPreorder}">
                                <div class="border-top pt-3 mt-2">
                                    <div class="row g-4">
                                        <div class="col-lg-7">
                                            <h3 class="h6 fw-bold mb-2">Món đã đặt trước</h3>
                                            <div class="table-responsive">
                                                <table class="table table-sm table-bordered align-middle mb-2 small">
                                                    <thead class="table-light">
                                                        <tr>
                                                            <th>Món ăn</th>
                                                            <th class="text-center">SL</th>
                                                            <th class="text-end">Đơn giá</th>
                                                            <th class="text-end">Thành tiền</th>
                                                        </tr>
                                                    </thead>
                                                    <tbody>
                                                        <c:forEach var="it" items="${items}">
                                                            <tr>
                                                                <td>
                                                                    <div class="fw-semibold"><c:out value="${it.itemName}" /></div>
                                                                    <c:if test="${not empty it.itemNote}">
                                                                        <div class="text-muted fst-italic">Ghi chú: <c:out value="${it.itemNote}" /></div>
                                                                    </c:if>
                                                                </td>
                                                                <td class="text-center">${it.quantity}</td>
                                                                <td class="text-end"><fmt:formatNumber value="${it.unitPrice}" type="number" groupingUsed="true" />đ</td>
                                                                <td class="text-end fw-semibold"><fmt:formatNumber value="${it.lineTotal}" type="number" groupingUsed="true" />đ</td>
                                                            </tr>
                                                        </c:forEach>
                                                    </tbody>
                                                </table>
                                            </div>
                                            <div class="d-flex flex-wrap justify-content-between small bg-light p-2 rounded">
                                                <span>Tổng tiền món đặt trước: <strong><fmt:formatNumber value="${r.preorderSubtotal}" type="number" groupingUsed="true" />đ</strong></span>
                                                <span>Cọc yêu cầu (${depositRate}%): <strong class="text-danger"><fmt:formatNumber value="${r.depositRequired}" type="number" groupingUsed="true" />đ</strong></span>
                                                <span>Đã xác nhận: <strong class="text-success"><fmt:formatNumber value="${r.depositPaid}" type="number" groupingUsed="true" />đ</strong></span>
                                            </div>
                                        </div>

                                        <c:if test="${r.depositRequired > 0}">
                                            <div class="col-lg-5">
                                                <div class="card bg-light border h-100">
                                                    <div class="card-body small">
                                                        <h4 class="h6 fw-bold mb-2">
                                                            <i class="bi bi-qr-code-scan text-warning me-1"></i>Thông tin chuyển khoản cọc
                                                        </h4>
                                                        <div class="d-flex gap-3 align-items-center mb-2">
                                                            <img src="${pageContext.request.contextPath}${qrPath}"
                                                                 alt="QR Chuyển khoản"
                                                                 class="rounded border bg-white p-1"
                                                                 style="width:92px;height:92px;object-fit:contain;"
                                                                 onerror="this.src='${pageContext.request.contextPath}/assets/images/default-qr.svg'">
                                                            <div>
                                                                <div><strong>Ngân hàng:</strong> <c:out value="${depositSettings['bank_name']}" /></div>
                                                                <div><strong>STK:</strong> <code><c:out value="${depositSettings['bank_account_no']}" /></code></div>
                                                                <div><strong>Chủ TK:</strong> <c:out value="${depositSettings['bank_account_name']}" /></div>
                                                                <div><strong>Số tiền:</strong> <span class="text-danger fw-bold"><fmt:formatNumber value="${r.depositRequired}" type="number" groupingUsed="true" />đ</span></div>
                                                                <div><strong>Nội dung CK:</strong> <code><c:out value="${r.reservationCode}" /></code></div>
                                                            </div>
                                                        </div>

                                                        <c:if test="${not empty latestPay}">
                                                            <div class="alert alert-light border py-2 mb-2">
                                                                <div><strong>Giao dịch gần nhất:</strong> <code><c:out value="${latestPay.transferReference}" /></code></div>
                                                                <div>
                                                                    Trạng thái đối soát:
                                                                    <c:choose>
                                                                        <c:when test="${latestPay.status == 'VERIFIED'}"><span class="badge bg-success">Đã xác nhận</span></c:when>
                                                                        <c:when test="${latestPay.status == 'REJECTED'}"><span class="badge bg-danger">Từ chối</span></c:when>
                                                                        <c:otherwise><span class="badge bg-warning text-dark">Chờ nhân viên kiểm tra</span></c:otherwise>
                                                                    </c:choose>
                                                                </div>
                                                            </div>
                                                        </c:if>

                                                        <c:if test="${r.status == 'PENDING' and r.depositStatus == 'UNPAID'}">
                                                            <form method="post" action="${pageContext.request.contextPath}/reservation/deposit" class="mt-2">
                                                                <input type="hidden" name="reservationId" value="${r.id}">
                                                                <label class="form-label fw-semibold mb-1">Nhập mã giao dịch đã chuyển khoản</label>
                                                                <div class="input-group input-group-sm">
                                                                    <input type="text" class="form-control" name="transferReference"
                                                                           maxlength="100" placeholder="VD: FT261202..." required>
                                                                    <button type="submit" class="btn btn-warning fw-semibold">
                                                                        Tôi đã chuyển khoản
                                                                    </button>
                                                                </div>
                                                            </form>
                                                        </c:if>
                                                    </div>
                                                </div>
                                            </div>
                                        </c:if>
                                    </div>
                                </div>
                            </c:if>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
