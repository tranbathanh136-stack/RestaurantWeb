<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="500 - Lỗi hệ thống" scope="request" />
<jsp:include page="/WEB-INF/views/common/header.jsp" />
<jsp:include page="/WEB-INF/views/common/navbar.jsp" />

<main class="container my-5 text-center">
    <div class="py-5">
        <h1 class="display-3 fw-bold text-secondary">500</h1>
        <h2 class="h4 mb-3">Đã xảy ra lỗi trong quá trình xử lý</h2>
        <p class="text-muted mb-4">Vui lòng thử lại sau hoặc liên hệ quản trị viên nếu sự cố vẫn tiếp diễn.</p>
        <a href="${pageContext.request.contextPath}/home" class="btn btn-dark">Quay về Trang chủ</a>
    </div>
</main>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
