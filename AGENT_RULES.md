# AGENT_RULES.md — QUY LUẬT PHÁT TRIỂN DỰ ÁN RESTAURANT WEB ORDER (PURE JSP-SERVLET MVC)

> **CHỈ THỊ KHỞI ĐỘNG BẮT BUỘC CHO AI AGENT:**
> Tài liệu này là **Nguồn Chân Lý Duy Nhất (Single Source of Truth)** dựa trên SRS v1.0 (Đề tài 23: Website Quản lý Nhà hàng — Web Order).
> 1. Khi mới tiếp nhận tệp này, **TUYỆT ĐỐI KHÔNG TỰ Ý SINH CODE**.
> 2. Chỉ đọc hiểu, tóm tắt ngắn các nguyên tắc bất biến để xác nhận, và chờ người dùng giao **vai trò / giai đoạn / module** cụ thể.
> 3. Không tự ý thay đổi cấu trúc thư mục, tên bảng/cột DB, URL mapping, tên Servlet hay thêm công nghệ ngoài danh sách đã chốt.

---

## 1. MÔI TRƯỜNG & RÀNG BUỘC CÔNG NGHỆ (KHÔNG ĐƯỢC VI PHẠM)

- **Nền tảng:** Java JDK 11/17+ (Maven release `17`) + **Apache Tomcat 9.x** + MySQL 8.x (`mysql-connector-j`, JDBC Type 4) + JSP/JSTL 1.2 + Bootstrap 5 + Vanilla JS (`Fetch API` / `XMLHttpRequest`) + JSON (Gson qua `JsonUtil`).
- **QUY TẮC SỐNG CÒN TOMCAT 9:** Bắt buộc dùng package **`javax.servlet.*`** (`javax.servlet.http.*`, `javax.servlet.annotation.*`). **CẤM TUYỆT ĐỐI** import `jakarta.servlet.*`.
- **Kiến trúc thuần MVC:** **CẤM** dùng Spring Boot, Spring MVC, Hibernate/JPA, Struts, React/Vue/Angular hoặc biến dự án thành SPA tách Frontend/Backend.
- **Mã hóa tiếng Việt:** 100% dùng **UTF-8** (`utf8mb4_unicode_ci` trong MySQL, `EncodingFilter` ép UTF-8 cho mọi Request/Response, mọi file `.jsp` có `pageEncoding="UTF-8"` và `contentType="text/html; charset=UTF-8"`).
- **Giới hạn AJAX & Real-time:**
  - Chỉ dùng AJAX (trả về JSON) cho các endpoint đã đặc tả: `/api/cart` (giỏ hàng tạm), `/api/staff/pos` (thêm/sửa/hủy món POS) và tùy chọn lọc nhanh ở `/menu`.
  - Mọi nghiệp vụ tạo/sửa/xóa khác dùng HTTP Form Submit (POST-Redirect-GET) chuẩn MVC.
  - **KHÔNG** dùng WebSocket/SSE cho theo dõi trạng thái đơn hàng; khách xem trạng thái mới nhất qua tải trang hoặc polling nhẹ.

---

## 2. HỢP ĐỒNG CẤU TRÚC THƯ MỤC & ĐỊNH TUYẾN (LOCKED CONTRACT)

Agent phải đặt file đúng vị trí và đúng tên gói theo chuẩn **Maven WAR** (Mục 8):
- `src/main/java/controller/`: `AuthServlet`, `HomeServlet`, `MenuServlet`, `CartServlet`, `ReservationServlet`, `OrderServlet`, `StaffPosServlet`, `StaffOrderServlet`, `AdminServlet`, `UploadServlet`
- `src/main/java/filter/`: `EncodingFilter`, `AuthRoleFilter`
- `src/main/java/model/bean/`: `User`, `Category`, `MenuItem`, `RestaurantTable`, `Reservation`, `ReservationItem`, `Order`, `OrderItem`, `Payment`, `CartItem`, `SystemSetting`
- `src/main/java/model/dao/`: `UserDAO`, `CategoryDAO`, `MenuItemDAO`, `TableDAO`, `ReservationDAO`, `OrderDAO`, `PaymentDAO`, `SettingDAO`, `DashboardDAO`
- `src/main/java/model/bo/`: `AuthBO`, `ReservationBO`, `OrderBO`, `AdminBO`
- `src/main/java/util/`: `AppConstants`, `DBContext`, `PasswordUtil`, `FileUploadUtil`, `JsonUtil`
- `src/main/resources/`: `db.properties.example`, `app.properties` (`db.properties` bị ignore Git)
- `src/main/webapp/WEB-INF/views/`: `common/`, `auth/`, `customer/`, `staff/`, `admin/`, `shared/` (mọi trang JSP nghiệp vụ bắt buộc nằm dưới `WEB-INF/views/` để chặn truy cập trực tiếp không qua Servlet).
- `src/main/webapp/assets/`: CSS, JS (`app.js`, `pos.js`), Bootstrap 5, `images/`.

