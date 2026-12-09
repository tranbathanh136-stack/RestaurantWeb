<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>

<footer class="bg-dark text-light py-4 mt-auto">
    <div class="container d-flex flex-column flex-md-row justify-content-between align-items-center gap-2">
        <div class="small">
            &copy; 2026 <strong>Restaurant Web Order</strong> — Đồ án Công nghệ Web (JSP/Servlet MVC).
        </div>
        <div class="small">
            <a href="${pageContext.request.contextPath}/about" class="text-warning text-decoration-none me-3">Thông tin nhóm thực hiện</a>
            <a href="${pageContext.request.contextPath}/menu" class="text-light text-decoration-none">Thực đơn</a>
        </div>
    </div>
</footer>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/app.js"></script>
</body>
</html>
