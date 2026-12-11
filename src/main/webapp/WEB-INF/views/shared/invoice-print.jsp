<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Hóa đơn <c:out value="${order.orderCode}" /></title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <style>
        body { background: #f3f4f6; font-family: system-ui, -apple-system, sans-serif; }
        .invoice-paper { max-width: 560px; margin: 24px auto; background: #fff; padding: 24px; border: 1px solid #e5e7eb; border-radius: 8px; }
        .dashed-line { border-top: 1px dashed #9ca3af; margin: 12px 0; }
        @media print {
            body { background: #fff; margin: 0; }
            .no-print { display: none !important; }
            .invoice-paper { max-width: 100%; margin: 0; border: none; border-radius: 0; padding: 8px; box-shadow: none !important; }
        }
    </style>
</head>
<body>
<div class="container">
    <div class="text-center mt-3 no-print">
        <button type="button" class="btn btn-dark me-2" onclick="window.print()">In hóa đơn / Lưu PDF</button>
        <button type="button" class="btn btn-outline-secondary" onclick="window.history.back()">Quay lại</button>
    </div>

    <div class="invoice-paper shadow-sm">
        <div class="text-center">
            <h4 class="fw-bold mb-1">NHÀ HÀNG WEB ORDER</h4>
            <div class="small text-muted">54 Nguyễn Lương Bằng, Liên Chiểu, Đà Nẵng</div>
            <div class="small text-muted">Hotline: 0901 000 001</div>
            <h5 class="fw-bold mt-3 mb-0">HÓA ĐƠN THANH TOÁN</h5>
            <div class="small">Mã hóa đơn: <strong><c:out value="${order.orderCode}" /></strong></div>
        </div>

        <div class="dashed-line"></div>

        <div class="small">
            <div class="d-flex justify-content-between">
                <span>Loại đơn:</span>
                <strong>
                    <c:choose>
                        <c:when test="${order.orderType == 'DINE_IN'}">Tại bàn (<c:out value="${order.tableCode}" />)</c:when>
                        <c:when test="${order.orderType == 'DELIVERY'}">Giao hàng tận nơi</c:when>
                        <c:otherwise>Mang về (Takeaway)</c:otherwise>
                    </c:choose>
                </strong>
            </div>
            <div class="d-flex justify-content-between">
                <span>Thời gian tạo:</span>
                <span><fmt:formatDate value="${order.createdAt}" pattern="dd/MM/yyyy HH:mm" /></span>
            </div>
            <c:if test="${not empty order.completedAt}">
                <div class="d-flex justify-content-between">
                    <span>Hoàn tất:</span>
                    <span><fmt:formatDate value="${order.completedAt}" pattern="dd/MM/yyyy HH:mm" /></span>
                </div>
            </c:if>
            <c:if test="${not empty staffName}">
                <div class="d-flex justify-content-between">
                    <span>Nhân viên phụ trách:</span>
                    <span>
                        <c:out value="${staffName}" /><c:if test="${not empty order.staffUsername}"> (@<c:out value="${order.staffUsername}" />)</c:if>
                    </span>
                </div>
            </c:if>
            <c:if test="${not empty order.receiverName}">
                <div class="d-flex justify-content-between">
                    <span>Khách hàng:</span>
                    <span><c:out value="${order.receiverName}" /> - <c:out value="${order.receiverPhone}" /></span>
                </div>
            </c:if>
            <c:if test="${empty order.receiverName and not empty customerAccountName}">
                <div class="d-flex justify-content-between">
                    <span>Khách hàng:</span>
                    <span><c:out value="${customerAccountName}" /></span>
                </div>
            </c:if>
            <c:if test="${not empty order.deliveryAddress}">
                <div><strong>Địa chỉ giao:</strong> <c:out value="${order.deliveryAddress}" /></div>
            </c:if>
        </div>

        <div class="dashed-line"></div>

        <table class="table table-sm mb-0 small">
            <thead>
                <tr>
                    <th>Món</th>
                    <th class="text-center">SL</th>
                    <th class="text-end">Đơn giá</th>
                    <th class="text-end">Thành tiền</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach var="item" items="${orderItems}">
                    <c:if test="${item.itemStatus != 'CANCELLED'}">
                        <tr>
                            <td>
                                <div><c:out value="${item.itemName}" /></div>
                                <c:if test="${not empty item.itemNote}">
                                    <div class="text-muted fst-italic"><c:out value="${item.itemNote}" /></div>
                                </c:if>
                            </td>
                            <td class="text-center"><c:out value="${item.quantity}" /></td>
                            <td class="text-end"><fmt:formatNumber value="${item.unitPrice}" type="number" /></td>
                            <td class="text-end"><fmt:formatNumber value="${item.lineTotal}" type="number" /></td>
                        </tr>
                    </c:if>
                </c:forEach>
            </tbody>
        </table>

        <div class="dashed-line"></div>

        <div class="small">
            <div class="d-flex justify-content-between mb-1">
                <span>Tạm tính tiền món:</span>
                <span><fmt:formatNumber value="${order.subtotal}" type="number" />đ</span>
            </div>
            <c:if test="${order.shippingFee > 0}">
                <div class="d-flex justify-content-between mb-1">
                    <span>Phí giao hàng:</span>
                    <span><fmt:formatNumber value="${order.shippingFee}" type="number" />đ</span>
                </div>
            </c:if>
            <c:if test="${order.depositDeducted > 0}">
                <div class="d-flex justify-content-between mb-1 text-success">
                    <span>Tiền cọc đã khấu trừ:</span>
                    <span>-<fmt:formatNumber value="${order.depositDeducted}" type="number" />đ</span>
                </div>
            </c:if>
            <div class="d-flex justify-content-between fs-5 fw-bold mt-2">
                <span>TỔNG THANH TOÁN:</span>
                <span><fmt:formatNumber value="${order.totalAmount}" type="number" />đ</span>
            </div>
            <div class="d-flex justify-content-between mt-1">
                <span>Trạng thái thanh toán:</span>
                <strong>
                    <c:choose>
                        <c:when test="${order.paymentStatus == 'PAID'}">Đã thanh toán</c:when>
                        <c:when test="${order.paymentStatus == 'PARTIAL'}">Đã đặt cọc một phần</c:when>
                        <c:otherwise>Chưa thanh toán</c:otherwise>
                    </c:choose>
                </strong>
            </div>
            <c:if test="${not empty payments}">
                <div class="mt-2">
                    <span class="fw-semibold">Chi tiết giao dịch & Đối soát:</span>
                    <c:forEach var="p" items="${payments}">
                        <div class="text-muted">
                            - <c:choose>
                                <c:when test="${p.paymentMethod == 'BANK_TRANSFER'}">Chuyển khoản QR</c:when>
                                <c:when test="${p.paymentMethod == 'COD'}">Tiền mặt khi nhận hàng</c:when>
                                <c:otherwise>Tiền mặt</c:otherwise>
                            </c:choose>
                            (<c:choose>
                                <c:when test="${p.status == 'VERIFIED'}">Đã xác nhận</c:when>
                                <c:when test="${p.status == 'REJECTED'}">Từ chối</c:when>
                                <c:otherwise>Chờ đối soát</c:otherwise>
                            </c:choose>):
                            <fmt:formatNumber value="${p.amount}" type="number" />đ
                            <c:if test="${not empty p.transferReference}"> | Mã CK: <c:out value="${p.transferReference}" /></c:if>
                            <c:if test="${not empty p.verifierName}">
                                | NV xác nhận: <strong><c:out value="${p.verifierName}" /></strong> (@<c:out value="${p.verifierUsername}" />)
                                <c:if test="${not empty p.verifiedAt}"> lúc <fmt:formatDate value="${p.verifiedAt}" pattern="dd/MM/yyyy HH:mm" /></c:if>
                            </c:if>
                        </div>
                    </c:forEach>
                </div>
            </c:if>
        </div>

        <div class="dashed-line"></div>
        <div class="text-center small text-muted">
            Cảm ơn quý khách đã sử dụng dịch vụ!<br>Hẹn gặp lại quý khách.
        </div>
    </div>
</div>
</body>
</html>
