<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Quản lý Đặt bàn trước - Nhân viên" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container my-4">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <h2 class="h4 fw-bold mb-0"><i class="bi bi-calendar-check me-2 text-warning"></i>Duyệt Đặt bàn & Nhận bàn</h2>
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
                    <option value="PENDING" ${statusFilter == 'PENDING' ? 'selected' : ''}>Chờ duyệt</option>
                    <option value="CONFIRMED" ${statusFilter == 'CONFIRMED' ? 'selected' : ''}>Đã duyệt & Gán bàn</option>
                    <option value="CHECKED_IN" ${statusFilter == 'CHECKED_IN' ? 'selected' : ''}>Đã nhận bàn</option>
                    <option value="COMPLETED" ${statusFilter == 'COMPLETED' ? 'selected' : ''}>Hoàn tất</option>
                    <option value="CANCELLED" ${statusFilter == 'CANCELLED' ? 'selected' : ''}>Đã hủy</option>
                    <option value="NO_SHOW" ${statusFilter == 'NO_SHOW' ? 'selected' : ''}>Khách không đến</option>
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
                    <c:set var="endTimeStr" value="${endTimeMap[r.id]}" />
                    <div class="col-12">
                        <div class="card shadow-sm border-0">
                            <div class="card-header bg-white d-flex flex-wrap justify-content-between align-items-center gap-2">
                                <div>
                                    <strong class="text-primary"><c:out value="${r.reservationCode}" /></strong>
                                    — Hẹn đến: <strong><fmt:formatDate value="${r.reservationDate}" pattern="dd/MM/yyyy" /></strong>
                                    từ <strong><fmt:formatDate value="${r.reservationTime}" pattern="HH:mm" /></strong>
                                    <c:if test="${not empty endTimeStr}">– <strong><c:out value="${endTimeStr}" /></strong></c:if>
                                    (<c:out value="${r.durationMinutes}" /> phút • <c:out value="${r.guestCount}" /> khách)
                                    <div class="small text-muted">
                                        <i class="bi bi-clock me-1"></i>Đặt lúc: <fmt:formatDate value="${r.createdAt}" pattern="dd/MM/yyyy HH:mm" />
                                        <c:if test="${not empty r.updatedAt}">
                                            | Cập nhật: <fmt:formatDate value="${r.updatedAt}" pattern="dd/MM/yyyy HH:mm" />
                                        </c:if>
                                        <c:if test="${not empty r.handlerName}">
                                            | <span class="text-dark fw-semibold"><i class="bi bi-person-check me-1 text-success"></i>NV xử lý: <c:out value="${r.handlerName}" /> (@<c:out value="${r.handlerUsername}" />)</span>
                                        </c:if>
                                    </div>
                                </div>
                                <div class="d-flex gap-2 align-items-center">
                                    <c:if test="${not empty r.tableCode}">
                                        <span class="badge bg-dark">Bàn: <c:out value="${r.tableCode}" /></span>
                                    </c:if>
                                    <c:choose>
                                        <c:when test="${r.status == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ duyệt</span></c:when>
                                        <c:when test="${r.status == 'CONFIRMED'}"><span class="badge bg-success">Đã duyệt & Gán bàn</span></c:when>
                                        <c:when test="${r.status == 'CHECKED_IN'}"><span class="badge bg-info text-dark">Đã nhận bàn</span></c:when>
                                        <c:when test="${r.status == 'COMPLETED'}"><span class="badge bg-primary">Hoàn tất</span></c:when>
                                        <c:when test="${r.status == 'CANCELLED'}"><span class="badge bg-secondary">Đã hủy</span></c:when>
                                        <c:when test="${r.status == 'NO_SHOW'}"><span class="badge bg-dark">Khách không đến</span></c:when>
                                        <c:otherwise><span class="badge bg-secondary"><c:out value="${r.status}" /></span></c:otherwise>
                                    </c:choose>
                                </div>
                            </div>
                            <div class="card-body">
                                <div class="row g-3 small">
                                    <div class="col-md-5">
                                        <div><strong>Khách hàng:</strong> <c:out value="${r.customerName}" /> — <c:out value="${r.customerPhone}" /></div>
                                        <div><strong>Khu vực mong muốn:</strong> <c:out value="${not empty r.areaPreference ? r.areaPreference : 'Bất kỳ'}" /></div>
                                        <c:if test="${not empty r.note}">
                                            <div class="mt-1 p-2 bg-light rounded border" style="white-space: pre-line;"><strong>Ghi chú & Phản hồi:</strong><br><c:out value="${r.note}" /></div>
                                        </c:if>
                                    </div>
                                    <div class="col-md-4">
                                        <c:choose>
                                            <c:when test="${r.hasPreorder}">
                                                <div><strong>Đặt món trước:</strong> <fmt:formatNumber value="${r.preorderSubtotal}" type="number" />đ</div>
                                                <div>
                                                    <strong>Tiền cọc (30%):</strong>
                                                    <span class="text-danger fw-bold"><fmt:formatNumber value="${r.depositRequired}" type="number" />đ</span>
                                                    <c:choose>
                                                        <c:when test="${r.depositStatus == 'PAID'}"><span class="badge bg-success ms-1">Đã nhận cọc</span></c:when>
                                                        <c:when test="${r.depositStatus == 'UNPAID'}"><span class="badge bg-danger ms-1">Chưa thanh toán cọc</span></c:when>
                                                        <c:when test="${r.depositStatus == 'REFUNDED'}"><span class="badge bg-secondary ms-1">Đã hoàn cọc</span></c:when>
                                                        <c:when test="${r.depositStatus == 'FORFEITED'}"><span class="badge bg-dark ms-1">Mất cọc</span></c:when>
                                                        <c:otherwise><span class="badge bg-light text-dark border ms-1">Không cần cọc</span></c:otherwise>
                                                    </c:choose>
                                                </div>
                                                <c:forEach var="p" items="${rPayments}">
                                                    <c:if test="${not empty p.transferReference}">
                                                        <div class="text-primary mt-1">
                                                            Mã CK khách gửi: <strong><c:out value="${p.transferReference}" /></strong>
                                                            <c:choose>
                                                                <c:when test="${p.status == 'VERIFIED'}"><span class="badge bg-success ms-1">Đã xác nhận</span></c:when>
                                                                <c:when test="${p.status == 'REJECTED'}"><span class="badge bg-danger ms-1">Từ chối</span></c:when>
                                                                <c:otherwise><span class="badge bg-warning text-dark ms-1">Chờ đối soát</span></c:otherwise>
                                                            </c:choose>
                                                        </div>
                                                    </c:if>
                                                    <c:if test="${p.status == 'VERIFIED' and not empty p.verifierName}">
                                                        <div class="text-success small mt-1">
                                                            <i class="bi bi-shield-check me-1"></i>Xác nhận cọc bởi:
                                                            <strong><c:out value="${p.verifierName}" /></strong> (@<c:out value="${p.verifierUsername}" />)
                                                            <c:if test="${not empty p.verifiedAt}">
                                                                lúc <fmt:formatDate value="${p.verifiedAt}" pattern="dd/MM/yyyy HH:mm" />
                                                            </c:if>
                                                        </div>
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
                                            <form action="${pageContext.request.contextPath}/staff/reservations" method="post" class="mb-2"
                                                  data-staff-name="<c:out value='${sessionScope.currentUser.fullName}' />"
                                                  onsubmit="return confirm('Xác nhận bạn (' + this.dataset.staffName + ') đã kiểm tra tiền cọc về tài khoản nhà hàng và chịu trách nhiệm đối soát?');">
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
                                                <div class="input-group input-group-sm mb-1">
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
                                                <input type="text" name="staffResponse" class="form-control form-control-sm"
                                                       maxlength="255" placeholder="Lời nhắn phản hồi khách (tùy chọn)...">
                                                <c:if test="${empty availTables}">
                                                    <div class="text-danger small mt-1">Hết bàn trống đủ chỗ trong khung giờ <c:out value="${r.durationMinutes}" /> phút!</div>
                                                </c:if>
                                            </form>
                                        </c:if>

                                        <c:if test="${r.status == 'CONFIRMED'}">
                                            <form action="${pageContext.request.contextPath}/staff/reservations/checkin" method="post" class="mb-2">
                                                <input type="hidden" name="action" value="checkin">
                                                <input type="hidden" name="reservationId" value="${r.id}">
                                                <button type="submit" class="btn btn-sm btn-success w-100 fw-bold">
                                                    <i class="bi bi-box-arrow-in-right me-1"></i>Nhận bàn & Mở POS
                                                </button>
                                            </form>
                                            <form action="${pageContext.request.contextPath}/staff/reservations" method="post" class="d-inline"
                                                  onsubmit="return confirm('Xác nhận đánh dấu khách không đến?');">
                                                <input type="hidden" name="action" value="no-show">
                                                <input type="hidden" name="reservationId" value="${r.id}">
                                                <button type="submit" class="btn btn-sm btn-outline-secondary">Khách không đến</button>
                                            </form>
                                        </c:if>

                                        <c:if test="${r.status == 'PENDING' or r.status == 'CONFIRMED'}">
                                            <form action="${pageContext.request.contextPath}/staff/reservations" method="post" class="d-inline"
                                                  onsubmit="const reason = prompt('Nhập lý do hủy / phản hồi gửi khách (có thể để trống):', ''); if (reason === null) return false; this.querySelector('input[name=staffResponse]').value = reason; return true;">
                                                <input type="hidden" name="action" value="cancel">
                                                <input type="hidden" name="reservationId" value="${r.id}">
                                                <input type="hidden" name="staffResponse" value="">
                                                <button type="submit" class="btn btn-sm btn-outline-danger">Hủy phiếu</button>
                                            </form>
                                        </c:if>

                                        <c:if test="${r.status != 'COMPLETED'}">
                                            <form action="${pageContext.request.contextPath}/staff/reservations" method="post" class="mt-2">
                                                <input type="hidden" name="action" value="reply">
                                                <input type="hidden" name="reservationId" value="${r.id}">
                                                <div class="input-group input-group-sm">
                                                    <input type="text" name="staffResponse" class="form-control" maxlength="255"
                                                           placeholder="Gửi phản hồi cho khách..." required>
                                                    <button type="submit" class="btn btn-outline-primary" title="Gửi phản hồi">
                                                        <i class="bi bi-send"></i>
                                                    </button>
                                                </div>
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
