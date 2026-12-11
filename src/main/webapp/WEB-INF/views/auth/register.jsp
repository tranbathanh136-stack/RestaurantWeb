<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container my-5">
    <div class="row justify-content-center">
        <div class="col-md-8 col-lg-6">
            <div class="card shadow-sm border-0">
                <div class="card-header bg-dark text-white py-3 text-center">
                    <h1 class="h4 mb-0 fw-bold">
                        <i class="bi bi-person-plus-fill text-warning me-2"></i>Đăng ký tài khoản khách hàng
                    </h1>
                </div>
                <div class="card-body p-4">
                    <c:if test="${not empty error}">
                        <div class="alert alert-danger" role="alert">
                            <i class="bi bi-exclamation-triangle-fill me-1"></i>
                            <c:out value="${error}" />
                        </div>
                    </c:if>

                    <form method="post" action="${pageContext.request.contextPath}/register">
                        <div class="row g-3">
                            <div class="col-md-6">
                                <label for="username" class="form-label fw-semibold">Tên đăng nhập <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" id="username" name="username"
                                       value="<c:out value='${username}' />"
                                       placeholder="vd: tuannguyen" minlength="3" maxlength="50" required>
                            </div>
                            <div class="col-md-6">
                                <label for="fullName" class="form-label fw-semibold">Họ và tên <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" id="fullName" name="fullName"
                                       value="<c:out value='${fullName}' />"
                                       placeholder="Nguyễn Văn A" maxlength="100" required>
                            </div>
                            <div class="col-md-6">
                                <label for="email" class="form-label fw-semibold">Email <span class="text-danger">*</span></label>
                                <input type="email" class="form-control" id="email" name="email"
                                       value="<c:out value='${email}' />"
                                       placeholder="email@example.com" maxlength="100" required>
                            </div>
                            <div class="col-md-6">
                                <label for="phone" class="form-label fw-semibold">Số điện thoại <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" id="phone" name="phone"
                                       value="<c:out value='${phone}' />"
                                       placeholder="0905123456" maxlength="20" required>
                            </div>
                            <div class="col-12">
                                <label for="address" class="form-label fw-semibold">Địa chỉ giao hàng mặc định</label>
                                <input type="text" class="form-control" id="address" name="address"
                                       value="<c:out value='${address}' />"
                                       placeholder="Số nhà, đường, quận/huyện, thành phố" maxlength="255">
                            </div>
                            <div class="col-md-6">
                                <label for="password" class="form-label fw-semibold">Mật khẩu <span class="text-danger">*</span></label>
                                <input type="password" class="form-control" id="password" name="password"
                                       placeholder="Tối thiểu 6 ký tự" minlength="6" maxlength="100" required>
                            </div>
                            <div class="col-md-6">
                                <label for="confirmPassword" class="form-label fw-semibold">Xác nhận mật khẩu <span class="text-danger">*</span></label>
                                <input type="password" class="form-control" id="confirmPassword" name="confirmPassword"
                                       placeholder="Nhập lại mật khẩu" minlength="6" maxlength="100" required>
                            </div>
                        </div>
                        <button type="submit" class="btn btn-warning w-100 fw-semibold py-2 mt-4">
                            Tạo tài khoản
                        </button>
                    </form>

                    <div class="text-center mt-3 small">
                        Đã có tài khoản?
                        <a href="${pageContext.request.contextPath}/login" class="fw-semibold text-decoration-none">
                            Đăng nhập ngay
                        </a>
                    </div>
                </div>
            </div>
        </div>
    </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
