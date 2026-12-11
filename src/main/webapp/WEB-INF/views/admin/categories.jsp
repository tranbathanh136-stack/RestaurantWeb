<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="Quản lý Danh mục món - Quản trị" scope="request" />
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
            <h2 class="h4 fw-bold mb-0"><i class="bi bi-tags me-2 text-warning"></i>Quản lý Danh mục món</h2>
            <div class="small text-muted">Thêm, sửa, bật/tắt hiển thị và xóa danh mục (không cho xóa khi đang có món ăn).</div>
        </div>
        <button type="button" class="btn btn-warning fw-semibold" data-bs-toggle="modal" data-bs-target="#createCategoryModal">
            <i class="bi bi-plus-circle me-1"></i>Thêm danh mục
        </button>
    </div>

    <form action="${pageContext.request.contextPath}/admin/categories" method="get" class="card border-0 shadow-sm mb-3">
        <div class="card-body py-2 d-flex flex-wrap gap-2 align-items-center">
            <input type="text" name="keyword" class="form-control form-control-sm" style="max-width: 320px;"
                   placeholder="Tìm theo tên danh mục..." value="<c:out value='${keyword}' />">
            <button type="submit" class="btn btn-dark btn-sm"><i class="bi bi-search me-1"></i>Tìm kiếm</button>
            <c:if test="${not empty keyword}">
                <a href="${pageContext.request.contextPath}/admin/categories" class="btn btn-outline-secondary btn-sm">Xóa lọc</a>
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
                            <th>Tên danh mục</th>
                            <th>Mô tả</th>
                            <th class="text-center">Thứ tự</th>
                            <th class="text-center">Số món</th>
                            <th class="text-center">Hiển thị</th>
                            <th class="text-end">Thao tác</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:choose>
                            <c:when test="${empty categories}">
                                <tr>
                                    <td colspan="7" class="text-center text-muted py-4">Không tìm thấy danh mục nào.</td>
                                </tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="c" items="${categories}">
                                    <c:set var="itemCount" value="${menuCounts[c.id]}" />
                                    <tr>
                                        <td>${c.id}</td>
                                        <td class="fw-semibold"><c:out value="${c.name}" /></td>
                                        <td class="text-muted small"><c:out value="${c.description}" /></td>
                                        <td class="text-center">${c.displayOrder}</td>
                                        <td class="text-center"><span class="badge bg-light text-dark border">${itemCount}</span></td>
                                        <td class="text-center">
                                            <form action="${pageContext.request.contextPath}/admin/categories" method="post" class="d-inline">
                                                <input type="hidden" name="action" value="toggleActive">
                                                <input type="hidden" name="id" value="${c.id}">
                                                <button type="submit"
                                                        class="btn btn-sm ${c.active ? 'btn-success' : 'btn-outline-secondary'}"
                                                        title="Nhấn để bật/tắt hiển thị">
                                                    ${c.active ? 'Đang bật' : 'Đang ẩn'}
                                                </button>
                                            </form>
                                        </td>
                                        <td class="text-end text-nowrap">
                                            <button type="button"
                                                    class="btn btn-sm btn-outline-primary me-1 btn-edit-category"
                                                    data-id="${c.id}"
                                                    data-name="<c:out value='${c.name}' />"
                                                    data-description="<c:out value='${c.description}' />"
                                                    data-order="${c.displayOrder}"
                                                    data-active="${c.active}"
                                                    data-bs-toggle="modal" data-bs-target="#editCategoryModal">
                                                <i class="bi bi-pencil-square"></i> Sửa
                                            </button>

                                            <form action="${pageContext.request.contextPath}/admin/categories" method="post"
                                                  class="d-inline"
                                                  onsubmit="return confirm('Bạn có chắc chắn muốn xóa danh mục này?');">
                                                <input type="hidden" name="action" value="delete">
                                                <input type="hidden" name="id" value="${c.id}">
                                                <button type="submit" class="btn btn-sm btn-outline-danger"
                                                        <c:if test="${itemCount > 0}">disabled title="Danh mục đang có món ăn, không thể xóa"</c:if>>
                                                    <i class="bi bi-trash"></i> Xóa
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

<!-- Modal Thêm danh mục -->
<div class="modal fade" id="createCategoryModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog">
        <form action="${pageContext.request.contextPath}/admin/categories" method="post" class="modal-content">
            <input type="hidden" name="action" value="create">
            <div class="modal-header">
                <h5 class="modal-title fw-bold">Thêm danh mục mới</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <div class="mb-3">
                    <label class="form-label fw-semibold">Tên danh mục <span class="text-danger">*</span></label>
                    <input type="text" name="name" class="form-control" maxlength="100" required>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Mô tả</label>
                    <textarea name="description" class="form-control" rows="2" maxlength="255"></textarea>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Thứ tự hiển thị</label>
                    <input type="number" name="displayOrder" class="form-control" value="0" min="0" required>
                </div>
                <div class="form-check form-switch">
                    <input class="form-check-input" type="checkbox" name="active" value="true" id="createCatActive" checked>
                    <label class="form-check-label" for="createCatActive">Hiển thị danh mục trên thực đơn</label>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Hủy</button>
                <button type="submit" class="btn btn-warning fw-semibold">Lưu danh mục</button>
            </div>
        </form>
    </div>
</div>

<!-- Modal Sửa danh mục -->
<div class="modal fade" id="editCategoryModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog">
        <form action="${pageContext.request.contextPath}/admin/categories" method="post" class="modal-content">
            <input type="hidden" name="action" value="update">
            <input type="hidden" name="id" id="editCatId">
            <div class="modal-header">
                <h5 class="modal-title fw-bold">Sửa danh mục</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <div class="mb-3">
                    <label class="form-label fw-semibold">Tên danh mục <span class="text-danger">*</span></label>
                    <input type="text" name="name" id="editCatName" class="form-control" maxlength="100" required>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Mô tả</label>
                    <textarea name="description" id="editCatDesc" class="form-control" rows="2" maxlength="255"></textarea>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Thứ tự hiển thị</label>
                    <input type="number" name="displayOrder" id="editCatOrder" class="form-control" min="0" required>
                </div>
                <div class="form-check form-switch">
                    <input class="form-check-input" type="checkbox" name="active" value="true" id="editCatActive">
                    <label class="form-check-label" for="editCatActive">Hiển thị danh mục</label>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Hủy</button>
                <button type="submit" class="btn btn-primary fw-semibold">Cập nhật</button>
            </div>
        </form>
    </div>
</div>

<script>
    document.querySelectorAll('.btn-edit-category').forEach(function (btn) {
        btn.addEventListener('click', function () {
            document.getElementById('editCatId').value = btn.dataset.id;
            document.getElementById('editCatName').value = btn.dataset.name || '';
            document.getElementById('editCatDesc').value = btn.dataset.description || '';
            document.getElementById('editCatOrder').value = btn.dataset.order || '0';
            document.getElementById('editCatActive').checked = (btn.dataset.active === 'true');
        });
    });
</script>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