### Hợp đồng URL Mapping & Quyền truy cập (`AuthRoleFilter`)
- **Public (Guest+):** `/`, `/home`, `/about`, `/menu`, `/menu/detail`, `/login`, `/register`, `/assets/*`, `/uploads/*`.
- **Guest & User (chặn `STAFF`, `ADMIN`):** `/cart`, `/api/cart` (dùng `HttpSession` lưu `List<CartItem>`).
- **Authenticated (`USER`, `STAFF`, `ADMIN`):** `/logout`, `/profile`.
- **Chỉ `USER`:** `/reservation/*` (`/create`, `/list`, `/deposit`, `/cancel`), `/checkout`, `/orders`, `/orders/detail`, `/orders/cancel`, `/orders/payment`.
- **`USER` (chỉ hóa đơn của mình), `STAFF`, `ADMIN`:** `/invoice` (kiểm tra quyền sở hữu tại Controller/BO).
- **`STAFF` & `ADMIN`:** `/staff/tables`, `/staff/pos`, `/staff/pos/*`, `/api/staff/pos`, `/api/staff/pos/*`, `/staff/reservations`, `/staff/reservations/*`, `/staff/orders`, `/staff/orders/*`.
- **Chỉ `ADMIN`:** `/admin/dashboard`, `/admin/categories`, `/admin/menu`, `/admin/tables`, `/admin/users`, `/admin/settings`.

**Quy tắc xử lý lỗi phân quyền trong `AuthRoleFilter`:**
- Với request trang thường: chưa đăng nhập → lưu `redirectAfterLogin` vào session (KHÔNG xóa giỏ hàng tạm) rồi redirect `/login`; sai quyền → forward `/WEB-INF/views/shared/error-403.jsp` với HTTP `403`.
- Với request AJAX (`/api/*`): **KHÔNG redirect về HTML `/login`**. Trả về HTTP `401` (chưa đăng nhập) hoặc `403` (sai quyền) với `Content-Type: application/json; charset=UTF-8` dạng `{"success":false,"message":"..."}`.

---

## 3. HỢP ĐỒNG CƠ SỞ DỮ LIỆU (10 BẢNG MYSQL 8.X)

Tuyệt đối khớp tên bảng, cột, kiểu dữ liệu (`DECIMAL(12,0)` cho tiền VNĐ) và giá trị `ENUM` trong SRS:
1. `users`: `role` ∈ `('USER','STAFF','ADMIN')`, `is_active` (1/0).
2. `categories`: `display_order`, `is_active`.
3. `menu_items`: `is_available` (1/0), `is_deleted` (0/1 — xóa mềm).
4. `restaurant_tables`: `status` ∈ `('AVAILABLE','RESERVED','OCCUPIED','MAINTENANCE')`, `is_active`.
5. `reservations`: `deposit_status` ∈ `('NOT_REQUIRED','UNPAID','PAID','REFUNDED','FORFEITED')`, `status` ∈ `('PENDING','CONFIRMED','CHECKED_IN','COMPLETED','CANCELLED','NO_SHOW')`, `duration_minutes` (default `120`).
6. `reservation_items`: lưu snapshot `item_name`, `unit_price`, `quantity`, `item_note`, `line_total`.
7. `orders` **(dùng chung 1 bảng cho cả 3 luồng)**: `order_type` ∈ `('DINE_IN','DELIVERY','TAKEAWAY')`, `reservation_id` (`UNIQUE`, nullable), `subtotal`, `shipping_fee`, `deposit_deducted`, `total_amount`, `status` ∈ `('OPEN','PENDING','CONFIRMED','PREPARING','READY','DELIVERING','COMPLETED','CANCELLED')`, `payment_status` ∈ `('UNPAID','PARTIAL','PAID')`.
8. `order_items`: lưu snapshot `item_name`, `unit_price`, `item_note`, `item_status` ∈ `('PENDING','PREPARING','SERVED','CANCELLED')`, `line_total` (`0` nếu `CANCELLED`).
9. `payments`: `payment_purpose` ∈ `('DEPOSIT','ORDER_SETTLEMENT')`, `payment_method` ∈ `('CASH','COD','BANK_TRANSFER')`, `status` ∈ `('PENDING','VERIFIED','REJECTED')`.
10. `system_settings`: khóa chính `setting_key` (`deposit_rate`, `shipping_fee`, `free_shipping_threshold`, `reservation_duration_minutes`, `bank_name`, `bank_account_no`, `bank_account_name`, `bank_qr_image`). Chỉ làm **1 form cập nhật**, không làm CRUD thêm/xóa key.

