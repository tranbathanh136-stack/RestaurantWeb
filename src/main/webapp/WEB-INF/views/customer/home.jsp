<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<c:if test="${not empty sessionScope.flashSuccess or not empty sessionScope.flashError}">
    <div class="bg-dark pt-1 pb-1">
        <jsp:include page="/WEB-INF/views/common/toast.jsp" />
    </div>
</c:if>

<c:set var="canOrderCart" value="${empty sessionScope.currentUser or sessionScope.currentUser.role == 'USER'}" />

<main>

    <section class="bg-dark text-light py-5 border-top border-secondary border-opacity-25">
        <div class="container py-3">
            <div class="row align-items-center g-4">
                <div class="col-lg-7">
                    <span class="badge bg-warning text-dark mb-3 px-3 py-2">
                        <i class="bi bi-stars me-1"></i>Ẩm thực Việt chuẩn vị — Web Order tiện lợi
                    </span>
                    <h1 class="display-5 fw-bold mb-3">
                        Đặt món nhanh chóng, <span class="text-warning">đặt bàn giữ chỗ</span> chỉ trong vài bước
                    </h1>
                    <p class="lead text-light text-opacity-75 mb-4">
                        Trải nghiệm trọn vẹn 3 hình thức phục vụ: Đặt bàn trước (có thể chọn sẵn món), thưởng thức tại bàn cùng nhân viên POS, hoặc đặt giao hàng / mang về tận nơi.
                    </p>
                    <div class="d-flex flex-wrap gap-3">
                        <a href="${pageContext.request.contextPath}/menu" class="btn btn-warning btn-lg fw-semibold px-4">
                            <i class="bi bi-book me-2"></i>Khám phá Thực đơn
                        </a>
                        <c:if test="${canOrderCart}">
                            <a href="${pageContext.request.contextPath}/reservation/create" class="btn btn-outline-light btn-lg px-4">
                                <i class="bi bi-calendar2-check me-2"></i>Đặt bàn trước
                            </a>
                        </c:if>
                    </div>
                </div>
                <div class="col-lg-5">
                    <div class="card bg-secondary bg-opacity-25 border border-warning border-opacity-50 text-light">
                        <div class="card-body p-4">
                            <h2 class="h5 fw-bold text-warning mb-3">
                                <i class="bi bi-award me-2"></i>Dịch vụ nổi bật tại nhà hàng
                            </h2>
                            <ul class="list-unstyled mb-0 d-grid gap-3">
                                <li class="d-flex gap-3">
                                    <i class="bi bi-calendar-heart fs-4 text-warning"></i>
                                    <div>
                                        <div class="fw-semibold">Đặt bàn trước &amp; Pre-order</div>
                                        <div class="small text-light text-opacity-75">Đặt món trước khi đến với mức cọc 30%, được trừ trực tiếp vào hóa đơn thanh toán.</div>
                                    </div>
                                </li>
                                <li class="d-flex gap-3">
                                    <i class="bi bi-truck fs-4 text-warning"></i>
                                    <div>
                                        <div class="fw-semibold">Giao hàng &amp; Mang về</div>
                                        <div class="small text-light text-opacity-75">Miễn phí giao hàng cho đơn từ 300.000đ trở lên, hỗ trợ COD hoặc chuyển khoản QR.</div>
                                    </div>
                                </li>
                                <li class="d-flex gap-3">
                                    <i class="bi bi-cup-hot fs-4 text-warning"></i>
                                    <div>
                                        <div class="fw-semibold">Phục vụ tại bàn chuyên nghiệp</div>
                                        <div class="small text-light text-opacity-75">Không gian Tầng 1, Tầng 2, Phòng VIP và Sân vườn thoáng mát.</div>
                                    </div>
                                </li>
                            </ul>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </section>

    <section class="container my-5">
        <div class="d-flex justify-content-between align-items-center mb-3">
            <h2 class="h4 fw-bold mb-0">Danh mục thực đơn</h2>
            <a href="${pageContext.request.contextPath}/menu" class="text-decoration-none fw-semibold small">
                Xem tất cả <i class="bi bi-arrow-right"></i>
            </a>
        </div>
        <div class="row g-3">
            <c:forEach var="cat" items="${categories}">
                <div class="col-6 col-md-4 col-lg-2">
                    <a href="${pageContext.request.contextPath}/menu?categoryId=${cat.id}"
                       class="card h-100 border-0 shadow-sm text-decoration-none text-dark table-card">
                        <div class="card-body text-center p-3">
                            <i class="bi bi-egg-fried fs-3 text-warning d-block mb-2"></i>
                            <div class="fw-semibold small"><c:out value="${cat.name}" /></div>
                        </div>
                    </a>
                </div>
            </c:forEach>
        </div>
    </section>

    <section class="container mb-5">
        <div class="d-flex justify-content-between align-items-center mb-3">
            <div>
                <h2 class="h4 fw-bold mb-1">Món ăn nổi bật</h2>
                <p class="text-muted small mb-0">Những món được thực khách yêu thích nhất tại nhà hàng</p>
            </div>
            <a href="${pageContext.request.contextPath}/menu" class="btn btn-outline-dark btn-sm">
                Xem toàn bộ thực đơn
            </a>
        </div>

        <c:choose>
            <c:when test="${empty featuredItems}">
                <div class="alert alert-light border text-center py-4">
                    Hiện chưa có món ăn nào được hiển thị.
                </div>
            </c:when>
            <c:otherwise>
                <div class="row g-4">
                    <c:forEach var="item" items="${featuredItems}">
                        <c:set var="imgSrc" value="${not empty item.imageUrl ? item.imageUrl : '/assets/images/default-dish.svg'}" />
                        <c:set var="hasSize" value="${item.categoryId != 6 or fn:contains(item.name, 'Trà') or fn:contains(item.name, 'Nước ép') or fn:contains(item.name, 'Cà phê')}" />
                        <div class="col-sm-6 col-lg-3">
                            <div class="card dish-card js-dish-card h-100 border-0 shadow-sm">
                                <a href="${pageContext.request.contextPath}/menu/detail?id=${item.id}">
                                    <img src="${pageContext.request.contextPath}${imgSrc}"
                                         class="card-img-top"
                                         alt="<c:out value='${item.name}' />"
                                         onerror="this.src='${pageContext.request.contextPath}/assets/images/default-dish.svg'">
                                </a>
                                <div class="card-body d-flex flex-column">
                                    <div class="d-flex justify-content-between align-items-start gap-2 mb-1">
                                        <span class="badge bg-light text-dark border">
                                            <c:out value="${item.categoryName}" />
                                        </span>
                                        <span class="badge bg-success-subtle text-success">Còn món</span>
                                    </div>
                                    <h3 class="h6 fw-bold mt-1 mb-1">
                                        <a href="${pageContext.request.contextPath}/menu/detail?id=${item.id}"
                                           class="text-dark text-decoration-none">
                                            <c:out value="${item.name}" />
                                        </a>
                                    </h3>
                                    <p class="small text-muted flex-grow-1 mb-2">
                                        <c:out value="${item.description}" />
                                    </p>
                                    <div class="fw-bold text-danger mb-2 js-dish-price" data-base-price="${item.price}">
                                        <fmt:formatNumber value="${item.price}" type="number" groupingUsed="true" />đ
                                    </div>
                                    <c:if test="${canOrderCart}">
                                        <div class="d-flex align-items-center gap-1 pt-2 border-top">
                                            <c:if test="${hasSize}">
                                                <select class="form-select form-select-sm js-customer-size-select" style="width:auto;min-width:88px;" aria-label="Chọn cỡ">
                                                    <option value="MEDIUM" selected>Vừa</option>
                                                    <option value="LARGE">Lớn (+40%)</option>
                                                </select>
                                            </c:if>
                                            <button type="button"
                                                    class="btn btn-warning btn-sm fw-semibold flex-grow-1 js-quick-add"
                                                    data-item-id="${item.id}"
                                                    data-item-name="<c:out value='${item.name}' />">
                                                <i class="bi bi-cart-plus me-1"></i>Thêm
                                            </button>
                                        </div>
                                    </c:if>
                                </div>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</main>

<script defer src="${pageContext.request.contextPath}/assets/js/customer.js"></script>
<jsp:include page="/WEB-INF/views/common/footer.jsp" />
