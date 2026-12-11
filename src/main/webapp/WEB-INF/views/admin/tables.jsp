<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Quản lý Bàn ăn - Quản trị" scope="request" />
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
            <h2 class="h4 fw-bold mb-0"><i class="bi bi-grid-3x3-gap me-2 text-warning"></i>Quản lý Bàn ăn</h2>
            <div class="small text-muted">Thêm bàn (mã bàn không trùng, số chỗ &gt; 0), bật/tắt Bảo trì, chặn xóa khi bàn đang có khách hoặc có lịch đặt đã duyệt.</div>
        </div>
        <button type="button" class="btn btn-warning fw-semibold" data-bs-toggle="modal" data-bs-target="#createTableModal">
            <i class="bi bi-plus-circle me-1"></i>Thêm bàn mới
        </button>
    </div>

    <form action="${pageContext.request.contextPath}/admin/tables" method="get" class="card border-0 shadow-sm mb-3">
        <div class="card-body py-2 d-flex flex-wrap gap-2 align-items-center">
            <select name="area" class="form-select form-select-sm w-auto" onchange="this.form.submit()">
                <option value="">Tất cả khu vực</option>
                <c:forEach var="a" items="${areas}">
                    <option value="<c:out value='${a}' />" ${areaFilter == a ? 'selected' : ''}>
                        <c:out value="${a}" />
                    </option>
                </c:forEach>
            </select>
            <select name="status" class="form-select form-select-sm w-auto" onchange="this.form.submit()">
                <option value="">Tất cả trạng thái</option>
                <option value="AVAILABLE" ${statusFilter == 'AVAILABLE' ? 'selected' : ''}>Bàn trống</option>
                <option value="RESERVED" ${statusFilter == 'RESERVED' ? 'selected' : ''}>Đã đặt trước</option>
                <option value="OCCUPIED" ${statusFilter == 'OCCUPIED' ? 'selected' : ''}>Đang có khách</option>
                <option value="MAINTENANCE" ${statusFilter == 'MAINTENANCE' ? 'selected' : ''}>Đang bảo trì</option>
            </select>
            <c:if test="${not empty areaFilter or not empty statusFilter}">
                <a href="${pageContext.request.contextPath}/admin/tables" class="btn btn-outline-secondary btn-sm">Xóa lọc</a>
            </c:if>
        </div>
    </form>

    <div class="card border-0 shadow-sm">
        <div class="card-body p-0">
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead class="table-light">
                        <tr>
                            <th>Mã bàn</th>
                            <th>Khu vực</th>
                            <th class="text-center">Số chỗ ngồi</th>
                            <th class="text-center">Trạng thái</th>
                            <th>Lịch đặt bàn sắp tới</th>
                            <th class="text-center">Hoạt động</th>
                            <th class="text-end">Thao tác</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:choose>
                            <c:when test="${empty tables}">
                                <tr>
                                    <td colspan="7" class="text-center text-muted py-4">Không tìm thấy bàn nào.</td>
                                </tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="t" items="${tables}">
                                    <c:set var="schedules" value="${tableSchedulesMap[t.id]}" />
                                    <c:set var="badgeClass"
                                           value="${t.status == 'OCCUPIED' ? 'bg-danger' : (t.status == 'MAINTENANCE' ? 'bg-secondary' : (t.status == 'RESERVED' ? 'bg-warning text-dark' : 'bg-success'))}" />
                                    <tr>
                                        <td class="fw-bold"><c:out value="${t.tableCode}" /></td>
                                        <td><c:out value="${t.area}" /></td>
                                        <td class="text-center">${t.capacity} chỗ</td>
                                        <td class="text-center">
                                            <span class="badge ${badgeClass}">
                                                <c:choose>
                                                    <c:when test="${t.status == 'AVAILABLE'}">Bàn trống</c:when>
                                                    <c:when test="${t.status == 'OCCUPIED'}">Đang có khách</c:when>
                                                    <c:when test="${t.status == 'RESERVED'}">Đã đặt trước</c:when>
                                                    <c:when test="${t.status == 'MAINTENANCE'}">Đang bảo trì</c:when>
                                                    <c:otherwise><c:out value="${t.status}" /></c:otherwise>
                                                </c:choose>
                                            </span>
                                        </td>
                                        <td class="small">
                                            <c:choose>
                                                <c:when test="${not empty schedules}">
                                                    <c:forEach var="sr" items="${schedules}" varStatus="st">
                                                        <c:if test="${st.index < 2}">
                                                            <div>
                                                                <span class="badge bg-warning-subtle text-dark border">
                                                                    <fmt:formatDate value="${sr.reservationDate}" pattern="dd/MM" />
                                                                    <fmt:formatDate value="${sr.reservationTime}" pattern="HH:mm" />–<c:out value="${scheduleEndTimeMap[sr.id]}" />
                                                                </span>
                                                                <c:out value="${sr.customerName}" /> (${sr.guestCount} khách)
                                                            </div>
                                                        </c:if>
                                                    </c:forEach>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="text-muted">Chưa có lịch đặt</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="text-center">
                                            <span class="badge ${t.active ? 'bg-success-subtle text-success' : 'bg-secondary-subtle text-secondary'}">
                                                ${t.active ? 'Kích hoạt' : 'Tạm khóa'}
                                            </span>
                                        </td>
                                        <td class="text-end text-nowrap">
                                            <form action="${pageContext.request.contextPath}/admin/tables" method="post" class="d-inline me-1">
                                                <input type="hidden" name="action" value="toggleMaintenance">
                                                <input type="hidden" name="id" value="${t.id}">
                                                <button type="submit"
                                                        class="btn btn-sm ${t.status == 'MAINTENANCE' ? 'btn-success' : 'btn-outline-warning'}"
                                                        <c:if test="${t.status == 'OCCUPIED'}">disabled title="Bàn đang có khách"</c:if>>
                                                    <i class="bi bi-tools me-1"></i>${t.status == 'MAINTENANCE' ? 'Mở lại' : 'Bảo trì'}
                                                </button>
                                            </form>

                                            <button type="button"
                                                    class="btn btn-sm btn-outline-primary me-1 btn-edit-table"
                                                    data-id="${t.id}"
                                                    data-code="<c:out value='${t.tableCode}' />"
                                                    data-area="<c:out value='${t.area}' />"
                                                    data-capacity="${t.capacity}"
                                                    data-active="${t.active}"
                                                    data-bs-toggle="modal" data-bs-target="#editTableModal">
                                                <i class="bi bi-pencil-square"></i> Sửa
                                            </button>

                                            <form action="${pageContext.request.contextPath}/admin/tables" method="post"
                                                  class="d-inline"
                                                  onsubmit="return confirm('Bạn có chắc chắn muốn xóa bàn này?');">
                                                <input type="hidden" name="action" value="delete">
                                                <input type="hidden" name="id" value="${t.id}">
                                                <button type="submit" class="btn btn-sm btn-outline-danger"
                                                        <c:if test="${t.status == 'OCCUPIED'}">disabled title="Bàn đang có khách"</c:if>>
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

