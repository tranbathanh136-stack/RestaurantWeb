<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container my-5">
    <div class="row g-4 mb-5 align-items-center">
        <div class="col-lg-7">
            <span class="badge bg-warning text-dark mb-2">Đề tài 23 — Công nghệ Web JSP/Servlet MVC</span>
            <h1 class="h2 fw-bold mb-3">Giới thiệu Hệ thống Quản lý Nhà hàng & Web Order</h1>
            <p class="text-muted">
                Website được xây dựng theo kiến trúc thuần <strong>JSP – Servlet – MVC</strong> kết hợp cơ sở dữ liệu
                <strong>MySQL 8.x (JDBC Type 4)</strong> và <strong>AJAX</strong>, đáp ứng đầy đủ các thao tác phân quyền
                (<code>Guest</code>, <code>User</code>, <code>Staff</code>, <code>Admin</code>) cùng 3 luồng đặt món thực tế:
                Đặt bàn trước (kèm đặt cọc 30%), Đặt món tại bàn (Dine-in POS) và Đặt giao hàng / mang về.
            </p>
        </div>
        <div class="col-lg-5">
            <div class="card border-0 shadow-sm bg-dark text-light">
                <div class="card-body p-4">
                    <h2 class="h5 fw-bold text-warning mb-3">
                        <i class="bi bi-geo-alt me-2"></i>Thông tin nhà hàng mẫu
                    </h2>
                    <div class="small d-grid gap-2">
                        <div><strong>Tên nhà hàng:</strong> Nhà hàng Việt Order</div>
                        <div><strong>Địa chỉ:</strong> 54 Nguyễn Lương Bằng, Liên Chiểu, Đà Nẵng</div>
                        <div><strong>Giờ mở cửa:</strong> 09:00 – 22:30 hằng ngày</div>
                        <div><strong>Hotline:</strong> 0901 000 001</div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <section class="card border-0 shadow-sm">
        <div class="card-header bg-white py-3">
            <h2 class="h5 fw-bold mb-0">
                <i class="bi bi-people-fill text-warning me-2"></i>Thông tin nhóm thực hiện đề tài
            </h2>
        </div>
        <div class="card-body p-0">
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead class="table-light">
                        <tr>
                            <th>#</th>
                            <th>Họ và tên</th>
                            <th>Lớp</th>
                            <th>Vai trò</th>
                            <th>Công việc đóng góp</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr>
                            <td>1</td>
                            <td class="fw-semibold">Thi Nguyễn Thanh Trúc</td>
                            <td>23T_Nhat1</td>
                            <td>Thành viên</td>
                            <td>Phụ trách Phân hệ Khách hàng, Xác thực, Thực đơn, Giỏ hàng & Đặt bàn</td>
                        </tr>
                        <tr>
                            <td>2</td>
                            <td class="fw-semibold">Trần Bá Thanh</td>
                            <td>24T_Nhat1</td>
                            <td>Nhóm trưởng</td>
                            <td>Phụ trách Phân hệ Đơn hàng Online, POS Tại bàn & Hóa đơn</td>
                        </tr>
                        <tr>
                            <td>3</td>
                            <td class="fw-semibold">Đặng Tiến Thịnh</td>
                            <td>24T_Nhat1</td>
                            <td>Thành viên</td>
                            <td>Phụ trách Phân hệ Quản trị Admin, CRUD Danh mục/Món/Bàn/User & Dashboard</td>
                        </tr>
                    </tbody>
                </table>
            </div>
        </div>
    </section>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
