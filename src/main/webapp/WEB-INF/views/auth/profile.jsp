<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container my-4">
    <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-2">
        <div>
            <h1 class="h3 fw-bold mb-1">
                <i class="bi bi-person-badge text-warning me-2"></i>Hồ sơ cá nhân
            </h1>
            <p class="text-muted small mb-0">Quản lý thông tin liên hệ và bảo mật tài khoản của bạn.</p>
        </div>
        <c:if test="${profileUser.role == 'USER'}">
            <div class="d-flex gap-2">
                <a href="${pageContext.request.contextPath}/orders" class="btn btn-outline-dark btn-sm">
                    <i class="bi bi-bag-check me-1"></i>Đơn hàng của tôi
                </a>
                <a href="${pageContext.request.contextPath}/reservation/list" class="btn btn-outline-warning text-dark btn-sm">
                    <i class="bi bi-calendar-check me-1"></i>Lịch đặt bàn
                </a>
            </div>
        </c:if>
    </div>

    <div class="row g-4">
        <div class="col-lg-7">
            <div class="card shadow-sm border-0 h-100">
                <div class="card-header bg-white fw-bold py-3">
                    <i class="bi bi-card-text me-2 text-warning"></i>Thông tin tài khoản
                </div>
                <div class="card-body">
                    <form method="post" action="${pageContext.request.contextPath}/profile">
                        <input type="hidden" name="action" value="updateProfile">
                        <div class="row g-3">
                            <div class="col-md-6">
                                <label class="form-label text-muted small">Tên đăng nhập</label>
                                <input type="text" class="form-control bg-light" value="<c:out value='${profileUser.username}' />" readonly>
                            </div>
                            <div class="col-md-6">
                                <label class="form-label text-muted small">Vai trò</label>
                                <input type="text" class="form-control bg-light" value="<c:out value='${profileUser.role}' />" readonly>
                            </div>
                            <div class="col-12">
                                <label class="form-label text-muted small">Email</label>
                                <input type="text" class="form-control bg-light" value="<c:out value='${profileUser.email}' />" readonly>
                            </div>
                            <div class="col-md-6">
                                <label for="fullName" class="form-label fw-semibold">Họ và tên <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" id="fullName" name="fullName"
                                       value="<c:out value='${profileUser.fullName}' />" maxlength="100" required>
                            </div>
                            <div class="col-md-6">
                                <label for="phone" class="form-label fw-semibold">Số điện thoại <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" id="phone" name="phone"
                                       value="<c:out value='${profileUser.phone}' />" maxlength="20" required>
                            </div>
                            <div class="col-12">
                                <label for="address" class="form-label fw-semibold">Địa chỉ</label>
                                <input type="text" class="form-control" id="address" name="address"
                                       value="<c:out value='${profileUser.address}' />" maxlength="255"
                                       placeholder="Nhập địa chỉ nhận hàng mặc định">
                            </div>
                        </div>
                        <button type="submit" class="btn btn-dark mt-4">
                            <i class="bi bi-save me-1"></i>Lưu thay đổi
                        </button>
                    </form>
                </div>
            </div>
        </div>

        <div class="col-lg-5">
            <div class="card shadow-sm border-0 h-100">
                <div class="card-header bg-white fw-bold py-3">
                    <i class="bi bi-shield-lock me-2 text-warning"></i>Đổi mật khẩu
                </div>
                <div class="card-body">
                    <form method="post" action="${pageContext.request.contextPath}/profile">
                        <input type="hidden" name="action" value="changePassword">
                        <div class="mb-3">
                            <label for="currentPassword" class="form-label fw-semibold">Mật khẩu hiện tại</label>
                            <input type="password" class="form-control" id="currentPassword" name="currentPassword" required>
                        </div>
                        <div class="mb-3">
                            <label for="newPassword" class="form-label fw-semibold">Mật khẩu mới</label>
                            <input type="password" class="form-control" id="newPassword" name="newPassword"
                                   minlength="6" maxlength="100" placeholder="Tối thiểu 6 ký tự" required>
                        </div>
                        <div class="mb-3">
                            <label for="confirmPassword" class="form-label fw-semibold">Xác nhận mật khẩu mới</label>
                            <input type="password" class="form-control" id="confirmPassword" name="confirmPassword"
                                   minlength="6" maxlength="100" required>
                        </div>
                        <button type="submit" class="btn btn-warning w-100 fw-semibold">
                            <i class="bi bi-key me-1"></i>Cập nhật mật khẩu
                        </button>
                    </form>
                </div>
            </div>
        </div>
    </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
