<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Quản lý Món ăn - Quản trị" scope="request" />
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
            <h2 class="h4 fw-bold mb-0"><i class="bi bi-journal-text me-2 text-warning"></i>Quản lý Món ăn</h2>
            <div class="small text-muted">Upload ảnh món (.jpg/.jpeg/.png/.webp, tối đa 5MB), bật/tắt nhanh Còn món / Tạm hết, xóa mềm giữ lịch sử hóa đơn.</div>
        </div>
        <button type="button" class="btn btn-warning fw-semibold" data-bs-toggle="modal" data-bs-target="#createMenuModal">
            <i class="bi bi-plus-circle me-1"></i>Thêm món mới
        </button>
    </div>

    <form action="${pageContext.request.contextPath}/admin/menu" method="get" class="card border-0 shadow-sm mb-3">
        <div class="card-body py-2 d-flex flex-wrap gap-2 align-items-center">
            <input type="text" name="keyword" class="form-control form-control-sm" style="max-width: 280px;"
                   placeholder="Tìm tên hoặc mô tả món..." value="<c:out value='${keyword}' />">
            <select name="categoryId" class="form-select form-select-sm w-auto" onchange="this.form.submit()">
                <option value="">Tất cả danh mục</option>
                <c:forEach var="cat" items="${categories}">
                    <option value="${cat.id}" ${categoryIdFilter == cat.id ? 'selected' : ''}>
                        <c:out value="${cat.name}" />
                    </option>
                </c:forEach>
            </select>
            <button type="submit" class="btn btn-dark btn-sm"><i class="bi bi-search me-1"></i>Tìm kiếm</button>
            <c:if test="${not empty keyword or not empty categoryIdFilter}">
                <a href="${pageContext.request.contextPath}/admin/menu" class="btn btn-outline-secondary btn-sm">Xóa lọc</a>
            </c:if>
        </div>
    </form>

    <div class="card border-0 shadow-sm">
        <div class="card-body p-0">
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead class="table-light">
                        <tr>
                            <th>Ảnh</th>
                            <th>Tên món</th>
                            <th>Danh mục</th>
                            <th class="text-end">Giá bán</th>
                            <th class="text-center">Trạng thái</th>
                            <th class="text-end">Thao tác</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:choose>
                            <c:when test="${empty menuItems}">
                                <tr>
                                    <td colspan="6" class="text-center text-muted py-4">Không tìm thấy món ăn nào.</td>
                                </tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="m" items="${menuItems}">
                                    <c:set var="imgSrc" value="${not empty m.imageUrl ? m.imageUrl : '/assets/images/default-dish.svg'}" />
                                    <tr>
                                        <td>
                                            <img src="${pageContext.request.contextPath}${imgSrc}"
                                                 alt="<c:out value='${m.name}' />"
                                                 class="rounded border"
                                                 style="width: 60px; height: 48px; object-fit: cover;">
                                        </td>
                                        <td>
                                            <div class="fw-semibold"><c:out value="${m.name}" /></div>
                                            <div class="small text-muted text-truncate" style="max-width: 300px;">
                                                <c:out value="${m.description}" />
                                            </div>
                                        </td>
                                        <td><span class="badge bg-light text-dark border"><c:out value="${m.categoryName}" /></span></td>
                                        <td class="text-end fw-semibold">
                                            <fmt:formatNumber value="${m.price}" type="number" groupingUsed="true" />đ
                                        </td>
                                        <td class="text-center">
                                            <form action="${pageContext.request.contextPath}/admin/menu" method="post" class="d-inline">
                                                <input type="hidden" name="action" value="toggleAvailable">
                                                <input type="hidden" name="id" value="${m.id}">
                                                <button type="submit"
                                                        class="btn btn-sm ${m.available ? 'btn-success' : 'btn-outline-secondary'}">
                                                    ${m.available ? 'Còn món' : 'Tạm hết'}
                                                </button>
                                            </form>
                                        </td>
                                        <td class="text-end text-nowrap">
                                            <button type="button"
                                                    class="btn btn-sm btn-outline-primary me-1 btn-edit-menu"
                                                    data-id="${m.id}"
                                                    data-category-id="${m.categoryId}"
                                                    data-name="<c:out value='${m.name}' />"
                                                    data-description="<c:out value='${m.description}' />"
                                                    data-price="${m.price}"
                                                    data-available="${m.available}"
                                                    data-image="${pageContext.request.contextPath}${imgSrc}"
                                                    data-bs-toggle="modal" data-bs-target="#editMenuModal">
                                                <i class="bi bi-pencil-square"></i> Sửa
                                            </button>

                                            <form action="${pageContext.request.contextPath}/admin/menu" method="post"
                                                  class="d-inline"
                                                  onsubmit="return confirm('Xóa món ăn này? (Hệ thống chỉ ẩn mềm để không ảnh hưởng hóa đơn cũ)');">
                                                <input type="hidden" name="action" value="delete">
                                                <input type="hidden" name="id" value="${m.id}">
                                                <button type="submit" class="btn btn-sm btn-outline-danger">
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

