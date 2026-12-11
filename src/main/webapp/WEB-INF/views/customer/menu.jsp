<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<c:set var="canOrderCart" value="${empty sessionScope.currentUser or sessionScope.currentUser.role == 'USER'}" />

<main class="container my-4">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
        <div>
            <h1 class="h3 fw-bold mb-1">
                <i class="bi bi-journal-richtext text-warning me-2"></i>Thực đơn nhà hàng
            </h1>
            <p class="text-muted small mb-0">
                Tìm thấy <strong><c:out value="${totalItems}" /></strong> món ăn phù hợp
            </p>
        </div>
        <c:if test="${canOrderCart}">
            <a href="${pageContext.request.contextPath}/reservation/create" class="btn btn-outline-dark btn-sm">
                <i class="bi bi-calendar-plus me-1"></i>Đặt bàn kèm món trước
            </a>
        </c:if>
    </div>

    <form id="menuFilterForm" method="get" action="${pageContext.request.contextPath}/menu" class="card border-0 shadow-sm mb-4">
        <div class="card-body">
            <div class="row g-3 align-items-end">
                <div class="col-md-3">
                    <label for="keyword" class="form-label small fw-semibold">Từ khóa tìm kiếm</label>
                    <input type="text" class="form-control" id="keyword" name="keyword"
                           value="<c:out value='${keyword}' />" placeholder="Tên món, mô tả...">
                </div>
                <div class="col-md-3">
                    <label for="categoryId" class="form-label small fw-semibold">Danh mục</label>
                    <select class="form-select" id="categoryId" name="categoryId">
                        <option value="">Tất cả danh mục</option>
                        <c:forEach var="cat" items="${categories}">
                            <option value="${cat.id}" <c:if test="${selectedCategoryId == cat.id}">selected</c:if>>
                                <c:out value="${cat.name}" />
                            </option>
                        </c:forEach>
                    </select>
                </div>
                <div class="col-6 col-md-2">
                    <label for="minPrice" class="form-label small fw-semibold">Giá từ (VNĐ)</label>
                    <input type="number" class="form-control <c:if test='${not empty priceRangeError}'>is-invalid</c:if>" id="minPrice" name="minPrice" min="0" step="5000"
                           value="<c:out value='${minPrice}' />" placeholder="0">
                </div>
                <div class="col-6 col-md-2">
                    <label for="maxPrice" class="form-label small fw-semibold">Đến giá (VNĐ)</label>
                    <input type="number" class="form-control <c:if test='${not empty priceRangeError}'>is-invalid</c:if>" id="maxPrice" name="maxPrice" min="0" step="5000"
                           value="<c:out value='${maxPrice}' />" placeholder="500000">
                </div>
                <div class="col-md-2 d-flex flex-column gap-2">
                    <div class="form-check">
                        <input class="form-check-input" type="checkbox" id="onlyAvailable" name="onlyAvailable" value="1"
                               <c:if test="${onlyAvailable}">checked</c:if>>
                        <label class="form-check-label small" for="onlyAvailable">Chỉ món còn hàng</label>
                    </div>
                    <div class="d-flex gap-2">
                        <button type="submit" class="btn btn-warning fw-semibold flex-grow-1">
                            <i class="bi bi-search me-1"></i>Lọc
                        </button>
                        <a href="${pageContext.request.contextPath}/menu" class="btn btn-outline-secondary" title="Đặt lại">
                            <i class="bi bi-arrow-counterclockwise"></i>
                        </a>
                    </div>
                </div>
            </div>
            <div id="priceRangeAlert"
                 class="alert alert-warning d-flex align-items-center gap-2 py-2 px-3 small mt-3 mb-0 <c:if test='${empty priceRangeError}'>d-none</c:if>"
                 role="alert">
                <i class="bi bi-exclamation-triangle-fill"></i>
                <span id="priceRangeAlertText"><c:out value="${priceRangeError}" /></span>
            </div>
        </div>
    </form>

    <c:choose>
        <c:when test="${empty menuItems}">
            <div class="card border-0 shadow-sm text-center py-5">
                <div class="card-body">
                    <i class="bi bi-search fs-1 text-muted d-block mb-3"></i>
                    <h2 class="h5 fw-bold">Không tìm thấy món ăn phù hợp</h2>
                    <p class="text-muted small mb-3">Thử thay đổi từ khóa hoặc xóa bộ lọc để xem toàn bộ thực đơn.</p>
                    <a href="${pageContext.request.contextPath}/menu" class="btn btn-dark btn-sm">Xem tất cả món</a>
                </div>
            </div>
        </c:when>
        <c:otherwise>
            <div class="row g-4">
                <c:forEach var="item" items="${menuItems}">
                    <c:set var="imgSrc" value="${not empty item.imageUrl ? item.imageUrl : '/assets/images/default-dish.svg'}" />
                    <c:set var="hasSize" value="${item.categoryId != 6 or fn:contains(item.name, 'Trà') or fn:contains(item.name, 'Nước ép') or fn:contains(item.name, 'Cà phê')}" />
                    <div class="col-md-6 col-lg-4">
                        <div class="card dish-card js-dish-card h-100 border-0 shadow-sm">
                            <a href="${pageContext.request.contextPath}/menu/detail?id=${item.id}">
                                <img src="${pageContext.request.contextPath}${imgSrc}"
                                     class="card-img-top"
                                     alt="<c:out value='${item.name}' />"
                                     onerror="this.src='${pageContext.request.contextPath}/assets/images/default-dish.svg'">
                            </a>
                            <div class="card-body d-flex flex-column">
                                <div class="d-flex justify-content-between align-items-center mb-2">
                                    <span class="badge bg-light text-dark border">
                                        <c:out value="${item.categoryName}" />
                                    </span>
                                    <c:choose>
                                        <c:when test="${item.available}">
                                            <span class="badge bg-success-subtle text-success">Còn món</span>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="badge bg-secondary">Tạm hết</span>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                                <h2 class="h5 fw-bold mb-1">
                                    <a href="${pageContext.request.contextPath}/menu/detail?id=${item.id}"
                                       class="text-dark text-decoration-none">
                                        <c:out value="${item.name}" />
                                    </a>
                                </h2>
                                <p class="small text-muted flex-grow-1 mb-2">
                                    <c:out value="${item.description}" />
                                </p>
                                <div class="d-flex justify-content-between align-items-center mb-2">
                                    <span class="fs-5 fw-bold text-danger js-dish-price" data-base-price="${item.price}">
                                        <fmt:formatNumber value="${item.price}" type="number" groupingUsed="true" />đ
                                    </span>
                                    <a href="${pageContext.request.contextPath}/menu/detail?id=${item.id}"
                                       class="btn btn-outline-secondary btn-sm">Chi tiết</a>
                                </div>
                                <c:if test="${canOrderCart}">
                                    <div class="d-flex align-items-center gap-1 pt-2 border-top">
                                        <c:choose>
                                            <c:when test="${item.available}">
                                                <c:if test="${hasSize}">
                                                    <select class="form-select form-select-sm js-customer-size-select" style="width:auto;min-width:96px;" aria-label="Chọn cỡ phần">
                                                        <option value="MEDIUM" selected>Vừa</option>
                                                        <option value="LARGE">Lớn (+40%)</option>
                                                    </select>
                                                </c:if>
                                                <button type="button"
                                                        class="btn btn-outline-dark btn-sm js-open-note-modal"
                                                        data-bs-toggle="modal"
                                                        data-bs-target="#quickNoteModal"
                                                        data-item-id="${item.id}"
                                                        data-item-name="<c:out value='${item.name}' />"
                                                        data-item-price="${item.price}"
                                                        data-has-size="${hasSize}"
                                                        title="Chọn số lượng & ghi chú">
                                                    <i class="bi bi-pencil-square"></i>
                                                </button>
                                                <button type="button"
                                                        class="btn btn-warning btn-sm fw-semibold flex-grow-1 js-quick-add"
                                                        data-item-id="${item.id}"
                                                        data-item-name="<c:out value='${item.name}' />">
                                                    <i class="bi bi-cart-plus me-1"></i>Thêm
                                                </button>
                                            </c:when>
                                            <c:otherwise>
                                                <button type="button" class="btn btn-secondary btn-sm w-100" disabled>Hết món</button>
                                            </c:otherwise>
                                        </c:choose>
                                    </div>
                                </c:if>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>

            <c:if test="${totalPages > 1}">
                <nav class="mt-4" aria-label="Phân trang thực đơn">
                    <ul class="pagination justify-content-center">
                        <c:forEach var="p" begin="1" end="${totalPages}">
                            <c:url var="pageUrl" value="/menu">
                                <c:param name="page" value="${p}" />
                                <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}" /></c:if>
                                <c:if test="${not empty selectedCategoryId}"><c:param name="categoryId" value="${selectedCategoryId}" /></c:if>
                                <c:if test="${not empty minPrice}"><c:param name="minPrice" value="${minPrice}" /></c:if>
                                <c:if test="${not empty maxPrice}"><c:param name="maxPrice" value="${maxPrice}" /></c:if>
                                <c:if test="${onlyAvailable}"><c:param name="onlyAvailable" value="1" /></c:if>
                            </c:url>
                            <li class="page-item <c:if test='${p == currentPage}'>active</c:if>">
                                <a class="page-link" href="${pageUrl}">${p}</a>
                            </li>
                        </c:forEach>
                    </ul>
                </nav>
            </c:if>
        </c:otherwise>
    </c:choose>
