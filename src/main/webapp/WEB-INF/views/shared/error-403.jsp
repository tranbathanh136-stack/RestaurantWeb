<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="403 - Không có quyền truy cập" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />

<main class="container my-5 text-center">
    <div class="py-5">
        <h1 class="display-3 fw-bold text-danger">403</h1>
        <h2 class="h4 mb-3">Bạn không có quyền truy cập trang này</h2>
        <p class="text-muted mb-4">Vui lòng đăng nhập bằng tài khoản có vai trò phù hợp hoặc quay về trang chủ.</p>
        <a href="${pageContext.request.contextPath}/home" class="btn btn-dark">Quay về Trang chủ</a>
    </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
