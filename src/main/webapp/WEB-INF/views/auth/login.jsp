<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container my-5">
    <div class="row justify-content-center">
        <div class="col-md-6 col-lg-5">
            <div class="card shadow-sm border-0">
                <div class="card-header bg-dark text-white py-3 text-center">
                    <h1 class="h4 mb-0 fw-bold">
                        <i class="bi bi-box-arrow-in-right text-warning me-2"></i>Đăng nhập hệ thống
                    </h1>
                </div>
                <div class="card-body p-4">
                    <c:if test="${not empty sessionScope.redirectAfterLogin}">
                        <div class="alert alert-info small">
                            <i class="bi bi-info-circle me-1"></i>
                            Vui lòng đăng nhập để tiếp tục thao tác. Giỏ hàng tạm của bạn vẫn được giữ nguyên.
                        </div>
                    </c:if>

                    <c:if test="${not empty error}">
                        <div class="alert alert-danger" role="alert">
                            <i class="bi bi-exclamation-triangle-fill me-1"></i>
                            <c:out value="${error}" />
                        </div>
                    </c:if>

                    <form method="post" action="${pageContext.request.contextPath}/login">
                        <div class="mb-3">
                            <label for="identifier" class="form-label fw-semibold">Tên đăng nhập hoặc Email</label>
                            <input type="text" class="form-control" id="identifier" name="identifier"
                                   value="<c:out value='${identifier}' />"
                                   placeholder="Nhập username hoặc email..." required autofocus>
                        </div>
                        <div class="mb-3">
                            <label for="password" class="form-label fw-semibold">Mật khẩu</label>
                            <input type="password" class="form-control" id="password" name="password"
                                   placeholder="Nhập mật khẩu..." required>
                        </div>
                        <button type="submit" class="btn btn-warning w-100 fw-semibold py-2">
                            Đăng nhập
                        </button>
                    </form>

                    <div class="text-center mt-3 small">
                        Chưa có tài khoản?
                        <a href="${pageContext.request.contextPath}/register" class="fw-semibold text-decoration-none">
                            Đăng ký ngay
                        </a>
                    </div>

                    <hr class="my-4">
                    <div class="bg-light rounded p-3 small text-muted">
                        <div class="fw-semibold text-dark mb-1">
                            <i class="bi bi-key me-1"></i>Tài khoản mẫu (mật khẩu: <code>123456</code>)
                        </div>
                        <div>• Khách hàng (<code>USER</code>): <code>user01</code></div>
                        <div>• Nhân viên (<code>STAFF</code>): <code>staff01</code></div>
                        <div>• Quản trị (<code>ADMIN</code>): <code>admin</code></div>
                    </div>
                </div>
            </div>
        </div>
    </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
