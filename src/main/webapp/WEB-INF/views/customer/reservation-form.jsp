<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<c:set var="defaultName" value="${not empty customerName ? customerName : sessionScope.currentUser.fullName}" />
<c:set var="defaultPhone" value="${not empty customerPhone ? customerPhone : sessionScope.currentUser.phone}" />
<c:set var="defaultGuests" value="${not empty guestCount ? guestCount : '2'}" />

<main class="container my-4">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
        <div>
            <h1 class="h3 fw-bold mb-1">
                <i class="bi bi-calendar2-check text-warning me-2"></i>Đặt bàn trước
            </h1>
            <p class="text-muted small mb-0">
                Chọn thời gian, số khách, khu vực mong muốn và tùy chọn đặt món trước để nhà hàng chuẩn bị chu đáo.
            </p>
        </div>
        <a href="${pageContext.request.contextPath}/reservation/list" class="btn btn-outline-dark btn-sm">
            <i class="bi bi-clock-history me-1"></i>Lịch đặt bàn của tôi
        </a>
    </div>

    <c:if test="${not empty error}">
        <div class="alert alert-danger" role="alert">
            <i class="bi bi-exclamation-triangle-fill me-2"></i>
            <c:out value="${error}" />
        </div>
    </c:if>

    <c:forEach var="ci" items="${prefillCartItems}">
        <div class="d-none js-prefill-preorder-item"
             data-id="${ci.menuItemId}"
             data-qty="${ci.quantity}"
             data-size="${fn:endsWith(ci.itemName, ' (Cỡ lớn)') ? 'LARGE' : 'MEDIUM'}"
             data-note="<c:out value='${ci.itemNote}' />"></div>
    </c:forEach>
    <c:forEach var="si" items="${submittedPreorderItems}">
        <div class="d-none js-prefill-preorder-item"
             data-id="${si.menuItemId}"
             data-qty="${si.quantity}"
             data-size="${si.sizeOption}"
             data-note="<c:out value='${si.itemNote}' />"></div>
    </c:forEach>

    <div class="row g-4">
        <div class="col-lg-8">
            <form id="reservation-form"
                  method="post"
                  action="${pageContext.request.contextPath}/reservation/create"
                  data-deposit-rate="${depositRate}">
                <c:if test="${fromCart}">
                    <input type="hidden" name="fromCart" value="1">
                </c:if>

                <div class="card border-0 shadow-sm mb-4">
                    <div class="card-header bg-white py-3 fw-bold">
                        1. Thông tin đặt bàn
                    </div>
                    <div class="card-body">
                        <div class="row g-3">
                            <div class="col-md-4">
                                <label for="reservationDate" class="form-label fw-semibold">Ngày đến <span class="text-danger">*</span></label>
                                <input type="date" class="form-control" id="reservationDate" name="reservationDate"
                                       value="<c:out value='${reservationDate}' />" required>
                            </div>
                            <div class="col-md-4">
                                <label for="reservationTime" class="form-label fw-semibold">Giờ đến <span class="text-danger">*</span></label>
                                <input type="time" class="form-control" id="reservationTime" name="reservationTime"
                                       value="<c:out value='${reservationTime}' />" required>
                            </div>
                            <div class="col-md-4">
                                <label for="guestCount" class="form-label fw-semibold">Số lượng khách <span class="text-danger">*</span></label>
                                <input type="number" class="form-control" id="guestCount" name="guestCount"
                                       min="1" max="50" value="<c:out value='${defaultGuests}' />" required>
                            </div>
                            <div class="col-md-4">
                                <label for="areaPreference" class="form-label fw-semibold">Khu vực mong muốn</label>
                                <select class="form-select" id="areaPreference" name="areaPreference">
                                    <option value="Bất kỳ" <c:if test="${empty areaPreference or areaPreference == 'Bất kỳ'}">selected</c:if>>Bất kỳ</option>
                                    <option value="Tầng 1" <c:if test="${areaPreference == 'Tầng 1'}">selected</c:if>>Tầng 1</option>
                                    <option value="Tầng 2" <c:if test="${areaPreference == 'Tầng 2'}">selected</c:if>>Tầng 2</option>
                                    <option value="Phòng VIP" <c:if test="${areaPreference == 'Phòng VIP'}">selected</c:if>>Phòng VIP</option>
                                    <option value="Sân vườn" <c:if test="${areaPreference == 'Sân vườn'}">selected</c:if>>Sân vườn</option>
                                </select>
                            </div>
                            <div class="col-md-4">
                                <label for="customerName" class="form-label fw-semibold">Tên người nhận bàn <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" id="customerName" name="customerName"
                                       value="<c:out value='${defaultName}' />" maxlength="100" required>
                            </div>
                            <div class="col-md-4">
                                <label for="customerPhone" class="form-label fw-semibold">Số điện thoại <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" id="customerPhone" name="customerPhone"
                                       value="<c:out value='${defaultPhone}' />" maxlength="20" required>
                            </div>
                            <div class="col-12">
                                <label for="note" class="form-label fw-semibold">Ghi chú thêm</label>
                                <textarea class="form-control" id="note" name="note" rows="2" maxlength="1000"
                                          placeholder="VD: Chuẩn bị ghế trẻ em, trang trí sinh nhật, bàn gần cửa sổ..."><c:out value="${note}" /></textarea>
                            </div>
                        </div>
                    </div>
                </div>

                <div class="card border-0 shadow-sm mb-4">
                    <div class="card-header bg-white py-3 d-flex justify-content-between align-items-center">
                        <div class="form-check form-switch mb-0">
                            <input class="form-check-input" type="checkbox" role="switch"
                                   id="enablePreorder" name="enablePreorder" value="1"
                                   <c:if test="${enablePreorder or not empty prefillCartItems or not empty submittedPreorderItems}">checked</c:if>>
                            <label class="form-check-label fw-bold" for="enablePreorder">
                                2. Đặt món trước kèm bàn (Yêu cầu đặt cọc ${depositRate}%)
                            </label>
                        </div>
                    </div>

                    <div id="preorder-section" class="card-body d-none">

                        <h2 class="h6 fw-bold mb-2">Món đã chọn đặt trước</h2>
                        <div class="table-responsive mb-3">
                            <table class="table table-sm align-middle">
                                <thead class="table-light">
                                    <tr>
                                        <th>Món ăn</th>
                                        <th>SL</th>
                                        <th>Ghi chú chế biến</th>
                                        <th class="text-end">Thành tiền</th>
                                        <th class="text-end">Bỏ</th>
                                    </tr>
                                </thead>
                                <tbody id="preorder-selected-body">
                                    <tr id="preorder-empty-row">
                                        <td colspan="5" class="text-center text-muted small py-3">
                                            Chưa chọn món đặt trước nào. Nhấn nút <strong>+ Chọn</strong> bên dưới để thêm món.
                                        </td>
                                    </tr>
                                </tbody>
                            </table>
                        </div>

                        <div class="bg-light rounded p-3 mb-4 d-flex flex-wrap justify-content-between align-items-center gap-2">
                            <div>
                                <div class="small text-muted">Tổng tiền món đặt trước:</div>
                                <div id="preorder-subtotal-preview" class="fw-bold fs-5 text-dark">0đ</div>
                            </div>
                            <div class="text-md-end">
                                <div class="small text-muted">Tiền cọc cần chuyển (${depositRate}%):</div>
                                <div id="preorder-deposit-preview" class="fw-bold fs-5 text-danger">0đ</div>
                            </div>
                        </div>

                        <h2 class="h6 fw-bold mb-2">Chọn nhanh từ thực đơn đang phục vụ</h2>
                        <div class="row g-2 mb-3">
                            <div class="col-md-7">
                                <input type="text" id="preorder-search" class="form-control form-control-sm"
                                       placeholder="Tìm tên món ăn...">
                            </div>
                            <div class="col-md-5">
                                <select id="preorder-category-filter" class="form-select form-select-sm">
                                    <option value="">Tất cả danh mục</option>
                                    <c:forEach var="cat" items="${categories}">
                                        <option value="${cat.id}"><c:out value="${cat.name}" /></option>
                                    </c:forEach>
                                </select>
                            </div>
                        </div>

                        <div class="border rounded" style="max-height:300px;overflow-y:auto;">
                            <table class="table table-sm table-hover align-middle mb-0">
                                <tbody>
                                    <c:forEach var="m" items="${availableMenuItems}">
                                        <c:set var="mImg" value="${not empty m.imageUrl ? m.imageUrl : '/assets/images/default-dish.svg'}" />
                                        <c:set var="hasSize" value="${m.categoryId != 6 or fn:contains(m.name, 'Trà') or fn:contains(m.name, 'Nước ép') or fn:contains(m.name, 'Cà phê')}" />
                                        <tr class="preorder-menu-row"
                                            data-id="${m.id}"
                                            data-name="<c:out value='${m.name}' />"
                                            data-price="${m.price}"
                                            data-has-size="${hasSize}"
                                            data-category-id="${m.categoryId}"
                                            data-search="<c:out value='${m.name} ${m.categoryName}' />">
                                            <td class="ps-3">
                                                <div class="d-flex align-items-center gap-2">
                                                    <img src="${pageContext.request.contextPath}${mImg}"
                                                         alt="<c:out value='${m.name}' />"
                                                         class="rounded border flex-shrink-0"
                                                         style="width:48px;height:48px;object-fit:cover;"
                                                         onerror="this.src='${pageContext.request.contextPath}/assets/images/default-dish.svg'">
                                                    <div>
                                                        <div class="fw-semibold small"><c:out value="${m.name}" /></div>
                                                        <div class="text-muted" style="font-size:0.75rem;"><c:out value="${m.categoryName}" /></div>
                                                    </div>
                                                </div>
                                            </td>
                                            <td class="text-end fw-semibold text-danger small text-nowrap js-preorder-row-price" data-base-price="${m.price}">
                                                <fmt:formatNumber value="${m.price}" type="number" groupingUsed="true" />đ
                                            </td>
                                            <td class="text-end pe-3" style="width:195px;">
                                                <div class="d-inline-flex align-items-center gap-1">
                                                    <c:if test="${hasSize}">
                                                        <select class="form-select form-select-sm py-0 js-preorder-size-select" style="width:auto;min-width:86px;" aria-label="Chọn cỡ">
                                                            <option value="MEDIUM" selected>Vừa</option>
                                                            <option value="LARGE">Lớn (+40%)</option>
                                                        </select>
                                                    </c:if>
                                                    <button type="button" class="btn btn-outline-warning text-dark btn-sm py-0 px-2 text-nowrap js-preorder-add">
                                                        + Chọn
                                                    </button>
                                                </div>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </div>

                <div class="d-grid d-md-flex justify-content-md-end">
                    <button type="submit" class="btn btn-warning btn-lg fw-semibold px-5">
                        <i class="bi bi-check2-circle me-2"></i>Xác nhận Đặt bàn
                    </button>
                </div>
            </form>
        </div>

        <div class="col-lg-4">
            <div class="card border-0 shadow-sm mb-4">
                <div class="card-header bg-dark text-white py-3 fw-bold">
                    Quy trình Đặt bàn &amp; Đặt cọc
                </div>
                <div class="card-body small d-grid gap-3">
                    <div>
                        <span class="badge bg-warning text-dark me-1">Bước 1</span>
                        <strong>Gửi yêu cầu đặt bàn:</strong> Nếu chỉ đặt bàn (không chọn món trước), bạn không cần đặt cọc.
                    </div>
                    <div>
                        <span class="badge bg-warning text-dark me-1">Bước 2</span>
                        <strong>Đặt cọc ${depositRate}% (nếu đặt món trước):</strong> Quét mã QR hiển thị sau khi tạo phiếu và nhập mã giao dịch chuyển khoản.
                    </div>
                    <div>
                        <span class="badge bg-warning text-dark me-1">Bước 3</span>
                        <strong>Nhân viên duyệt &amp; gán bàn:</strong> Nhân viên xác nhận tiền cọc và xếp bàn trống phù hợp khung giờ 120 phút.
                    </div>
                    <div>
                        <span class="badge bg-warning text-dark me-1">Bước 4</span>
                        <strong>Check-in &amp; Trừ cọc:</strong> Khi đến nhà hàng, món đặt trước tự động chuyển thành đơn tại bàn và tiền cọc được khấu trừ thẳng vào hóa đơn cuối.
                    </div>
                </div>
            </div>
        </div>
    </div>
</main>

<script defer src="${pageContext.request.contextPath}/assets/js/customer.js"></script>
<jsp:include page="/WEB-INF/views/common/footer.jsp" />