---

## 4. CÁC QUY TẮC NGHIỆP VỤ BẮT BUỘC (BR-01 ĐẾN BR-08)

Mọi tính toán tiền tệ và kiểm tra điều kiện phải chạy ở **tầng BO (Server-side)**, không tin dữ liệu giá từ trình duyệt:
- **BR-01 (Cọc 30%):** Chỉ bắt buộc cọc khi `has_preorder = 1`. Công thức: `deposit_required = Math.round(preorder_subtotal * deposit_rate / 100.0)`.
- **BR-02 (Trùng lịch bàn 120 phút):** Bàn `T` hợp lệ cho đặt bàn `R` khi `T.capacity >= R.guest_count`, `T.is_active = 1`, `T.status != 'MAINTENANCE'`, và KHÔNG có phiếu `R2` (`status IN ('CONFIRMED','CHECKED_IN')`) trên cùng `table_id`, `reservation_date` thỏa điều kiện giao khoảng thời gian:
  `R2.start < R.end AND R.start < R2.end` (với `end = start + duration_minutes`).
  Lưu ý: duyệt đặt bàn tương lai KHÔNG khóa bàn thành `OCCUPIED` cả ngày.
- **BR-03 (Phí ship):** `DINE_IN` và `TAKEAWAY` luôn có `shipping_fee = 0`. `DELIVERY` có `shipping_fee = 0` nếu `subtotal >= free_shipping_threshold` (mặc định `300000`), ngược lại lấy `shipping_fee` từ `system_settings` (mặc định `25000`).
- **BR-04 (Khấu trừ cọc):** Khi Check-in: `orders.deposit_deducted = reservations.deposit_paid`. Khi tính tổng cần thu (kể cả sau khi thêm/bớt món ở POS): `total_amount = Math.max(0, subtotal + shipping_fee - deposit_deducted)`.
- **BR-05 (Price Snapshot):** Luôn đọc `name` và `price` mới nhất từ `menu_items` trong DB để chép vào `reservation_items` / `order_items`.
- **BR-06 (Soft Delete):** Xóa món ăn chỉ cập nhật `menu_items.is_deleted = 1`. Không xóa vật lý `reservations`, `orders`, `payments`. Admin không được tự khóa hoặc tự hạ quyền chính mình.
- **BR-07 (Hủy đơn/đặt bàn):** User chỉ hủy đơn Online khi `status = 'PENDING'`; hủy đặt bàn khi `status = 'PENDING'` (hoặc trước giờ hẹn hợp lệ theo quy định).
- **BR-08 (Món hết hàng):** Chặn thêm vào giỏ, đặt trước, checkout và POS đối với món có `is_available = 0` hoặc `is_deleted = 1`.
- **Quy tắc giỏ tạm (FR-06):** Cùng `menu_item_id` và cùng `item_note` (đã trim) → cộng dồn `quantity`; khác `item_note` → tách dòng riêng.

---

## 5. KỶ LUẬT CODE MVC, BẢO MẬT & JDBC TRANSACTION

1. **Ranh giới 3 tầng nghiêm ngặt:**
   - **Bean:** Chỉ thuộc tính, Constructor, Getter/Setter. Không chứa SQL, không chứa logic nghiệp vụ.
   - **DAO:** Chỉ chứa SQL dùng **`PreparedStatement` có tham số `?`** (100% chống SQL Injection, cấm nối chuỗi từ input người dùng). Đóng tài nguyên bằng `try-with-resources`.
   - **BO:** Chứa toàn bộ luật nghiệp vụ (`BR-01`..`BR-08`), validation và điều phối Transaction.
   - **Controller (Servlet):** Nhận request, gọi BO, đặt `request.setAttribute(...)` rồi `forward` sang JSP (hoặc `sendRedirect` theo mẫu PRG sau POST, hoặc ghi JSON cho `/api/*`). Không viết SQL trong Servlet.
   - **View (JSP):** Chỉ dùng HTML5 + Bootstrap 5 + JSTL (`<c:forEach>`, `<c:if>`, `<fmt:formatNumber>`) + EL `${...}`. **Cấm viết scriptlet `<% ... %>`**. Mọi dữ liệu do người dùng nhập khi in ra HTML bắt buộc bọc `<c:out value="..." />` để chống XSS.
