<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<c:set var="canOrderCart" value="${empty sessionScope.currentUser or sessionScope.currentUser.role == 'USER'}" />
<c:set var="imgSrc" value="${not empty dish.imageUrl ? dish.imageUrl : '/assets/images/default-dish.svg'}" />
<c:set var="hasSize" value="${dish.categoryId != 6 or fn:contains(dish.name, 'Trà') or fn:contains(dish.name, 'Nước ép') or fn:contains(dish.name, 'Cà phê')}" />

<main class="container my-4">
    <nav aria-label="breadcrumb" class="mb-3">
        <ol class="breadcrumb small">
            <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/home">Trang chủ</a></li>
            <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/menu">Thực đơn</a></li>
            <li class="breadcrumb-item active" aria-current="page"><c:out value="${dish.name}" /></li>
        </ol>
    </nav>

    <div class="card border-0 shadow-sm overflow-hidden mb-5">
        <div class="row g-0">
            <div class="col-md-5 bg-light d-flex align-items-center justify-content-center">
                <img src="${pageContext.request.contextPath}${imgSrc}"
                     class="img-fluid w-100 h-100"
                     style="max-height:420px;object-fit:cover;"
                     alt="<c:out value='${dish.name}' />"
                     onerror="this.src='${pageContext.request.contextPath}/assets/images/default-dish.svg'">
            </div>
            <div class="col-md-7">
                <div class="card-body p-4 p-lg-5 d-flex flex-column h-100">
                    <div class="d-flex flex-wrap gap-2 mb-2">
                        <span class="badge bg-light text-dark border">
                            <c:out value="${dish.categoryName}" />
                        </span>
                        <c:choose>
                            <c:when test="${dish.available}">
                                <span class="badge bg-success-subtle text-success">Đang phục vụ</span>
                            </c:when>
                            <c:otherwise>
                                <span class="badge bg-secondary">Tạm hết món</span>
                            </c:otherwise>
                        </c:choose>
                    </div>

                    <h1 class="h2 fw-bold mb-2"><c:out value="${dish.name}" /></h1>
                    <div id="detailDishPrice" class="fs-3 fw-bold text-danger mb-3" data-base-price="${dish.price}">
                        <fmt:formatNumber value="${dish.price}" type="number" groupingUsed="true" />đ
                    </div>

                    <p class="text-muted mb-4">
                        <c:out value="${not empty dish.description ? dish.description : 'Món ăn đặc trưng chế biến tươi ngon mỗi ngày tại nhà hàng.'}" />
                    </p>

                    <c:if test="${canOrderCart}">
                        <form id="dish-add-cart-form" method="post" action="${pageContext.request.contextPath}/cart" class="mt-auto">
                            <input type="hidden" name="action" value="add">
                            <input type="hidden" name="menuItemId" value="${dish.id}">
                            <div class="row g-3">
                                <c:choose>
                                    <c:when test="${hasSize}">
                                        <div class="col-sm-4">
                                            <label for="detailSize" class="form-label small fw-semibold">Kích cỡ</label>
                                            <select class="form-select" id="detailSize" name="size" <c:if test="${!dish.available}">disabled</c:if>>
                                                <option value="MEDIUM" selected>Cỡ: Vừa</option>
                                                <option value="LARGE">Cỡ: Lớn (+40%)</option>
                                            </select>
                                        </div>
                                        <div class="col-sm-3">
                                            <label for="detailQty" class="form-label small fw-semibold">Số lượng</label>
                                            <input type="number" class="form-control" id="detailQty" name="quantity"
                                                   min="1" max="99" value="1" <c:if test="${!dish.available}">disabled</c:if> required>
                                        </div>
                                        <div class="col-sm-5">
                                            <label for="detailNote" class="form-label small fw-semibold">Ghi chú chế biến</label>
                                            <input type="text" class="form-control" id="detailNote" name="itemNote" maxlength="255"
                                                   placeholder="VD: Ít cay, không hành..." <c:if test="${!dish.available}">disabled</c:if>>
                                        </div>
                                    </c:when>
                                    <c:otherwise>
                                        <div class="col-sm-4">
                                            <label for="detailQty" class="form-label small fw-semibold">Số lượng</label>
                                            <input type="number" class="form-control" id="detailQty" name="quantity"
                                                   min="1" max="99" value="1" <c:if test="${!dish.available}">disabled</c:if> required>
                                        </div>
                                        <div class="col-sm-8">
                                            <label for="detailNote" class="form-label small fw-semibold">Ghi chú chế biến</label>
                                            <input type="text" class="form-control" id="detailNote" name="itemNote" maxlength="255"
                                                   placeholder="VD: Ít cay, không hành..." <c:if test="${!dish.available}">disabled</c:if>>
                                        </div>
                                    </c:otherwise>
                                </c:choose>
                            </div>
                            <div class="d-flex flex-wrap gap-2 mt-4">
                                <c:choose>
                                    <c:when test="${dish.available}">
                                        <button type="submit" class="btn btn-warning fw-semibold px-4">
                                            <i class="bi bi-cart-plus me-2"></i>Thêm vào giỏ hàng
                                        </button>
                                    </c:when>
                                    <c:otherwise>
                                        <button type="button" class="btn btn-secondary px-4" disabled>
                                            Món tạm hết
                                        </button>
                                    </c:otherwise>
                                </c:choose>
                                <a href="${pageContext.request.contextPath}/cart" class="btn btn-outline-dark">
                                    Xem giỏ hàng
                                </a>
                            </div>
                        </form>
                    </c:if>
                </div>
            </div>
        </div>
    </div>

    <c:if test="${not empty relatedItems}">
        <section>
            <h2 class="h4 fw-bold mb-3">Món ăn cùng danh mục</h2>
            <div class="row g-4">
                <c:forEach var="rel" items="${relatedItems}">
                    <c:set var="relImg" value="${not empty rel.imageUrl ? rel.imageUrl : '/assets/images/default-dish.svg'}" />
                    <c:set var="relHasSize" value="${rel.categoryId != 6 or fn:contains(rel.name, 'Trà') or fn:contains(rel.name, 'Nước ép') or fn:contains(rel.name, 'Cà phê')}" />
                    <div class="col-sm-6 col-lg-3">
                        <div class="card dish-card js-dish-card h-100 border-0 shadow-sm">
                            <a href="${pageContext.request.contextPath}/menu/detail?id=${rel.id}">
                                <img src="${pageContext.request.contextPath}${relImg}"
                                     class="card-img-top"
                                     alt="<c:out value='${rel.name}' />"
                                     onerror="this.src='${pageContext.request.contextPath}/assets/images/default-dish.svg'">
                            </a>
                            <div class="card-body d-flex flex-column">
                                <h3 class="h6 fw-bold mb-1">
                                    <a href="${pageContext.request.contextPath}/menu/detail?id=${rel.id}"
                                       class="text-dark text-decoration-none">
                                        <c:out value="${rel.name}" />
                                    </a>
                                </h3>
                                <div class="fw-bold text-danger mb-2 js-dish-price" data-base-price="${rel.price}">
                                    <fmt:formatNumber value="${rel.price}" type="number" groupingUsed="true" />đ
                                </div>
                                <c:if test="${canOrderCart}">
                                    <div class="d-flex align-items-center gap-1 mt-auto pt-2 border-top">
                                        <c:if test="${relHasSize}">
                                            <select class="form-select form-select-sm js-customer-size-select" style="width:auto;min-width:84px;" aria-label="Chọn cỡ">
                                                <option value="MEDIUM" selected>Vừa</option>
                                                <option value="LARGE">Lớn (+40%)</option>
                                            </select>
                                        </c:if>
                                        <button type="button"
                                                class="btn btn-warning btn-sm fw-semibold flex-grow-1 js-quick-add"
                                                data-item-id="${rel.id}"
                                                data-item-name="<c:out value='${rel.name}' />">
                                            <i class="bi bi-cart-plus me-1"></i>Thêm
                                        </button>
                                    </div>
                                </c:if>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </section>
    </c:if>
</main>

<script defer src="${pageContext.request.contextPath}/assets/js/customer.js"></script>
<jsp:include page="/WEB-INF/views/common/footer.jsp" />
