<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Quản lý Đơn Giao hàng & Mang về - Nhân viên" scope="request" />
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
                    <option value="">Tất cả loại đơn</option>
                    <option value="DELIVERY" ${orderTypeFilter == 'DELIVERY' ? 'selected' : ''}>Giao hàng</option>
                    <option value="TAKEAWAY" ${orderTypeFilter == 'TAKEAWAY' ? 'selected' : ''}>Mang về</option>
                </select>
            </div>
            <div class="col-md-3">
                <select name="status" class="form-select form-select-sm">
                    <option value="">Tất cả trạng thái</option>
                    <option value="PENDING" ${statusFilter == 'PENDING' ? 'selected' : ''}>Chờ xác nhận</option>
                    <option value="CONFIRMED" ${statusFilter == 'CONFIRMED' ? 'selected' : ''}>Đã xác nhận</option>
                    <option value="PREPARING" ${statusFilter == 'PREPARING' ? 'selected' : ''}>Đang chế biến</option>
                    <option value="READY" ${statusFilter == 'READY' ? 'selected' : ''}>Sẵn sàng lấy món</option>
                    <option value="DELIVERING" ${statusFilter == 'DELIVERING' ? 'selected' : ''}>Đang giao hàng</option>
                    <option value="COMPLETED" ${statusFilter == 'COMPLETED' ? 'selected' : ''}>Hoàn thành</option>
                    <option value="CANCELLED" ${statusFilter == 'CANCELLED' ? 'selected' : ''}>Đã hủy</option>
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
            <div class="alert alert-light border text-center py-4 text-muted">Không có đơn hàng trực tuyến nào.</div>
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
                                        ${o.orderType == 'DELIVERY' ? 'Giao hàng' : 'Mang về'}
                                    </span>
                                    <div class="small text-muted">
                                        <i class="bi bi-clock me-1"></i>Gọi món lúc: <fmt:formatDate value="${o.createdAt}" pattern="dd/MM/yyyy HH:mm" />
                                        <c:if test="${not empty o.updatedAt}">
                                            | Cập nhật: <fmt:formatDate value="${o.updatedAt}" pattern="dd/MM/yyyy HH:mm" />
                                        </c:if>
                                        <c:if test="${not empty o.completedAt}">
                                            | Hoàn tất: <fmt:formatDate value="${o.completedAt}" pattern="dd/MM/yyyy HH:mm" />
                                        </c:if>
                                        <c:if test="${not empty o.staffName}">
                                            | <span class="text-dark fw-semibold"><i class="bi bi-person-check me-1 text-success"></i>NV xử lý: <c:out value="${o.staffName}" /> (@<c:out value="${o.staffUsername}" />)</span>
                                        </c:if>
                                    </div>
                                </div>
                                <div class="d-flex gap-2 align-items-center">
                                    <c:choose>
                                        <c:when test="${o.status == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ xác nhận</span></c:when>
                                        <c:when test="${o.status == 'CONFIRMED'}"><span class="badge bg-primary">Đã xác nhận</span></c:when>
                                        <c:when test="${o.status == 'PREPARING'}"><span class="badge bg-info text-dark">Đang chế biến</span></c:when>
                                        <c:when test="${o.status == 'READY'}"><span class="badge bg-success">Sẵn sàng lấy món</span></c:when>
                                        <c:when test="${o.status == 'DELIVERING'}"><span class="badge bg-primary">Đang giao hàng</span></c:when>
                                        <c:when test="${o.status == 'COMPLETED'}"><span class="badge bg-success">Hoàn thành</span></c:when>
                                        <c:when test="${o.status == 'CANCELLED'}"><span class="badge bg-secondary">Đã hủy</span></c:when>
                                        <c:otherwise><span class="badge bg-dark"><c:out value="${o.status}" /></span></c:otherwise>
                                    </c:choose>
                                    <c:choose>
                                        <c:when test="${o.paymentStatus == 'PAID'}"><span class="badge bg-success">Đã thanh toán</span></c:when>
                                        <c:when test="${o.paymentStatus == 'PARTIAL'}"><span class="badge bg-info text-dark">Đã đặt cọc</span></c:when>
                                        <c:otherwise><span class="badge bg-warning text-dark">Chưa thanh toán</span></c:otherwise>
                                    </c:choose>
                                    <a href="${pageContext.request.contextPath}/invoice?orderId=${o.id}" target="_blank"
                                       class="btn btn-sm btn-outline-dark">In hóa đơn</a>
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
                                            <div class="mt-1 p-2 bg-light rounded border" style="white-space: pre-line;"><strong>Ghi chú & Phản hồi:</strong><br><c:out value="${o.orderNote}" /></div>
                                        </c:if>
                                    </div>

                                    <div class="col-md-4">
                                        <div>Tạm tính: <fmt:formatNumber value="${o.subtotal}" type="number" />đ | Phí giao: <fmt:formatNumber value="${o.shippingFee}" type="number" />đ</div>
                                        <div class="fs-6 fw-bold text-danger">Tổng thanh toán: <fmt:formatNumber value="${o.totalAmount}" type="number" />đ</div>
                                        <c:if test="${not empty lp}">
                                            <div>
                                                Thanh toán:
                                                <strong>
                                                    <c:choose>
                                                        <c:when test="${lp.paymentMethod == 'BANK_TRANSFER'}">Chuyển khoản QR</c:when>
                                                        <c:when test="${lp.paymentMethod == 'COD'}">Tiền mặt khi nhận hàng</c:when>
                                                        <c:otherwise>Tiền mặt</c:otherwise>
                                                    </c:choose>
                                                </strong>
                                                <c:choose>
                                                    <c:when test="${lp.status == 'VERIFIED'}"><span class="badge bg-success ms-1">Đã xác nhận</span></c:when>
                                                    <c:when test="${lp.status == 'REJECTED'}"><span class="badge bg-danger ms-1">Từ chối</span></c:when>
                                                    <c:otherwise><span class="badge bg-warning text-dark ms-1">Chờ đối soát</span></c:otherwise>
                                                </c:choose>
                                            </div>
                                            <c:if test="${not empty lp.transferReference}">
                                                <div class="text-primary">Mã CK: <strong><c:out value="${lp.transferReference}" /></strong></div>
                                            </c:if>
                                            <c:if test="${lp.status == 'VERIFIED' and not empty lp.verifierName}">
                                                <div class="text-success small mt-1">
                                                    <i class="bi bi-shield-check me-1"></i>Xác nhận thu tiền:
                                                    <strong><c:out value="${lp.verifierName}" /></strong> (@<c:out value="${lp.verifierUsername}" />)
                                                    <c:if test="${not empty lp.verifiedAt}">
                                                        lúc <fmt:formatDate value="${lp.verifiedAt}" pattern="dd/MM/yyyy HH:mm" />
                                                    </c:if>
                                                </div>
                                            </c:if>
                                        </c:if>
                                    </div>

                                    <div class="col-md-3 d-flex flex-column gap-1">
                                        <c:if test="${not empty lp and lp.paymentMethod == 'BANK_TRANSFER' and o.paymentStatus != 'PAID' and o.status != 'CANCELLED'}">
                                            <form action="${pageContext.request.contextPath}/staff/orders" method="post"
                                                  data-staff-name="<c:out value='${sessionScope.currentUser.fullName}' />"
                                                  onsubmit="return confirm('Xác nhận bạn (' + this.dataset.staffName + ') đã đối soát nhận đủ tiền chuyển khoản vào tài khoản nhà hàng?');">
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
                                                <button type="submit" class="btn btn-sm btn-primary w-100">Xác nhận đơn</button>
                                            </form>
                                        </c:if>
                                        <c:if test="${o.status == 'CONFIRMED'}">
                                            <form action="${pageContext.request.contextPath}/staff/orders" method="post">
                                                <input type="hidden" name="action" value="update-status">
                                                <input type="hidden" name="orderId" value="${o.id}">
                                                <input type="hidden" name="nextStatus" value="PREPARING">
                                                <button type="submit" class="btn btn-sm btn-warning w-100">Chuyển bếp chế biến</button>
                                            </form>
                                        </c:if>
                                        <c:if test="${o.status == 'PREPARING' and o.orderType == 'TAKEAWAY'}">
                                            <form action="${pageContext.request.contextPath}/staff/orders" method="post">
                                                <input type="hidden" name="action" value="update-status">
                                                <input type="hidden" name="orderId" value="${o.id}">
                                                <input type="hidden" name="nextStatus" value="READY">
                                                <button type="submit" class="btn btn-sm btn-info w-100">Sẵn sàng lấy món</button>
                                            </form>
                                        </c:if>
                                        <c:if test="${o.status == 'PREPARING' and o.orderType == 'DELIVERY'}">
                                            <form action="${pageContext.request.contextPath}/staff/orders" method="post">
                                                <input type="hidden" name="action" value="update-status">
                                                <input type="hidden" name="orderId" value="${o.id}">
                                                <input type="hidden" name="nextStatus" value="DELIVERING">
                                                <button type="submit" class="btn btn-sm btn-info w-100">Bắt đầu giao hàng</button>
                                            </form>
                                        </c:if>
                                        <c:if test="${o.status == 'READY' or o.status == 'DELIVERING'}">
                                            <c:choose>
                                                <c:when test="${not empty lp and lp.paymentMethod == 'BANK_TRANSFER' and o.paymentStatus != 'PAID'}">
                                                    <button type="button" class="btn btn-sm btn-secondary w-100 fw-bold" disabled
                                                            title="Cần xác nhận đã nhận tiền chuyển khoản trước khi hoàn tất">
                                                        Hoàn tất (Chưa xác nhận CK)
                                                    </button>
                                                    <div class="text-danger small">
                                                        <i class="bi bi-exclamation-triangle-fill me-1"></i>Bắt buộc bấm xác nhận đã chuyển khoản trước khi hoàn tất!
                                                    </div>
                                                </c:when>
                                                <c:otherwise>
                                                    <form action="${pageContext.request.contextPath}/staff/orders" method="post"
                                                          data-staff-name="<c:out value='${sessionScope.currentUser.fullName}' />"
                                                          onsubmit="return confirm('Xác nhận bạn (' + this.dataset.staffName + ') hoàn tất đơn hàng và chịu trách nhiệm xác nhận thanh toán?');">
                                                        <input type="hidden" name="action" value="update-status">
                                                        <input type="hidden" name="orderId" value="${o.id}">
                                                        <input type="hidden" name="nextStatus" value="COMPLETED">
                                                        <button type="submit" class="btn btn-sm btn-success w-100 fw-bold">
                                                            ${o.paymentStatus == 'PAID' ? 'Hoàn tất đơn hàng' : 'Hoàn tất & Xác nhận đã thu COD'}
                                                        </button>
                                                    </form>
                                                </c:otherwise>
                                            </c:choose>
                                        </c:if>
                                        <c:if test="${o.status == 'PENDING' or o.status == 'CONFIRMED' or o.status == 'DELIVERING' or o.status == 'READY'}">
                                            <form action="${pageContext.request.contextPath}/staff/orders" method="post"
                                                  onsubmit="const reason = prompt('Nhập lý do hủy đơn gửi khách (có thể để trống):', ''); if (reason === null) return false; this.querySelector('input[name=staffResponse]').value = reason; return true;">
                                                <input type="hidden" name="action" value="update-status">
                                                <input type="hidden" name="orderId" value="${o.id}">
                                                <input type="hidden" name="nextStatus" value="CANCELLED">
                                                <input type="hidden" name="staffResponse" value="">
                                                <button type="submit" class="btn btn-sm btn-outline-danger w-100">Hủy đơn</button>
                                            </form>
                                        </c:if>
                                        <c:if test="${o.status != 'COMPLETED'}">
                                            <form action="${pageContext.request.contextPath}/staff/orders" method="post" class="mt-1">
                                                <input type="hidden" name="action" value="reply">
                                                <input type="hidden" name="orderId" value="${o.id}">
                                                <div class="input-group input-group-sm">
                                                    <input type="text" name="staffResponse" class="form-control" maxlength="255"
                                                           placeholder="Gửi phản hồi khách..." required>
                                                    <button type="submit" class="btn btn-outline-primary" title="Gửi phản hồi">
                                                        <i class="bi bi-send"></i>
                                                    </button>
                                                </div>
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