2. **Chuẩn JDBC Transaction cho nghiệp vụ nhiều bảng (FR-11, FR-12, FR-18):**
   - Các hàm DAO tham gia Transaction phải có phiên bản nhận tham số `Connection conn` từ BO truyền xuống (không tự mở/đóng `conn` bên trong khi đang chạy Transaction).
   - BO quản lý `conn.setAutoCommit(false)` → chạy lần lượt các DAO → `conn.commit()`; gặp lỗi gọi `conn.rollback()` và đóng kết nối trong `finally`.
3. **Bảo mật mật khẩu & Upload:**
   - Băm mật khẩu bằng `PasswordUtil` (`BCrypt` cost `10`). Không trả `password_hash` ra JSP/JSON.
   - Upload ảnh món ăn/QR qua `@MultipartConfig(maxFileSize = 5 * 1024 * 1024)`: kiểm tra whitelist đuôi `.jpg`, `.jpeg`, `.png`, `.webp` và đổi tên file an toàn (UUID) tránh ghi đè / Path Traversal.

---

## 6. QUY TRÌNH LÀM VIỆC & KỶ LUẬT PHÂN VAI CỦA AGENT

1. **Trình tự lập trình từ dưới lên (Bottom-Up):**
   Luôn tuân thủ thứ tự: `database_schema.sql` → `util` & `filter` → `model.bean` → `model.dao` → `model.bo` → `controller` → `WEB-INF/views` & `assets/js`. Không gọi lớp/hàm chưa tồn tại.
2. **Kế hoạch trước khi code (Plan-Before-Edit):**
   Trước khi tạo hoặc sửa từ 2 file trở lên, Agent phải liệt kê danh sách file sẽ tạo/sửa và mục đích từng file để người dùng duyệt.
3. **Cô lập vai trò (Role Isolation — áp dụng khi được giao vai trò về sau):**
   - Khi người dùng chỉ định Agent đóng vai cụ thể (ví dụ: *Architect/DB*, *Model/DAO-BO Developer*, *Controller Developer*, *View/Frontend Developer*, *QA/Reviewer*, hoặc phụ trách riêng *Giai đoạn 1–5* / *1 trong 3 luồng*), Agent **chỉ được phép chỉnh sửa các file thuộc phạm vi vai trò đó**.
   - Nếu phát hiện thiếu hàm/thuộc tính ở tầng của vai trò khác, **không tự ý sửa chéo file ngoài phạm vi** mà phải đề xuất rõ Interface Contract cần bổ sung để người dùng quyết định.
4. **Checklist tự kiểm trước khi bàn giao mỗi tính năng:**
   - Đã kiểm tra không có import `jakarta.servlet`?
   - Đã dùng `PreparedStatement` và `<c:out>` chống SQLi/XSS?
   - Đã cấu hình UTF-8 và bọc Transaction cho thao tác đa bảng?
   - Có bám đúng tên bảng/cột, trạng thái `ENUM`, và URL mapping trong Mục 2–3 không?

---

## 7. ĐÍNH CHÍNH & KHÓA ĐIỂM LỆCH TỪ SRS.MD (ƯU TIÊN CAO NHẤT)

