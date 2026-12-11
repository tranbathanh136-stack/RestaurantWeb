# RestaurantWebOrder — Website Quản lý Nhà hàng (JSP-Servlet MVC)

Dự án **Đề tài 23: Website Quản lý Nhà hàng theo hướng Web Order**, xây dựng bằng **Java Maven WAR + Apache Tomcat 9 (`javax.servlet`) + JSP/JSTL + MySQL 8.x (JDBC Type 4) + Bootstrap 5 + AJAX**.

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
Mật khẩu các tài khoản mẫu đã được băm bằng `BCrypt` (cost 10) — mật khẩu chung: `123456` (`admin`, `staff01`, `staff02`, `user01`, `user02`, `user03`).

## 4. Ghi chú cập nhật mới từ Phân hệ Người 2 (`feat/orders-pos`)

> **Lưu ý chung cho Người 1 & Người 3:** Cấu trúc **10 bảng MySQL** (tên bảng, cột, kiểu dữ liệu, ENUM, khóa ngoại) **giữ nguyên 100%, KHÔNG thay đổi**. Các file thuộc phân công của Người 1, Người 3 và Base khóa (`util/`, `filter/`, `model/bean/`, `web.xml`) không bị chỉnh sửa.

### 4.1. Dữ liệu mẫu & Hình ảnh mới (cần import lại SQL khi pull về)
- **`database/database_schema.sql`** đã được bổ sung dữ liệu mẫu phong phú để cả nhóm test trực quan hơn:
  - **29 món ăn & đồ uống** (16 món ăn trải đều 5 danh mục + 13 loại đồ uống đa dạng gồm Trà, Nước suối, Nước ngọt, Nước ép, Cà phê, Bia, Rượu giá 15k–195k; có 1 món tạm hết `is_available = 0` để test). Đã gộp gọn các món trùng size để danh sách thực đơn không bị dài.
  - **16 bàn ăn** chia 4 khu vực, đủ 4 trạng thái (`AVAILABLE`, `OCCUPIED`, `RESERVED`, `MAINTENANCE`).
  - **6 phiếu đặt bàn** (`PENDING`, `CONFIRMED` sắp đón khách trong 2h, `CHECKED_IN`, `COMPLETED`), **10 đơn hàng** (`DINE_IN`, `DELIVERY`, `TAKEAWAY`) và **11 giao dịch thanh toán**.
- **Hình ảnh món & đồ uống** đã thêm đầy đủ (không bị lỗi ảnh):
  - `src/main/webapp/assets/images/dishes/` (16 ảnh món ăn `.jpg`).
  - `src/main/webapp/assets/images/drinks/` (11 ảnh minh họa đồ uống/bia/rượu `.svg`).

### 4.2. Tính năng chọn cỡ `Vừa / Lớn` trên POS tại bàn
- Trên màn hình POS tại bàn (`/staff/pos`), mỗi món ăn & đồ uống pha chế (Trà, Nước ép, Cà phê) có sẵn dropdown chọn **`Cỡ: Vừa`** (giá gốc `menu_items.price`) hoặc **`Cỡ: Lớn (+40%, làm tròn 5.000đ)`**; đồ uống đóng lon/chai giữ quy cách chuẩn.
- Server tự tính đơn giá bằng `OrderBO.calculateLargePrice(basePrice)` và lưu snapshot `item_name = "<Tên món> (Cỡ lớn)"`, `unit_price` vào bảng `order_items` — **không cần thêm bảng/cột DB**.
- **Ảnh hưởng tới Người 1 & Người 3:**
  - **Người 3 (Admin & Dashboard):** Không cần sửa gì — chỉ quản lý 1 mức giá gốc `menu_items.price`; báo cáo doanh thu tính theo `orders.total_amount` và `order_items.line_total` sẽ tự động chuẩn xác.
  - **Người 1 (Menu & Giỏ hàng Online):** Không bắt buộc phải sửa (đặt online vẫn dùng giá gốc bình thường). Nếu sau khi xong phần chính muốn đồng bộ thêm chọn cỡ `Vừa / Lớn` ở trang `/menu`, có thể gọi dùng chung hàm `OrderBO.calculateLargePrice(basePrice)`.

### 4.3. Lưu ý phối hợp trạng thái khi ghép luồng
- **Người 1 (`Cart` & `Reservation`):**
  - Giỏ hàng tạm lưu đúng session key `AppConstants.SESSION_CART` (`"cart"`, kiểu `List<CartItem>`) để nối mượt sang `/checkout` của Người 2.
  - Chức năng khách tự hủy đặt bàn chỉ cho phép khi `reservations.status = 'PENDING'` (tránh hủy đè phiếu đã được Staff `CHECKED_IN`).
- **Người 3 (`Admin`):**
  - Xóa món ăn dùng **xóa mềm** (`is_deleted = 1`) để giữ toàn vẹn lịch sử `order_items` và trang In hóa đơn (`/invoice`).
  - Chặn xóa hoặc chuyển `MAINTENANCE` với bàn đang ở trạng thái `OCCUPIED`.