<!-- Modal Thêm món mới -->
<div class="modal fade" id="createMenuModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog">
        <form action="${pageContext.request.contextPath}/admin/menu" method="post" enctype="multipart/form-data" class="modal-content">
            <input type="hidden" name="action" value="create">
            <div class="modal-header">
                <h5 class="modal-title fw-bold">Thêm món ăn mới</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <div class="mb-3">
                    <label class="form-label fw-semibold">Danh mục <span class="text-danger">*</span></label>
                    <select name="categoryId" class="form-select" required>
                        <option value="">-- Chọn danh mục --</option>
                        <c:forEach var="cat" items="${categories}">
                            <option value="${cat.id}"><c:out value="${cat.name}" /></option>
                        </c:forEach>
                    </select>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Tên món <span class="text-danger">*</span></label>
                    <input type="text" name="name" class="form-control" maxlength="150" required>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Giá bán (VNĐ) <span class="text-danger">*</span></label>
                    <input type="number" name="price" class="form-control" min="0" step="1000" required>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Mô tả</label>
                    <textarea name="description" class="form-control" rows="2"></textarea>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Ảnh món ăn (.jpg/.jpeg/.png/.webp, tối đa 5MB)</label>
                    <input type="file" name="imageFile" class="form-control" accept=".jpg,.jpeg,.png,.webp">
                </div>
                <div class="form-check form-switch">
                    <input class="form-check-input" type="checkbox" name="available" value="true" id="createMenuAvailable" checked>
                    <label class="form-check-label" for="createMenuAvailable">Đang còn món</label>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Hủy</button>
                <button type="submit" class="btn btn-warning fw-semibold">Thêm món</button>
            </div>
        </form>
    </div>
</div>

<!-- Modal Sửa món -->
<div class="modal fade" id="editMenuModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog">
        <form action="${pageContext.request.contextPath}/admin/menu" method="post" enctype="multipart/form-data" class="modal-content">
            <input type="hidden" name="action" value="update">
            <input type="hidden" name="id" id="editMenuId">
            <div class="modal-header">
                <h5 class="modal-title fw-bold">Cập nhật món ăn</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <div class="mb-3">
                    <label class="form-label fw-semibold">Danh mục <span class="text-danger">*</span></label>
                    <select name="categoryId" id="editMenuCatId" class="form-select" required>
                        <c:forEach var="cat" items="${categories}">
                            <option value="${cat.id}"><c:out value="${cat.name}" /></option>
                        </c:forEach>
                    </select>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Tên món <span class="text-danger">*</span></label>
                    <input type="text" name="name" id="editMenuName" class="form-control" maxlength="150" required>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Giá bán (VNĐ) <span class="text-danger">*</span></label>
                    <input type="number" name="price" id="editMenuPrice" class="form-control" min="0" step="1000" required>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Mô tả</label>
                    <textarea name="description" id="editMenuDesc" class="form-control" rows="2"></textarea>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Ảnh hiện tại &amp; Thay ảnh mới (bỏ trống nếu giữ nguyên)</label>
                    <div class="d-flex align-items-center gap-3 mb-2">
                        <img id="editMenuPreview" src="" alt="Preview" class="rounded border" style="width: 72px; height: 56px; object-fit: cover;">
                        <input type="file" name="imageFile" class="form-control" accept=".jpg,.jpeg,.png,.webp">
                    </div>
                </div>
                <div class="form-check form-switch">
                    <input class="form-check-input" type="checkbox" name="available" value="true" id="editMenuAvailable">
                    <label class="form-check-label" for="editMenuAvailable">Đang còn món</label>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Hủy</button>
                <button type="submit" class="btn btn-primary fw-semibold">Lưu thay đổi</button>
            </div>
        </form>
    </div>
</div>

<script>
    document.querySelectorAll('.btn-edit-menu').forEach(function (btn) {
        btn.addEventListener('click', function () {
            document.getElementById('editMenuId').value = btn.dataset.id;
            document.getElementById('editMenuCatId').value = btn.dataset.categoryId;
            document.getElementById('editMenuName').value = btn.dataset.name || '';
            document.getElementById('editMenuDesc').value = btn.dataset.description || '';
            document.getElementById('editMenuPrice').value = btn.dataset.price || '0';
            document.getElementById('editMenuAvailable').checked = (btn.dataset.available === 'true');
            document.getElementById('editMenuPreview').src = btn.dataset.image || '';
        });
    });
</script>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
