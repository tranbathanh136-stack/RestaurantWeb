<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Đơn hàng của tôi" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container my-4">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <h2 class="h4 fw-bold mb-0"><i class="bi bi-receipt-cutoff me-2 text-warning"></i>Đơn hàng của tôi</h2>
        <form action="${pageContext.request.contextPath}/orders" method="get" class="d-flex gap-2">
            <select name="status" class="form-select form-select-sm" onchange="this.form.submit()">
                <option value="">Tất cả trạng thái</option>
                <option value="PENDING" ${statusFilter == 'PENDING' ? 'selected' : ''}>Chờ xác nhận</option>
                <option value="CONFIRMED" ${statusFilter == 'CONFIRMED' ? 'selected' : ''}>Đã xác nhận</option>
                <option value="PREPARING" ${statusFilter == 'PREPARING' ? 'selected' : ''}>Đang chế biến</option>
                <option value="READY" ${statusFilter == 'READY' ? 'selected' : ''}>Sẵn sàng lấy món</option>
                <option value="DELIVERING" ${statusFilter == 'DELIVERING' ? 'selected' : ''}>Đang giao hàng</option>
                <option value="OPEN" ${statusFilter == 'OPEN' ? 'selected' : ''}>Đang dùng tại bàn</option>
                <option value="COMPLETED" ${statusFilter == 'COMPLETED' ? 'selected' : ''}>Hoàn thành</option>
                <option value="CANCELLED" ${statusFilter == 'CANCELLED' ? 'selected' : ''}>Đã hủy</option>
            </select>
        </form>
    </div>

    <c:if test="${not empty selectedOrder}">
        <div class="card border-warning shadow-sm mb-4">
            <div class="card-header bg-warning-subtle d-flex justify-content-between align-items-center">
                <strong>Chi tiết đơn <c:out value="${selectedOrder.orderCode}" /></strong>
                <div class="d-flex gap-2">
                    <a href="${pageContext.request.contextPath}/invoice?orderId=${selectedOrder.id}"
                       target="_blank" class="btn btn-sm btn-outline-dark">
                        <i class="bi bi-printer me-1"></i>Xem / In hóa đơn
                    </a>
                    <a href="${pageContext.request.contextPath}/orders" class="btn btn-sm btn-outline-secondary">Đóng</a>
                </div>
            </div>
            <div class="card-body">
                <div class="row g-3 mb-3 small">
                    <div class="col-md-4">
                        <div>
                            <strong>Loại đơn:</strong>
                            <c:choose>
                                <c:when test="${selectedOrder.orderType == 'DELIVERY'}">Giao hàng tận nơi</c:when>
                                <c:when test="${selectedOrder.orderType == 'TAKEAWAY'}">Đặt mang về</c:when>
                                <c:otherwise>Ăn tại bàn</c:otherwise>
                            </c:choose>
                        </div>
                        <div>
                            <strong>Trạng thái:</strong>
                            <span class="badge bg-primary">
                                <c:choose>
                                    <c:when test="${selectedOrder.status == 'OPEN'}">Đang dùng tại bàn</c:when>
                                    <c:when test="${selectedOrder.status == 'PENDING'}">Chờ xác nhận</c:when>
                                    <c:when test="${selectedOrder.status == 'CONFIRMED'}">Đã xác nhận</c:when>
                                    <c:when test="${selectedOrder.status == 'PREPARING'}">Đang chế biến</c:when>
                                    <c:when test="${selectedOrder.status == 'READY'}">Sẵn sàng lấy món</c:when>
                                    <c:when test="${selectedOrder.status == 'DELIVERING'}">Đang giao hàng</c:when>
                                    <c:when test="${selectedOrder.status == 'COMPLETED'}">Hoàn thành</c:when>
                                    <c:when test="${selectedOrder.status == 'CANCELLED'}">Đã hủy</c:when>
                                    <c:otherwise><c:out value="${selectedOrder.status}" /></c:otherwise>
                                </c:choose>
                            </span>
                        </div>
                        <div>
                            <strong>Thanh toán:</strong>
                            <span class="badge ${selectedOrder.paymentStatus == 'PAID' ? 'bg-success' : (selectedOrder.paymentStatus == 'PARTIAL' ? 'bg-info text-dark' : 'bg-warning text-dark')}">
                                <c:choose>
                                    <c:when test="${selectedOrder.paymentStatus == 'PAID'}">Đã thanh toán</c:when>
                                    <c:when test="${selectedOrder.paymentStatus == 'PARTIAL'}">Đã đặt cọc</c:when>
                                    <c:otherwise>Chưa thanh toán</c:otherwise>
                                </c:choose>
                            </span>
                        </div>
                        <div class="text-muted mt-1">
                            Gọi món lúc: <fmt:formatDate value="${selectedOrder.createdAt}" pattern="dd/MM/yyyy HH:mm" />
                            <c:if test="${not empty selectedOrder.updatedAt}">
                                <br>Cập nhật lúc: <fmt:formatDate value="${selectedOrder.updatedAt}" pattern="dd/MM/yyyy HH:mm" />
                            </c:if>
                        </div>
                    </div>
                    <div class="col-md-4">
                        <c:if test="${not empty selectedOrder.receiverName}">
                            <div><strong>Người nhận:</strong> <c:out value="${selectedOrder.receiverName}" /> - <c:out value="${selectedOrder.receiverPhone}" /></div>
                        </c:if>
                        <c:if test="${not empty selectedOrder.deliveryAddress}">
                            <div><strong>Địa chỉ:</strong> <c:out value="${selectedOrder.deliveryAddress}" /></div>
                        </c:if>
                        <c:if test="${not empty selectedOrder.tableCode}">
                            <div><strong>Bàn phục vụ:</strong> <c:out value="${selectedOrder.tableCode}" /></div>
                        </c:if>
                        <c:if test="${not empty selectedOrder.orderNote}">
                            <div class="mt-1 p-2 bg-light rounded border" style="white-space: pre-line;">
                                <strong>Ghi chú &amp; Phản hồi:</strong><br><c:out value="${selectedOrder.orderNote}" />
                            </div>
                        </c:if>
                    </div>
                    <div class="col-md-4">
                        <div><strong>Tạm tính:</strong> <fmt:formatNumber value="${selectedOrder.subtotal}" type="number" />đ</div>
                        <div><strong>Phí ship:</strong> <fmt:formatNumber value="${selectedOrder.shippingFee}" type="number" />đ</div>
                        <c:if test="${selectedOrder.depositDeducted > 0}">
                            <div class="text-success"><strong>Đã trừ cọc:</strong> -<fmt:formatNumber value="${selectedOrder.depositDeducted}" type="number" />đ</div>
                        </c:if>
                        <div class="fs-6 text-danger"><strong>Cần thanh toán: <fmt:formatNumber value="${selectedOrder.totalAmount}" type="number" />đ</strong></div>
                    </div>
                </div>

                <div class="table-responsive mb-3">
                    <table class="table table-sm table-bordered align-middle mb-0">
                        <thead class="table-light">
                            <tr>
                                <th>Món ăn</th>
                                <th class="text-end">Đơn giá</th>
                                <th class="text-center">SL</th>
                                <th>Ghi chú</th>
                                <th>Trạng thái</th>
                                <th class="text-end">Thành tiền</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="it" items="${selectedItems}">
                                <tr class="${it.itemStatus == 'CANCELLED' ? 'text-decoration-line-through text-muted' : ''}">
                                    <td><c:out value="${it.itemName}" /></td>
                                    <td class="text-end"><fmt:formatNumber value="${it.unitPrice}" type="number" />đ</td>
                                    <td class="text-center"><c:out value="${it.quantity}" /></td>
                                    <td><c:out value="${it.itemNote}" /></td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${it.itemStatus == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ chế biến</span></c:when>
                                            <c:when test="${it.itemStatus == 'PREPARING'}"><span class="badge bg-info text-dark">Đang làm</span></c:when>
                                            <c:when test="${it.itemStatus == 'SERVED'}"><span class="badge bg-success">Đã lên món</span></c:when>
                                            <c:when test="${it.itemStatus == 'CANCELLED'}"><span class="badge bg-secondary">Đã hủy</span></c:when>
                                            <c:otherwise><span class="badge bg-secondary"><c:out value="${it.itemStatus}" /></span></c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td class="text-end"><fmt:formatNumber value="${it.lineTotal}" type="number" />đ</td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>

                <c:set var="needBankProof" value="false" />
                <c:set var="existingRef" value="" />
                <c:forEach var="p" items="${selectedPayments}">
                    <c:if test="${p.paymentMethod == 'BANK_TRANSFER'}">
                        <c:set var="needBankProof" value="true" />
                        <c:if test="${not empty p.transferReference}">
                            <c:set var="existingRef" value="${p.transferReference}" />
                        </c:if>
                    </c:if>
                </c:forEach>

                <c:if test="${needBankProof and selectedOrder.paymentStatus != 'PAID' and selectedOrder.status != 'CANCELLED'}">
                    <div class="alert alert-light border">
                        <div class="row align-items-center g-3">
                            <div class="col-auto">
                                <img src="${pageContext.request.contextPath}<c:out value='${not empty settings.bank_qr_image ? settings.bank_qr_image : "/assets/images/default-qr.svg"}' />"
                                     alt="QR Thanh toán" width="130" class="border rounded">
                            </div>
                            <div class="col">
                                <h6 class="fw-bold mb-1">Thông tin chuyển khoản cho đơn <c:out value="${selectedOrder.orderCode}" /></h6>
                                <div class="small">
                                    Ngân hàng: <strong><c:out value="${settings.bank_name}" /></strong> |
                                    STK: <strong><c:out value="${settings.bank_account_no}" /></strong> |
                                    Chủ TK: <strong><c:out value="${settings.bank_account_name}" /></strong><br>
                                    Số tiền: <strong class="text-danger"><fmt:formatNumber value="${selectedOrder.totalAmount}" type="number" />đ</strong> |
                                    Nội dung CK: <strong class="text-primary"><c:out value="${selectedOrder.orderCode}" /></strong>
                                </div>
                                <form action="${pageContext.request.contextPath}/orders/payment" method="post" class="row g-2 mt-2">
                                    <input type="hidden" name="orderId" value="${selectedOrder.id}">
                                    <div class="col-md-7">
                                        <input type="text" class="form-control form-control-sm" name="transferReference" required
                                               placeholder="Nhập mã giao dịch ngân hàng..."
                                               value="<c:out value='${existingRef}' />">
                                    </div>
                                    <div class="col-md-5">
                                        <button type="submit" class="btn btn-sm btn-primary w-100">
                                            <i class="bi bi-send-check me-1"></i>Tôi đã chuyển khoản
                                        </button>
                                    </div>
                                </form>
                            </div>
                        </div>
                    </div>
                </c:if>
            </div>
        </div>
    </c:if>

    <div class="card shadow-sm border-0">
        <div class="table-responsive">
            <table class="table table-hover align-middle mb-0">
                <thead class="table-dark">
                    <tr>
                        <th>Mã đơn</th>
                        <th>Loại đơn</th>
                        <th>Thời gian</th>
                        <th class="text-end">Tổng tiền</th>
                        <th>Trạng thái</th>
                        <th>Thanh toán</th>
                        <th class="text-end">Thao tác</th>
                    </tr>
                </thead>
                <tbody>
                    <c:choose>
                        <c:when test="${empty orders}">
                            <tr>
                                <td colspan="7" class="text-center py-4 text-muted">Bạn chưa có đơn hàng nào.</td>
                            </tr>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="o" items="${orders}">
                                <c:set var="lp" value="${latestPayments[o.id]}" />
                                <tr>
                                    <td class="fw-semibold"><c:out value="${o.orderCode}" /></td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${o.orderType == 'DELIVERY'}"><span class="badge bg-primary">Giao hàng</span></c:when>
                                            <c:when test="${o.orderType == 'TAKEAWAY'}"><span class="badge bg-success">Mang về</span></c:when>
                                            <c:otherwise><span class="badge bg-dark">Tại bàn <c:out value="${o.tableCode}" /></span></c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td class="small"><fmt:formatDate value="${o.createdAt}" pattern="dd/MM/yyyy HH:mm" /></td>
                                    <td class="text-end fw-semibold text-danger">
                                        <fmt:formatNumber value="${o.totalAmount}" type="number" />đ
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${o.status == 'OPEN'}"><span class="badge bg-info text-dark">Đang dùng tại bàn</span></c:when>
                                            <c:when test="${o.status == 'PENDING'}"><span class="badge bg-warning text-dark">Chờ xác nhận</span></c:when>
                                            <c:when test="${o.status == 'CONFIRMED'}"><span class="badge bg-primary">Đã xác nhận</span></c:when>
                                            <c:when test="${o.status == 'PREPARING'}"><span class="badge bg-info text-dark">Đang chế biến</span></c:when>
                                            <c:when test="${o.status == 'READY'}"><span class="badge bg-success">Sẵn sàng lấy món</span></c:when>
                                            <c:when test="${o.status == 'DELIVERING'}"><span class="badge bg-primary">Đang giao hàng</span></c:when>
                                            <c:when test="${o.status == 'COMPLETED'}"><span class="badge bg-success">Hoàn thành</span></c:when>
                                            <c:when test="${o.status == 'CANCELLED'}"><span class="badge bg-secondary">Đã hủy</span></c:when>
                                            <c:otherwise><span class="badge bg-secondary"><c:out value="${o.status}" /></span></c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td>
                                        <span class="badge ${o.paymentStatus == 'PAID' ? 'bg-success' : (o.paymentStatus == 'PARTIAL' ? 'bg-warning text-dark' : 'bg-light text-dark border')}">
                                            <c:choose>
                                                <c:when test="${o.paymentStatus == 'PAID'}">Đã thanh toán</c:when>
                                                <c:when test="${o.paymentStatus == 'PARTIAL'}">Đã đặt cọc</c:when>
                                                <c:otherwise>Chưa thanh toán</c:otherwise>
                                            </c:choose>
                                        </span>
                                        <c:if test="${not empty lp}">
                                            <div class="small text-muted">
                                                <c:choose>
                                                    <c:when test="${lp.paymentMethod == 'BANK_TRANSFER'}">Chuyển khoản QR</c:when>
                                                    <c:when test="${lp.paymentMethod == 'COD'}">Thanh toán khi nhận</c:when>
                                                    <c:otherwise>Tiền mặt</c:otherwise>
                                                </c:choose>
                                            </div>
                                        </c:if>
                                    </td>
                                    <td class="text-end">
                                        <a href="${pageContext.request.contextPath}/orders/detail?id=${o.id}"
                                           class="btn btn-sm btn-outline-primary">Chi tiết</a>
                                        <a href="${pageContext.request.contextPath}/invoice?orderId=${o.id}"
                                           target="_blank" class="btn btn-sm btn-outline-dark">Hóa đơn</a>
                                        <c:if test="${o.orderType != 'DINE_IN' and o.status == 'PENDING'}">
                                            <form action="${pageContext.request.contextPath}/orders/cancel" method="post" class="d-inline"
                                                  onsubmit="return confirm('Bạn chắc chắn muốn hủy đơn hàng này?');">
                                                <input type="hidden" name="orderId" value="${o.id}">
                                                <button type="submit" class="btn btn-sm btn-outline-danger">Hủy</button>
                                            </form>
                                        </c:if>
                                    </td>
                                </tr>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                </tbody>
            </table>
        </div>
    </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
