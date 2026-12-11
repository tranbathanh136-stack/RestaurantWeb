<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<aside class="card shadow-sm border-0 sticky-lg-top" style="top: 76px;">
    <div class="card-header bg-dark text-white fw-bold py-3">
        <i class="bi bi-shield-lock me-2 text-warning"></i>Quản trị
    </div>
    <div class="card-body p-2">
        <ul class="nav nav-pills flex-column gap-1">
            <li class="nav-item">
                <a class="nav-link ${activeAdminMenu == 'dashboard' ? 'active bg-warning text-dark fw-semibold' : 'text-dark'}"
                   href="${pageContext.request.contextPath}/admin/dashboard">
                    <i class="bi bi-speedometer2 me-2"></i>Dashboard
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${activeAdminMenu == 'audit' ? 'active bg-warning text-dark fw-semibold' : 'text-dark'}"
                   href="${pageContext.request.contextPath}/admin/audit">
                    <i class="bi bi-shield-check me-2"></i>Đối soát &amp; Truy vết
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${activeAdminMenu == 'categories' ? 'active bg-warning text-dark fw-semibold' : 'text-dark'}"
                   href="${pageContext.request.contextPath}/admin/categories">
                    <i class="bi bi-tags me-2"></i>Danh mục món
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${activeAdminMenu == 'menu' ? 'active bg-warning text-dark fw-semibold' : 'text-dark'}"
                   href="${pageContext.request.contextPath}/admin/menu">
                    <i class="bi bi-journal-text me-2"></i>Món ăn
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${activeAdminMenu == 'tables' ? 'active bg-warning text-dark fw-semibold' : 'text-dark'}"
                   href="${pageContext.request.contextPath}/admin/tables">
                    <i class="bi bi-grid-3x3-gap me-2"></i>Bàn ăn
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${activeAdminMenu == 'users' ? 'active bg-warning text-dark fw-semibold' : 'text-dark'}"
                   href="${pageContext.request.contextPath}/admin/users">
                    <i class="bi bi-people me-2"></i>Tài khoản
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${activeAdminMenu == 'settings' ? 'active bg-warning text-dark fw-semibold' : 'text-dark'}"
                   href="${pageContext.request.contextPath}/admin/settings">
                    <i class="bi bi-gear me-2"></i>Cấu hình hệ thống
                </a>
            </li>
        </ul>
    </div>
</aside>
