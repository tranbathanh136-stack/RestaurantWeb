<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Dashboard Thống kê - Quản trị" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />
<jsp:include page="/WEB-INF/views/common/toast.jsp" />

<main class="container-fluid px-3 px-lg-4 my-4">
    <div class="row g-4">
        <div class="col-12 col-lg-3 col-xl-2">
            <jsp:include page="/WEB-INF/views/admin/_sidebar.jsp" />
        </div>
        <div class="col-12 col-lg-9 col-xl-10">

    <div class="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-3">
        <div>
            <h2 class="h4 fw-bold mb-0"><i class="bi bi-bar-chart-line me-2 text-warning"></i>Dashboard Thống kê</h2>
            <div class="small text-muted">Doanh thu tính trên các đơn đã hoàn thành (COMPLETED) &amp; đã thanh toán đủ (PAID).</div>
        </div>

        <form action="${pageContext.request.contextPath}/admin/dashboard" method="get"
              class="d-flex flex-wrap align-items-end gap-2 bg-white p-2 rounded shadow-sm">
            <div>
                <label class="form-label small mb-1 fw-semibold">Từ ngày</label>
                <input type="date" name="fromDate" class="form-control form-control-sm" value="<c:out value='${fromDate}' />" required>
            </div>
            <div>
                <label class="form-label small mb-1 fw-semibold">Đến ngày</label>
                <input type="date" name="toDate" class="form-control form-control-sm" value="<c:out value='${toDate}' />" required>
            </div>
            <div>
                <label class="form-label small mb-1 fw-semibold">Top món</label>
                <select name="topLimit" class="form-select form-select-sm">
                    <option value="5" ${topLimit == 5 ? 'selected' : ''}>Top 5</option>
                    <option value="10" ${topLimit == 10 ? 'selected' : ''}>Top 10</option>
                </select>
            </div>
            <button type="submit" class="btn btn-dark btn-sm">
                <i class="bi bi-funnel me-1"></i>Lọc dữ liệu
            </button>
        </form>
    </div>

    <!-- 4 ô số liệu tổng quan -->
    <div class="row g-3 mb-4">
        <div class="col-12 col-sm-6 col-xl-3">
            <div class="card border-0 shadow-sm h-100 border-start border-4 border-success">
                <div class="card-body">
                    <div class="text-muted small fw-semibold text-uppercase">Tổng doanh thu</div>
                    <div class="fs-4 fw-bold text-success mt-1">
                        <fmt:formatNumber value="${summary.totalRevenue}" type="number" groupingUsed="true" />đ
                    </div>
                    <div class="small text-muted mt-1">Tổng (subtotal + shipping_fee)</div>
                </div>
            </div>
        </div>

        <div class="col-12 col-sm-6 col-xl-3">
            <div class="card border-0 shadow-sm h-100 border-start border-4 border-primary">
                <div class="card-body">
                    <div class="text-muted small fw-semibold text-uppercase">Đơn hoàn thành</div>
                    <div class="fs-4 fw-bold text-primary mt-1">${summary.completedOrders}</div>
                    <div class="small text-muted mt-1">Đơn COMPLETED &amp; PAID</div>
                </div>
            </div>
        </div>

        <div class="col-12 col-sm-6 col-xl-3">
            <div class="card border-0 shadow-sm h-100 border-start border-4 border-warning">
                <div class="card-body">
                    <div class="text-muted small fw-semibold text-uppercase">Tổng lượt đặt bàn</div>
                    <div class="fs-4 fw-bold text-dark mt-1">${summary.totalReservations}</div>
                    <div class="small text-muted mt-1">
                        Check-in: <strong class="text-success">${summary.checkedInReservations}</strong> |
                        Hủy: <strong class="text-danger">${summary.cancelledReservations}</strong>
                    </div>
                </div>
            </div>
        </div>

        <div class="col-12 col-sm-6 col-xl-3">
            <div class="card border-0 shadow-sm h-100 border-start border-4 border-info">
                <div class="card-body">
                    <div class="text-muted small fw-semibold text-uppercase">Giá trị đơn trung bình</div>
                    <div class="fs-4 fw-bold text-info mt-1">
                        <fmt:formatNumber value="${summary.averageOrderValue}" type="number" groupingUsed="true" />đ
                    </div>
                    <div class="small text-muted mt-1">Trung bình mỗi đơn hoàn tất</div>
                </div>
            </div>
        </div>
    </div>

    <!-- Biểu đồ doanh thu theo ngày -->
    <div class="card border-0 shadow-sm mb-4">
        <div class="card-header bg-white py-3 d-flex justify-content-between align-items-center">
            <h5 class="mb-0 fw-bold"><i class="bi bi-graph-up me-2 text-warning"></i>Biểu đồ doanh thu theo ngày</h5>
            <span class="badge bg-light text-dark border">${fromDate} → ${toDate}</span>
        </div>
        <div class="card-body">
            <div style="height: 320px;">
                <canvas id="dailyRevenueChart"></canvas>
            </div>
        </div>
    </div>

    <div class="row g-4">
        <!-- Bảng tỷ trọng 3 kênh -->
        <div class="col-12 col-lg-5">
            <div class="card border-0 shadow-sm h-100">
                <div class="card-header bg-white py-3">
                    <h5 class="mb-0 fw-bold"><i class="bi bi-pie-chart me-2 text-warning"></i>Tỷ trọng 3 kênh bán hàng</h5>
                </div>
                <div class="card-body p-0">
                    <div class="table-responsive">
                        <table class="table table-hover align-middle mb-0">
                            <thead class="table-light">
                                <tr>
                                    <th>Kênh</th>
                                    <th class="text-end">Số đơn</th>
                                    <th class="text-end">Doanh thu</th>
                                    <th style="width: 110px;">Tỷ trọng</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="ch" items="${channels}">
                                    <tr>
                                        <td class="fw-semibold"><c:out value="${ch.label}" /></td>
                                        <td class="text-end">${ch.orderCount}</td>
                                        <td class="text-end">
                                            <fmt:formatNumber value="${ch.revenue}" type="number" groupingUsed="true" />đ
                                        </td>
                                        <td>
                                            <div class="d-flex align-items-center gap-2">
                                                <div class="progress flex-grow-1" style="height: 8px;">
                                                    <div class="progress-bar bg-warning" style="width: ${ch.sharePercent}%"></div>
                                                </div>
                                                <span class="small fw-semibold">${ch.sharePercent}%</span>
                                            </div>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </div>

        <!-- Bảng Top 5 / Top 10 món ăn bán chạy nhất -->
        <div class="col-12 col-lg-7">
            <div class="card border-0 shadow-sm h-100">
                <div class="card-header bg-white py-3 d-flex justify-content-between align-items-center">
                    <h5 class="mb-0 fw-bold">
                        <i class="bi bi-trophy me-2 text-warning"></i>Top ${topLimit} món ăn bán chạy nhất
                    </h5>
                    <div class="btn-group btn-group-sm">
                        <a href="${pageContext.request.contextPath}/admin/dashboard?fromDate=${fromDate}&toDate=${toDate}&topLimit=5"
                           class="btn ${topLimit == 5 ? 'btn-dark' : 'btn-outline-dark'}">Top 5</a>
                        <a href="${pageContext.request.contextPath}/admin/dashboard?fromDate=${fromDate}&toDate=${toDate}&topLimit=10"
                           class="btn ${topLimit == 10 ? 'btn-dark' : 'btn-outline-dark'}">Top 10</a>
                    </div>
                </div>
                <div class="card-body p-0">
                    <div class="table-responsive">
                        <table class="table table-hover align-middle mb-0">
                            <thead class="table-light">
                                <tr>
                                    <th>#</th>
                                    <th>Tên món</th>
                                    <th>Danh mục</th>
                                    <th class="text-end">Số lượng bán</th>
                                    <th class="text-end">Doanh thu</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:choose>
                                    <c:when test="${empty topItems}">
                                        <tr>
                                            <td colspan="5" class="text-center text-muted py-4">
                                                Chưa có dữ liệu món bán chạy trong khoảng thời gian này.
                                            </td>
                                        </tr>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach var="item" items="${topItems}" varStatus="loop">
                                            <tr>
                                                <td class="fw-bold text-muted">${loop.index + 1}</td>
                                                <td class="fw-semibold"><c:out value="${item.itemName}" /></td>
                                                <td><span class="badge bg-light text-dark border"><c:out value="${item.categoryName}" /></span></td>
                                                <td class="text-end fw-bold">${item.totalQuantity}</td>
                                                <td class="text-end text-success fw-semibold">
                                                    <fmt:formatNumber value="${item.totalRevenue}" type="number" groupingUsed="true" />đ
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
        </div>
    </div>
