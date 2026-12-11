<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="Cấu hình Hệ thống - Quản trị" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container-fluid px-3 px-lg-4 my-4">
    <div class="row g-4">
        <div class="col-12 col-lg-3 col-xl-2">
            <jsp:include page="/WEB-INF/views/admin/_sidebar.jsp" />
        </div>
        <div class="col-12 col-lg-9 col-xl-10">

    <div class="mb-3">
        <h2 class="h4 fw-bold mb-0"><i class="bi bi-gear me-2 text-warning"></i>Cấu hình Hệ thống</h2>
        <div class="small text-muted">Cập nhật tham số vận hành (đặt cọc, giao hàng, giữ bàn) và thông tin chuyển khoản / mã QR tĩnh.</div>
    </div>

    <div class="card border-0 shadow-sm">
        <div class="card-body p-4">
            <form action="${pageContext.request.contextPath}/admin/settings" method="post" enctype="multipart/form-data">
                <div class="row g-4">
                    <div class="col-lg-7">
                        <h5 class="fw-bold mb-3 text-dark border-bottom pb-2">Tham số vận hành</h5>
                        <div class="row g-3">
                            <div class="col-md-6">
                                <label class="form-label fw-semibold">Tỷ lệ đặt cọc (%)</label>
                                <input type="number" name="depositRate" class="form-control" min="0" max="100"
                                       value="<c:out value='${settings["deposit_rate"]}' />" required>
                                <div class="form-text">Áp dụng khi đặt bàn có đặt món trước (0 - 100%).</div>
                            </div>
                            <div class="col-md-6">
                                <label class="form-label fw-semibold">Thời lượng giữ bàn (phút)</label>
                                <input type="number" name="reservationDurationMinutes" class="form-control" min="15"
                                       value="<c:out value='${settings["reservation_duration_minutes"]}' />" required>
                                <div class="form-text">Mặc định 120 phút để kiểm tra trùng lịch.</div>
                            </div>
                            <div class="col-md-6">
                                <label class="form-label fw-semibold">Phí giao hàng cố định (VNĐ)</label>
                                <input type="number" name="shippingFee" class="form-control" min="0" step="1000"
                                       value="<c:out value='${settings["shipping_fee"]}' />" required>
                            </div>
                            <div class="col-md-6">
                                <label class="form-label fw-semibold">Ngưỡng miễn phí giao hàng (VNĐ)</label>
                                <input type="number" name="freeShippingThreshold" class="form-control" min="0" step="1000"
                                       value="<c:out value='${settings["free_shipping_threshold"]}' />" required>
                            </div>
                        </div>

                        <h5 class="fw-bold mt-4 mb-3 text-dark border-bottom pb-2">Tài khoản ngân hàng nhận chuyển khoản</h5>
                        <div class="row g-3">
                            <div class="col-md-6">
                                <label class="form-label fw-semibold">Tên ngân hàng</label>
                                <input type="text" name="bankName" class="form-control" maxlength="100"
                                       value="<c:out value='${settings["bank_name"]}' />" required>
                            </div>
                            <div class="col-md-6">
                                <label class="form-label fw-semibold">Số tài khoản</label>
                                <input type="text" name="bankAccountNo" class="form-control" maxlength="50"
                                       value="<c:out value='${settings["bank_account_no"]}' />" required>
                            </div>
                            <div class="col-12">
                                <label class="form-label fw-semibold">Tên chủ tài khoản</label>
                                <input type="text" name="bankAccountName" class="form-control" maxlength="100"
                                       value="<c:out value='${settings["bank_account_name"]}' />" required>
                            </div>
                        </div>
                    </div>

                    <div class="col-lg-5">
                        <h5 class="fw-bold mb-3 text-dark border-bottom pb-2">Ảnh mã QR chuyển khoản</h5>
                        <c:set var="qrPath" value="${not empty settings['bank_qr_image'] ? settings['bank_qr_image'] : '/assets/images/default-qr.svg'}" />
                        <div class="text-center p-3 bg-light rounded border mb-3">
                            <img id="qrPreviewImg"
                                 src="${pageContext.request.contextPath}${qrPath}"
                                 alt="Mã QR chuyển khoản"
                                 class="img-fluid rounded border bg-white p-2"
                                 style="max-height: 240px;">
                        </div>
                        <div class="mb-3">
                            <label class="form-label fw-semibold">Upload ảnh QR mới (.jpg/.jpeg/.png/.webp, tối đa 5MB)</label>
                            <input type="file" name="qrImageFile" id="qrImageInput" class="form-control" accept=".jpg,.jpeg,.png,.webp">
                            <div class="form-text">Bỏ trống nếu muốn giữ nguyên ảnh QR hiện tại.</div>
                        </div>
                    </div>
                </div>

                <hr class="my-4">
                <div class="d-flex justify-content-end">
                    <button type="submit" class="btn btn-warning btn-lg fw-semibold px-4">
                        <i class="bi bi-save me-2"></i>Lưu cấu hình hệ thống
                    </button>
                </div>
            </form>
        </div>
    </div>
        </div>
    </div>
</main>

<script>
    const qrInput = document.getElementById('qrImageInput');
    const qrPreview = document.getElementById('qrPreviewImg');
    if (qrInput && qrPreview) {
        qrInput.addEventListener('change', function (e) {
            const file = e.target.files && e.target.files[0];
            if (file) {
                qrPreview.src = URL.createObjectURL(file);
            }
        });
    }
</script>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
