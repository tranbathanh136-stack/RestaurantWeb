<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<nav class="navbar navbar-expand-lg navbar-dark bg-dark sticky-top shadow-sm">
    <div class="container">
        <a class="navbar-brand fw-bold" href="${pageContext.request.contextPath}/home">
            <i class="bi bi-shop me-1 text-warning"></i>Restaurant Web Order
        </a>
        <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#mainNavbar"
                aria-controls="mainNavbar" aria-expanded="false" aria-label="Toggle navigation">
            <span class="navbar-toggler-icon"></span>
        </button>

        <div class="collapse navbar-collapse" id="mainNavbar">
            <ul class="navbar-nav me-auto mb-2 mb-lg-0">
                <li class="nav-item">
                    <a class="nav-link" href="${pageContext.request.contextPath}/home">Trang chủ</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="${pageContext.request.contextPath}/menu">Thực đơn</a>
                </li>
                <c:if test="${empty sessionScope.currentUser or sessionScope.currentUser.role == 'USER'}">
                    <li class="nav-item">
                        <a class="nav-link" href="${pageContext.request.contextPath}/reservation/create">Đặt bàn</a>
                    </li>
                </c:if>
                <li class="nav-item">
                    <a class="nav-link" href="${pageContext.request.contextPath}/about">Giới thiệu</a>
                </li>
                <c:if test="${sessionScope.currentUser.role == 'STAFF' or sessionScope.currentUser.role == 'ADMIN'}">
                    <li class="nav-item">
                        <a class="nav-link text-warning" href="${pageContext.request.contextPath}/staff/tables">
                            <i class="bi bi-grid-3x3-gap me-1"></i>POS Bàn
                        </a>
                    </li>
                </c:if>
                <c:if test="${sessionScope.currentUser.role == 'ADMIN'}">
                    <li class="nav-item">
                        <a class="nav-link text-info" href="${pageContext.request.contextPath}/admin/dashboard">
                            <i class="bi bi-speedometer2 me-1"></i>Quản trị
                        </a>
                    </li>
                </c:if>
            </ul>

            <div class="d-flex align-items-center gap-2">
                <c:if test="${empty sessionScope.currentUser or sessionScope.currentUser.role == 'USER'}">
                    <c:set var="cartCount" value="0" />
                    <c:forEach var="ci" items="${sessionScope.cart}">
                        <c:set var="cartCount" value="${cartCount + ci.quantity}" />
                    </c:forEach>
                    <a class="btn btn-outline-warning btn-sm position-relative" href="${pageContext.request.contextPath}/cart">
                        <i class="bi bi-cart3 me-1"></i>Giỏ hàng
                        <span id="navbar-cart-badge" class="badge rounded-pill bg-danger ms-1">
                            <c:out value="${cartCount}" />
                        </span>
                    </a>
                </c:if>

                <c:choose>
                    <c:when test="${empty sessionScope.currentUser}">
                        <a class="btn btn-outline-light btn-sm" href="${pageContext.request.contextPath}/login">Đăng nhập</a>
                        <a class="btn btn-warning btn-sm" href="${pageContext.request.contextPath}/register">Đăng ký</a>
                    </c:when>
                    <c:otherwise>
                        <div class="dropdown">
                            <button class="btn btn-outline-light btn-sm dropdown-toggle" type="button" data-bs-toggle="dropdown">
                                <i class="bi bi-person-circle me-1"></i>
                                <c:out value="${sessionScope.currentUser.fullName}" />
                            </button>
                            <ul class="dropdown-menu dropdown-menu-end">
                                <li><a class="dropdown-item" href="${pageContext.request.contextPath}/profile">Hồ sơ cá nhân</a></li>
                                <c:if test="${sessionScope.currentUser.role == 'USER'}">
                                    <li><a class="dropdown-item" href="${pageContext.request.contextPath}/orders">Đơn hàng của tôi</a></li>
                                    <li><a class="dropdown-item" href="${pageContext.request.contextPath}/reservation/list">Lịch đặt bàn</a></li>
                                </c:if>
                                <li><hr class="dropdown-divider"></li>
                                <li><a class="dropdown-item text-danger" href="${pageContext.request.contextPath}/logout">Đăng xuất</a></li>
                            </ul>
                        </div>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>
</nav>
