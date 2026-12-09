# RestaurantWebOrder — Website Quản lý Nhà hàng (JSP-Servlet MVC)

Dự án **Đề tài 23: Website Quản lý Nhà hàng theo hướng Web Order**, xây dựng bằng **Java Maven WAR + Apache Tomcat 9 (`javax.servlet`) + JSP/JSTL + MySQL 8.x (JDBC Type 4) + Bootstrap 5 + AJAX**.

> Đọc kỹ [AGENT_RULES.md](AGENT_RULES.md) trước khi viết code hoặc sửa đổi cấu trúc dự án.

## 1. Yêu cầu môi trường
- **JDK:** 11 / 17+ (compile release `17`)
- **Apache Maven:** 3.9+
- **Apache Tomcat:** 9.x (`javax.servlet`)
- **MySQL:** 8.x (XAMPP hoặc MySQL Server)
- **IDE:** Eclipse IDE for Enterprise Java / VS Code (Extension Pack for Java + Maven)

## 2. Hướng dẫn setup nhanh cho thành viên nhóm

### Bước 1: Tạo Cơ sở dữ liệu
Import và chạy file `database/database_schema.sql` trên MySQL (phpMyAdmin / MySQL Workbench / CLI).
Script sẽ tự tạo database `restaurant_web_order` (UTF-8 `utf8mb4_unicode_ci`), đủ **10 bảng** và dữ liệu mẫu ban đầu.

### Bước 2: Cấu hình kết nối DB local
1. Copy file `src/main/resources/db.properties.example` thành `src/main/resources/db.properties`.
2. Điền đúng `db.username` và `db.password` MySQL trên máy bạn.
*(Lưu ý: `db.properties` đã nằm trong `.gitignore`, không commit lên GitHub).*

### Bước 3: Build & Kiểm tra biên dịch
```bash
mvn clean package
```
File WAR sau khi build nằm tại `target/RestaurantWeb.war`.

### Bước 4: Chạy trên Apache Tomcat 9
- **Eclipse:** `File → Import → Existing Maven Projects` → chọn thư mục `RestaurantWeb` → `Run As → Run on Server (Tomcat 9)`.
- **Tomcat 9 trực tiếp:** Copy `target/RestaurantWeb.war` vào thư mục `webapps/` của Tomcat 9 (hoặc trỏ `<Context docBase=".../target/RestaurantWeb" reloadable="true" />`), sau đó truy cập `http://localhost:8080/RestaurantWeb/`.

## 3. Tài khoản mẫu (trong `database_schema.sql`)
Mật khẩu các tài khoản mẫu đã được băm bằng `BCrypt` (cost 10) — xem ghi chú trong `database/database_schema.sql`.