Khi đối chiếu `SRS.md`, nếu có sai khác giữa các mục, Agent bắt buộc áp dụng các quy ước sau:
1. **SQL MySQL 8.x:** Mọi cột `updated_at` phải khai báo `DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP`.
2. **AuthRoleFilter:** Không dùng `/user/*`; chặn chính xác theo Mục 2 (`/profile`, `/reservation/*`, `/checkout`, `/orders/*`, `/invoice`, `/staff/*`, `/api/staff/*`, `/admin/*`), cho Public `/uploads/*`, và chặn `STAFF`/`ADMIN` vào `/cart`, `/api/cart`.
3. **Phân trách nhiệm Staff Servlet:** `StaffOrderServlet` phụ trách toàn bộ `/staff/reservations/*` (kể cả Check-in) và `/staff/orders/*`; sau khi Check-in thành công, chuyển hướng sang `/staff/pos?tableId=...` do `StaffPosServlet` xử lý.
4. **Chuẩn URL Action:** Ưu tiên bảng Mục 5.1 (dùng `/reservation/deposit`, `/orders/payment`, `/api/cart`, `/api/staff/pos` kết hợp tham số `action` hoặc sub-path nhất quán giữa Servlet và JS).
5. **System Settings:** `SettingDAO` dùng `Map<String, String>` cho tầng BO đọc tham số nhanh và dùng lớp `SystemSetting` khi hiển thị bảng cấu hình tại `/admin/settings`.
6. **Doanh thu Dashboard (`FR-25`):** Tính theo `SUM(subtotal + shipping_fee)` của đơn `COMPLETED` & `PAID` (không cộng `total_amount` để tránh thiếu tiền cọc `deposit_deducted`).
7. **Thanh toán Đơn Online (`FR-12`):** Khi tạo đơn Online luôn chèn sẵn 1 dòng `payments` (`ORDER_SETTLEMENT`, `COD`/`BANK_TRANSFER`, `PENDING`) và dùng `POST /orders/payment` để khách gửi `transfer_reference`.

---

## 8. THIẾT LẬP BASE CỐ ĐỊNH (LOCKED BASELINE)

Mọi thành viên (VS Code / Eclipse) và AI Agent phải bám chặt 6 thiết lập đã chốt sau:

1. **Cấu trúc dự án (Dual-IDE Maven WAR):**
   - Dùng chuẩn Maven (`pom.xml`, `src/main/java`, `src/main/resources`, `src/main/webapp`).
   - Compiler: Java 17 release (tương thích JDK 17/25), đóng gói `<packaging>war</packaging>`, chạy trên Apache Tomcat 9.x.
   - Thư viện cố định trong `pom.xml`:
     - `javax.servlet:javax.servlet-api:4.0.1` (`<scope>provided</scope>`)
     - `javax.servlet:jstl:1.2`
     - `com.mysql:mysql-connector-j:8.0.33`
     - `org.mindrot:jbcrypt:0.4`
     - `com.google.code.gson:gson:2.10.1`
   - `.gitignore` bắt buộc chặn: `target/`, `build/`, `.vscode/`, `.settings/`, `.classpath`, `.project`, `*.iml`, `src/main/resources/db.properties`, `ROLE_USER.md`.

2. **Kiểu dữ liệu chuẩn trong toàn bộ `model.bean`:**
   - Tiền VNĐ (`DECIMAL(12,0)`): bắt buộc dùng kiểu nguyên thủy **`long`** (không dùng `int`, `double`, `float`).
   - Ngày giờ: dùng `java.sql.Date`, `java.sql.Time`, `java.sql.Timestamp` (để tương thích trực tiếp cả JDBC lẫn JSTL `<fmt:formatDate>`).

3. **Bảo mật mật khẩu (`PasswordUtil`):**
   - Dùng **`org.mindrot.jbcrypt.BCrypt`** (cost factor `10`).

4. **Cơ chế ảnh Hybrid 2 lớp (`FileUploadUtil` + `UploadServlet`):**
   - Ảnh mẫu (seed/logo/QR mặc định): lưu trong `src/main/webapp/assets/images/` (commit Git), DB lưu `/assets/images/<ten-file>`.
   - Ảnh upload runtime (Admin): lưu tại `${user.home}/restaurant_web_uploads` (cấu hình override trong `app.properties`), bắt buộc kiểm tra đuôi (`.jpg`, `.jpeg`, `.png`, `.webp`), giới hạn `<= 5MB`, đổi tên thành `<uuid>.<ext>`, DB lưu `/uploads/<sub-folder>/<uuid>.<ext>`, trả ảnh qua `UploadServlet` mapping `/uploads/*` (có kiểm tra chống Path Traversal `..`).

5. **Kết nối DB & Cấu hình ngoài code:**
   - Đọc từ `src/main/resources/db.properties` (chỉ commit `db.properties.example` lên Git).
   - Chuỗi JDBC cố định tham số: `?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh&useSSL=false&allowPublicKeyRetrieval=true`.

6. **Thứ tự Filter & Hằng số Session:**
   - Khai báo trong `WEB-INF/web.xml`: `EncodingFilter` chạy trước `AuthRoleFilter` (**KHÔNG gắn `@WebFilter`** trên 2 class Filter để tránh chạy trùng).
   - Mọi key Session dùng hằng số trong `util/AppConstants.java`: `currentUser`, `cart`, `redirectAfterLogin`, `flashSuccess`, `flashError`.