</main>

<c:if test="${canOrderCart}">
    <div class="modal fade" id="quickNoteModal" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content">
                <form id="quickNoteForm">
                    <div class="modal-header">
                        <h2 class="modal-title h5 fw-bold">Thêm món kèm ghi chú</h2>
                        <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                    </div>
                    <div class="modal-body">
                        <input type="hidden" id="modalMenuItemId" name="menuItemId">
                        <div class="mb-3">
                            <div class="fw-bold fs-5" id="modalDishName"></div>
                            <div class="text-danger fw-semibold" id="modalDishPrice"></div>
                        </div>
                        <div class="mb-3" id="modalSizeGroup">
                            <label for="modalSize" class="form-label fw-semibold">Kích cỡ phần</label>
                            <select class="form-select" id="modalSize" name="size">
                                <option value="MEDIUM" selected>Cỡ: Vừa</option>
                                <option value="LARGE">Cỡ: Lớn (+40%)</option>
                            </select>
                        </div>
                        <div class="mb-3">
                            <label for="modalQuantity" class="form-label fw-semibold">Số lượng</label>
                            <input type="number" class="form-control" id="modalQuantity" name="quantity" min="1" max="99" value="1" required>
                        </div>
                        <div class="mb-0">
                            <label for="modalItemNote" class="form-label fw-semibold">Ghi chú chế biến</label>
                            <input type="text" class="form-control" id="modalItemNote" name="itemNote" maxlength="255"
                                   placeholder="VD: Ít cay, không hành, để riêng nước chấm...">
                        </div>
                    </div>
                    <div class="modal-footer">
                        <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Đóng</button>
                        <button type="submit" class="btn btn-warning fw-semibold">
                            <i class="bi bi-cart-plus me-1"></i>Thêm vào giỏ
                        </button>
                    </div>
                </form>
            </div>
        </div>
    </div>
</c:if>

<script defer src="${pageContext.request.contextPath}/assets/js/customer.js"></script>
<jsp:include page="/WEB-INF/views/common/footer.jsp" />
