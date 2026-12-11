<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="Quản lý Tài khoản - Quản trị" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container-fluid px-3 px-lg-4 my-4">
    <div class="row g-4">
        <div class="col-12 col-lg-3 col-xl-2">
            <jsp:include page="/WEB-INF/views/admin/_sidebar.jsp" />
        </div>
        <div class="col-12 col-lg-9 col-xl-10">

    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div>
            <h2 class="h4 fw-bold mb-0"><i class="bi bi-people me-2 text-warning"></i>Quản lý Tài khoản</h2>
            <div class="small text-muted">Tạo tài khoản STAFF / ADMIN, đổi vai trò, khóa hoặc mở khóa tài khoản (chặn tự khóa / tự hạ quyền tài khoản đang đăng nhập).</div>
        </div>
        <button type="button" class="btn btn-warning fw-semibold" data-bs-toggle="modal" data-bs-target="#createUserModal">
            <i class="bi bi-person-plus me-1"></i>Tạo STAFF / ADMIN
        </button>
    </div>

    <form action="${pageContext.request.contextPath}/admin/users" method="get" class="card border-0 shadow-sm mb-3">
        <div class="card-body py-2 d-flex flex-wrap gap-2 align-items-center">
            <input type="text" name="keyword" class="form-control form-control-sm" style="max-width: 300px;"
                   placeholder="Tìm tên, username, email, SĐT..." value="<c:out value='${keyword}' />">
            <select name="role" class="form-select form-select-sm w-auto" onchange="this.form.submit()">
                <option value="">Tất cả vai trò</option>
                <option value="ADMIN" ${roleFilter == 'ADMIN' ? 'selected' : ''}>ADMIN</option>
                <option value="STAFF" ${roleFilter == 'STAFF' ? 'selected' : ''}>STAFF</option>
                <option value="USER" ${roleFilter == 'USER' ? 'selected' : ''}>USER</option>
            </select>
            <button type="submit" class="btn btn-dark btn-sm"><i class="bi bi-search me-1"></i>Tìm kiếm</button>
            <c:if test="${not empty keyword or not empty roleFilter}">
                <a href="${pageContext.request.contextPath}/admin/users" class="btn btn-outline-secondary btn-sm">Xóa lọc</a>
            </c:if>
        </div>
    </form>

    <div class="card border-0 shadow-sm">
        <div class="card-body p-0">
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead class="table-light">
                        <tr>
                            <th>ID</th>
                            <th>Username</th>
                            <th>Họ tên</th>
                            <th>Email / SĐT</th>
                            <th>Vai trò</th>
                            <th class="text-center">Trạng thái</th>
                            <th class="text-end">Khóa / Mở khóa</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:choose>
                            <c:when test="${empty users}">
                                <tr>
                                    <td colspan="7" class="text-center text-muted py-4">Không tìm thấy tài khoản nào.</td>
                                </tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="u" items="${users}">
                                    <c:set var="isSelf" value="${not empty sessionScope.currentUser and u.id == sessionScope.currentUser.id}" />
                                    <tr>
                                        <td>${u.id}</td>
                                        <td class="fw-semibold">
                                            <c:out value="${u.username}" />
                                            <c:if test="${isSelf}">
                                                <span class="badge bg-info text-dark ms-1">Bạn</span>
                                            </c:if>
                                        </td>
                                        <td><c:out value="${u.fullName}" /></td>
                                        <td class="small">
                                            <div><c:out value="${u.email}" /></div>
                                            <div class="text-muted"><c:out value="${u.phone}" /></div>
                                        </td>
                                        <td>
                                            <form action="${pageContext.request.contextPath}/admin/users" method="post" class="d-flex gap-1 align-items-center">
                                                <input type="hidden" name="action" value="changeRole">
                                                <input type="hidden" name="userId" value="${u.id}">
                                                <select name="role" class="form-select form-select-sm w-auto"
                                                        onchange="this.form.submit()"
                                                        <c:if test="${isSelf}">disabled title="Không thể tự đổi vai trò chính mình"</c:if>>
                                                    <option value="USER" ${u.role == 'USER' ? 'selected' : ''}>USER</option>
                                                    <option value="STAFF" ${u.role == 'STAFF' ? 'selected' : ''}>STAFF</option>
                                                    <option value="ADMIN" ${u.role == 'ADMIN' ? 'selected' : ''}>ADMIN</option>
                                                </select>
                                            </form>
                                        </td>
                                        <td class="text-center">
                                            <span class="badge ${u.active ? 'bg-success' : 'bg-danger'}">
                                                ${u.active ? 'Hoạt động' : 'Đã khóa'}
                                            </span>
                                        </td>
                                        <td class="text-end">
                                            <form action="${pageContext.request.contextPath}/admin/users" method="post" class="d-inline"
                                                  onsubmit="return confirm('Xác nhận ${u.active ? 'khóa' : 'mở khóa'} tài khoản này?');">
                                                <input type="hidden" name="action" value="toggleActive">
                                                <input type="hidden" name="userId" value="${u.id}">
                                                <button type="submit"
                                                        class="btn btn-sm ${u.active ? 'btn-outline-danger' : 'btn-outline-success'}"
                                                        <c:if test="${isSelf}">disabled title="Không thể tự khóa tài khoản đang đăng nhập"</c:if>>
                                                    <i class="bi ${u.active ? 'bi-lock' : 'bi-unlock'} me-1"></i>${u.active ? 'Khóa' : 'Mở khóa'}
                                                </button>
                                            </form>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
        </div>
    </div>
</main>

<!-- Modal Tạo STAFF / ADMIN -->
<div class="modal fade" id="createUserModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog">
        <form action="${pageContext.request.contextPath}/admin/users" method="post" class="modal-content">
            <input type="hidden" name="action" value="create">
            <div class="modal-header">
                <h5 class="modal-title fw-bold">Tạo mới tài khoản STAFF / ADMIN</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <div class="row g-3">
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">Username <span class="text-danger">*</span></label>
                        <input type="text" name="username" class="form-control" maxlength="50" required>
                    </div>
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">Vai trò <span class="text-danger">*</span></label>
                        <select name="role" class="form-select" required>
                            <option value="STAFF">STAFF</option>
                            <option value="ADMIN">ADMIN</option>
                        </select>
                    </div>
                    <div class="col-12">
                        <label class="form-label fw-semibold">Mật khẩu (tối thiểu 6 ký tự) <span class="text-danger">*</span></label>
                        <input type="password" name="password" class="form-control" minlength="6" required>
                    </div>
                    <div class="col-12">
                        <label class="form-label fw-semibold">Họ tên <span class="text-danger">*</span></label>
                        <input type="text" name="fullName" class="form-control" maxlength="100" required>
                    </div>
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">Email <span class="text-danger">*</span></label>
                        <input type="email" name="email" class="form-control" maxlength="100" required>
                    </div>
                    <div class="col-md-6">
                        <label class="form-label fw-semibold">Số điện thoại <span class="text-danger">*</span></label>
                        <input type="text" name="phone" class="form-control" maxlength="20" required>
                    </div>
                    <div class="col-12">
                        <label class="form-label fw-semibold">Địa chỉ</label>
                        <input type="text" name="address" class="form-control" maxlength="255">
                    </div>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Hủy</button>
                <button type="submit" class="btn btn-warning fw-semibold">Tạo tài khoản</button>
            </div>
        </form>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
