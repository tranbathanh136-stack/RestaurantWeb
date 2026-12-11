<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="Đăng nhập - Restaurant Web Order" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container my-5">
    <div class="row justify-content-center">
        <div class="col-12 col-sm-10 col-md-6 col-lg-4">
            <div class="card border-0 shadow-sm">
                <div class="card-body p-4">
                    <div class="text-center mb-4">
                        <i class="bi bi-shop text-warning fs-1"></i>
                        <h2 class="h4 fw-bold mt-2 mb-1">Đăng nhập hệ thống</h2>
                        <p class="small text-muted mb-0">Restaurant Web Order</p>
                    </div>

                    <c:if test="${not empty error}">
                        <div class="alert alert-danger py-2 small" role="alert">
                            <i class="bi bi-exclamation-circle me-1"></i><c:out value="${error}" />
                        </div>
                    </c:if>

                    <c:if test="${not empty info}">
                        <div class="alert alert-info py-2 small" role="alert">
                            <i class="bi bi-info-circle me-1"></i><c:out value="${info}" />
                        </div>
                    </c:if>

                    <form action="${pageContext.request.contextPath}/login" method="post">
                        <div class="mb-3">
                            <label for="username" class="form-label fw-semibold">Tên đăng nhập hoặc Email</label>
                            <input type="text" id="username" name="username" class="form-control"
                                   value="<c:out value='${username}' />"
                                   placeholder="Nhập username hoặc email..." required autofocus>
                        </div>

                        <div class="mb-3">
                            <label for="password" class="form-label fw-semibold">Mật khẩu</label>
                            <input type="password" id="password" name="password" class="form-control"
                                   placeholder="Nhập mật khẩu..." required>
                        </div>

                        <button type="submit" class="btn btn-warning w-100 fw-semibold">
                            <i class="bi bi-box-arrow-in-right me-1"></i>Đăng nhập
                        </button>
                    </form>

                    
                </div>
            </div>
        </div>
    </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