</main>

<script id="daily-revenue-data" type="application/json">${dailyRevenueJson}</script>
<script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.4/dist/chart.umd.min.js"></script>
<script>
    (function () {
        const raw = document.getElementById('daily-revenue-data').textContent || '[]';
        const points = JSON.parse(raw);
        const labels = points.map(p => p.date);
        const revenues = points.map(p => p.revenue);
        const counts = points.map(p => p.orderCount);

        const ctx = document.getElementById('dailyRevenueChart');
        if (!ctx) return;

        new Chart(ctx, {
            type: 'bar',
            data: {
                labels: labels,
                datasets: [{
                    label: 'Doanh thu (VNĐ)',
                    data: revenues,
                    backgroundColor: 'rgba(245, 158, 11, 0.75)',
                    borderColor: 'rgb(217, 119, 6)',
                    borderWidth: 1,
                    borderRadius: 4
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    tooltip: {
                        callbacks: {
                            label: function (context) {
                                const idx = context.dataIndex;
                                const val = Number(context.raw || 0).toLocaleString('vi-VN');
                                return ' Doanh thu: ' + val + 'đ (' + counts[idx] + ' đơn)';
                            }
                        }
                    }
                },
                scales: {
                    y: {
                        beginAtZero: true,
                        ticks: {
                            callback: function (value) {
                                return Number(value).toLocaleString('vi-VN') + 'đ';
                            }
                        }
                    }
                }
            }
        });
    })();
</script>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
