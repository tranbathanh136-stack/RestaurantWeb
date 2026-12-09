<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="404 - Không tìm thấy trang" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />

<main class="container my-5 text-center">
    <div class="py-5">
        <h1 class="display-3 fw-bold text-warning">404</h1>
        <h2 class="h4 mb-3">Trang bạn tìm kiếm không tồn tại</h2>
        <p class="text-muted mb-4">Đường dẫn có thể đã thay đổi hoặc tài nguyên không còn khả dụng.</p>
        <a href="${pageContext.request.contextPath}/home" class="btn btn-dark">Quay về Trang chủ</a>
    </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