<div class="modal fade" id="createTableModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog">
        <form action="${pageContext.request.contextPath}/admin/tables" method="post" class="modal-content">
            <input type="hidden" name="action" value="create">
            <div class="modal-header">
                <h5 class="modal-title fw-bold">Thêm bàn ăn mới</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <div class="mb-3">
                    <label class="form-label fw-semibold">Mã bàn <span class="text-danger">*</span></label>
                    <input type="text" name="tableCode" class="form-control" maxlength="20" placeholder="VD: T1-04, VIP-02" required>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Khu vực <span class="text-danger">*</span></label>
                    <input type="text" name="area" class="form-control" maxlength="50" placeholder="VD: Tầng 1, Phòng VIP, Sân vườn" required>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Số chỗ ngồi <span class="text-danger">*</span></label>
                    <input type="number" name="capacity" class="form-control" min="1" value="4" required>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Hủy</button>
                <button type="submit" class="btn btn-warning fw-semibold">Lưu bàn mới</button>
            </div>
        </form>
    </div>
</div>

<div class="modal fade" id="editTableModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog">
        <form action="${pageContext.request.contextPath}/admin/tables" method="post" class="modal-content">
            <input type="hidden" name="action" value="update">
            <input type="hidden" name="id" id="editTableId">
            <div class="modal-header">
                <h5 class="modal-title fw-bold">Sửa thông tin bàn</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <div class="mb-3">
                    <label class="form-label fw-semibold">Mã bàn <span class="text-danger">*</span></label>
                    <input type="text" name="tableCode" id="editTableCode" class="form-control" maxlength="20" required>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Khu vực <span class="text-danger">*</span></label>
                    <input type="text" name="area" id="editTableArea" class="form-control" maxlength="50" required>
                </div>
                <div class="mb-3">
                    <label class="form-label fw-semibold">Số chỗ ngồi <span class="text-danger">*</span></label>
                    <input type="number" name="capacity" id="editTableCapacity" class="form-control" min="1" required>
                </div>
                <div class="form-check form-switch">
                    <input class="form-check-input" type="checkbox" name="active" value="true" id="editTableActive">
                    <label class="form-check-label" for="editTableActive">Bàn đang hoạt động</label>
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
    document.querySelectorAll('.btn-edit-table').forEach(function (btn) {
        btn.addEventListener('click', function () {
            document.getElementById('editTableId').value = btn.dataset.id;
            document.getElementById('editTableCode').value = btn.dataset.code || '';
            document.getElementById('editTableArea').value = btn.dataset.area || '';
            document.getElementById('editTableCapacity').value = btn.dataset.capacity || '1';
            document.getElementById('editTableActive').checked = (btn.dataset.active === 'true');
        });
    });
</script>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
