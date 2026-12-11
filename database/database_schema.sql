-- ============================================================================
-- DATABASE SCHEMA: RESTAURANT WEB ORDER (DE TAI 23 - JSP/SERVLET MVC)
-- MySQL 8.x / MariaDB 10.4+ | UTF-8 (utf8mb4_unicode_ci) | 10 Tables
-- ============================================================================

CREATE DATABASE IF NOT EXISTS restaurant_web_order
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE restaurant_web_order;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS reservation_items;
DROP TABLE IF EXISTS reservations;
DROP TABLE IF EXISTS restaurant_tables;
DROP TABLE IF EXISTS menu_items;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS system_settings;
SET FOREIGN_KEY_CHECKS = 1;

-- 1. users
CREATE TABLE users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    address VARCHAR(255) NULL,
    role ENUM('USER','STAFF','ADMIN') NOT NULL DEFAULT 'USER',
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. categories
CREATE TABLE categories (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255) NULL,
    display_order INT NOT NULL DEFAULT 0,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. menu_items
CREATE TABLE menu_items (
    id INT AUTO_INCREMENT PRIMARY KEY,
    category_id INT NOT NULL,
    name VARCHAR(150) NOT NULL,
    description TEXT NULL,
    price DECIMAL(12,0) NOT NULL CHECK (price >= 0),
    image_url VARCHAR(255) NULL,
    is_available TINYINT(1) NOT NULL DEFAULT 1,
    is_deleted TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_menu_items_category FOREIGN KEY (category_id) REFERENCES categories(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. restaurant_tables
CREATE TABLE restaurant_tables (
    id INT AUTO_INCREMENT PRIMARY KEY,
    table_code VARCHAR(20) NOT NULL UNIQUE,
    area VARCHAR(50) NOT NULL,
    capacity INT NOT NULL CHECK (capacity > 0),
    status ENUM('AVAILABLE','RESERVED','OCCUPIED','MAINTENANCE') NOT NULL DEFAULT 'AVAILABLE',
    is_active TINYINT(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. reservations
CREATE TABLE reservations (
    id INT AUTO_INCREMENT PRIMARY KEY,
    reservation_code VARCHAR(30) NOT NULL UNIQUE,
    user_id INT NOT NULL,
    table_id INT NULL,
    reservation_date DATE NOT NULL,
    reservation_time TIME NOT NULL,
    duration_minutes INT NOT NULL DEFAULT 120,
    guest_count INT NOT NULL CHECK (guest_count > 0),
    area_preference VARCHAR(50) NULL,
    customer_name VARCHAR(100) NOT NULL,
    customer_phone VARCHAR(20) NOT NULL,
    note TEXT NULL,
    has_preorder TINYINT(1) NOT NULL DEFAULT 0,
    preorder_subtotal DECIMAL(12,0) NOT NULL DEFAULT 0,
    deposit_required DECIMAL(12,0) NOT NULL DEFAULT 0,
    deposit_paid DECIMAL(12,0) NOT NULL DEFAULT 0,
    deposit_status ENUM('NOT_REQUIRED','UNPAID','PAID','REFUNDED','FORFEITED') NOT NULL DEFAULT 'NOT_REQUIRED',
    status ENUM('PENDING','CONFIRMED','CHECKED_IN','COMPLETED','CANCELLED','NO_SHOW') NOT NULL DEFAULT 'PENDING',
    handled_by INT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_reservations_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_reservations_table FOREIGN KEY (table_id) REFERENCES restaurant_tables(id),
    CONSTRAINT fk_reservations_handler FOREIGN KEY (handled_by) REFERENCES users(id),
    INDEX idx_reservations_date_table (reservation_date, table_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. reservation_items
CREATE TABLE reservation_items (
    id INT AUTO_INCREMENT PRIMARY KEY,
    reservation_id INT NOT NULL,
    menu_item_id INT NOT NULL,
    item_name VARCHAR(150) NOT NULL,
    unit_price DECIMAL(12,0) NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    item_note VARCHAR(255) NULL,
    line_total DECIMAL(12,0) NOT NULL,
    CONSTRAINT fk_res_items_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE CASCADE,
    CONSTRAINT fk_res_items_menu FOREIGN KEY (menu_item_id) REFERENCES menu_items(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. orders
CREATE TABLE orders (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_code VARCHAR(30) NOT NULL UNIQUE,
    order_type ENUM('DINE_IN','DELIVERY','TAKEAWAY') NOT NULL,
    user_id INT NULL,
    staff_id INT NULL,
    table_id INT NULL,
    reservation_id INT NULL UNIQUE,
    receiver_name VARCHAR(100) NULL,
    receiver_phone VARCHAR(20) NULL,
    delivery_address VARCHAR(255) NULL,
    pickup_time DATETIME NULL,
    order_note TEXT NULL,
    subtotal DECIMAL(12,0) NOT NULL DEFAULT 0,
    shipping_fee DECIMAL(12,0) NOT NULL DEFAULT 0,
    deposit_deducted DECIMAL(12,0) NOT NULL DEFAULT 0,
    total_amount DECIMAL(12,0) NOT NULL DEFAULT 0,
    status ENUM('OPEN','PENDING','CONFIRMED','PREPARING','READY','DELIVERING','COMPLETED','CANCELLED') NOT NULL,
    payment_status ENUM('UNPAID','PARTIAL','PAID') NOT NULL DEFAULT 'UNPAID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    completed_at DATETIME NULL,
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_orders_staff FOREIGN KEY (staff_id) REFERENCES users(id),
    CONSTRAINT fk_orders_table FOREIGN KEY (table_id) REFERENCES restaurant_tables(id),
    CONSTRAINT fk_orders_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id),
    INDEX idx_orders_type_status (order_type, status),
    INDEX idx_orders_completed_at (completed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. order_items
CREATE TABLE order_items (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    menu_item_id INT NOT NULL,
    item_name VARCHAR(150) NOT NULL,
    unit_price DECIMAL(12,0) NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    item_note VARCHAR(255) NULL,
    item_status ENUM('PENDING','PREPARING','SERVED','CANCELLED') NOT NULL DEFAULT 'PENDING',
    line_total DECIMAL(12,0) NOT NULL,
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_order_items_menu FOREIGN KEY (menu_item_id) REFERENCES menu_items(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. payments
CREATE TABLE payments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    payment_code VARCHAR(30) NOT NULL UNIQUE,
    payment_purpose ENUM('DEPOSIT','ORDER_SETTLEMENT') NOT NULL,
    reservation_id INT NULL,
    order_id INT NULL,
    payment_method ENUM('CASH','COD','BANK_TRANSFER') NOT NULL,
    amount DECIMAL(12,0) NOT NULL CHECK (amount >= 0),
    transfer_reference VARCHAR(100) NULL,
    status ENUM('PENDING','VERIFIED','REJECTED') NOT NULL DEFAULT 'PENDING',
    verified_by INT NULL,
    paid_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    verified_at DATETIME NULL,
    CONSTRAINT fk_payments_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id),
    CONSTRAINT fk_payments_order FOREIGN KEY (order_id) REFERENCES orders(id),
    CONSTRAINT fk_payments_verifier FOREIGN KEY (verified_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. system_settings
CREATE TABLE system_settings (
    setting_key VARCHAR(50) PRIMARY KEY,
    setting_value VARCHAR(255) NOT NULL,
    description VARCHAR(255) NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- SEED DATA PHONG PHU (DU 4 TRANG THAI BAN, 29 MON AN & DO UONG, 6 DAT BAN, 10 DON HANG)
-- ============================================================================

-- 1. Cau hinh he thong mac dinh
INSERT INTO system_settings (setting_key, setting_value, description) VALUES
('deposit_rate', '30', 'Tỷ lệ đặt cọc mặc định (%) khi đặt bàn có đặt món trước'),
('shipping_fee', '25000', 'Phí giao hàng cố định (VNĐ) cho đơn DELIVERY'),
('free_shipping_threshold', '300000', 'Ngưỡng miễn phí giao hàng (VNĐ)'),
('reservation_duration_minutes', '120', 'Thời lượng giữ bàn mặc định (phút)'),
('bank_name', 'Vietcombank', 'Tên ngân hàng nhận chuyển khoản'),
('bank_account_no', '0123456789', 'Số tài khoản ngân hàng nhà hàng'),
('bank_account_name', 'NHA HANG VIET ORDER', 'Tên chủ tài khoản ngân hàng'),
('bank_qr_image', '/assets/images/default-qr.svg', 'Đường dẫn ảnh mã QR tĩnh chuyển khoản');

-- 2. Tai khoan mau (mat khau chung cho tat ca: 123456 - BCrypt cost 10)
INSERT INTO users (id, username, password_hash, full_name, email, phone, address, role, is_active) VALUES
(1, 'admin', '$2a$10$huXio4it4qLnlzNalLXEvOx9oJJrJytTGcDYsJ.muchH9SW5xwbCS', 'Quản trị viên', 'admin@restaurant.local', '0901000001', '54 Nguyễn Lương Bằng, Đà Nẵng', 'ADMIN', 1),
(2, 'staff01', '$2a$10$huXio4it4qLnlzNalLXEvOx9oJJrJytTGcDYsJ.muchH9SW5xwbCS', 'Nguyễn Văn Phục Vụ', 'staff01@restaurant.local', '0901000002', '54 Nguyễn Lương Bằng, Đà Nẵng', 'STAFF', 1),
(3, 'user01', '$2a$10$huXio4it4qLnlzNalLXEvOx9oJJrJytTGcDYsJ.muchH9SW5xwbCS', 'Trần Thị Khách Hàng', 'user01@restaurant.local', '0901000003', '123 Lê Duẩn, Hải Châu, Đà Nẵng', 'USER', 1),
(4, 'user02', '$2a$10$huXio4it4qLnlzNalLXEvOx9oJJrJytTGcDYsJ.muchH9SW5xwbCS', 'Phạm Minh Tuấn', 'user02@restaurant.local', '0905123456', '88 Nguyễn Văn Linh, Đà Nẵng', 'USER', 1),
(5, 'user03', '$2a$10$huXio4it4qLnlzNalLXEvOx9oJJrJytTGcDYsJ.muchH9SW5xwbCS', 'Võ Ngọc Anh', 'user03@restaurant.local', '0914888999', '210 Điện Biên Phủ, Thanh Khê, Đà Nẵng', 'USER', 1),
(6, 'staff02', '$2a$10$huXio4it4qLnlzNalLXEvOx9oJJrJytTGcDYsJ.muchH9SW5xwbCS', 'Lê Thị Thu Ngân', 'staff02@restaurant.local', '0901000006', '54 Nguyễn Lương Bằng, Đà Nẵng', 'STAFF', 1);

-- 3. 6 Danh muc mon an
INSERT INTO categories (id, name, description, display_order, is_active) VALUES
(1, 'Món khai vị', 'Kích thích vị giác trước bữa chính như gỏi, salad, chả giò, đồ chiên nhẹ', 1, 1),
(2, 'Món chính', 'Các món đặc sản chế biến nóng gồm bò, cá, hải sản và thịt nướng', 2, 1),
(3, 'Lẩu & Nướng', 'Các món lẩu hải sản và combo nướng phục vụ theo nhóm bạn, gia đình', 3, 1),
(4, 'Món phụ / Ăn kèm', 'Cơm chiên, rau xào, món ăn kèm làm trọn vẹn bữa ăn chính', 4, 1),
(5, 'Món tráng miệng', 'Làm dịu vị cuối bữa như tàu hũ nóng, bánh flan caramel nhà làm', 5, 1),
(6, 'Đồ uống', 'Trà trái cây, nước ngọt, nước ép, cà phê, bia lạnh và các loại rượu đặc sản giá hợp lý', 6, 1);

-- 4. 29 Mon an & Do uong (KHONG lap card theo size; gop co Vua/Lon tren POS; da dang bia, ruou, nuoc ngot gia on)
INSERT INTO menu_items (id, category_id, name, description, price, image_url, is_available, is_deleted) VALUES
-- Danh muc 1: Mon khai vi (4 mon)
(1,  1, 'Chả giò tôm đất', 'Chả giò chiên giòn rụm nhân tôm đất tươi ngọt ăn kèm rau sống và nước mắm chua ngọt', 89000, '/assets/images/dishes/cha-gio.jpg', 1, 0),
(2,  1, 'Gỏi ngó sen tôm thịt', 'Ngó sen giòn sần sật kết hợp tôm tươi, thịt ba chỉ, đậu phộng rang và nước mắm chua ngọt', 95000, '/assets/images/dishes/goi-ngo-sen.jpg', 1, 0),
(3,  1, 'Khoai tây chiên lắc phô mai', 'Khoai tây chiên vàng giòn lắc bột phô mai béo thơm kèm tương cà và sốt mayonnaise', 55000, '/assets/images/dishes/khoai-tay-chien.jpg', 1, 0),
(4,  1, 'Cánh gà chiên nước mắm', 'Cánh gà chiên vàng áo sốt nước mắm tỏi ớt đậm đà, rắc tỏi phi giòn thơm', 115000, '/assets/images/dishes/canh-ga-chien-mam.jpg', 1, 0),
-- Danh muc 2: Mon chinh (4 mon)
(5,  2, 'Cá tầm nướng riềng mẻ', 'Cá tầm tươi ướp riềng mẻ nướng vàng thơm, da giòn nhẹ, thịt béo ngậy ít xương', 169000, '/assets/images/dishes/ca-tam-nuong.jpg', 1, 0),
(6,  2, 'Bò lúc lắc khoai tây', 'Thăn bò mềm xào lửa lớn cùng ớt chuông, ăn kèm khoai tây chiên giòn và salad xà lách xoong', 185000, '/assets/images/dishes/bo-luc-lac.jpg', 1, 0),
(7,  2, 'Mực ống hấp gừng sả', 'Mực ống tươi rói hấp nóng cùng gừng sợi và hành lá, chấm muối ớt xanh đậm vị', 175000, '/assets/images/dishes/muc-hap-gung.jpg', 1, 0),
(8,  2, 'Sườn nướng mật ong', 'Sườn non ướp mật ong ngũ vị nướng than hồng mềm ngọt, ăn kèm đồ chua và dưa leo', 195000, '/assets/images/dishes/suon-nuong.jpg', 1, 0),
-- Danh muc 3: Lau & Nuong (4 mon - co 1 mon tam het de test trang thai)
(9,  3, 'Lẩu Thái hải sản', 'Nước lẩu chua cay đậm đà kèm tôm sú, mực ống, nghêu, nấm kim châm và rau tươi', 260000, '/assets/images/dishes/lau-thai.jpg', 1, 0),
(10, 3, 'Lẩu gà lá é Đà Lạt', 'Nước dùng ngọt thanh thơm nồng lá é xanh, ớt xiêm xanh, măng tươi và nấm bào ngư', 280000, '/assets/images/dishes/lau-ga-la-e.jpg', 1, 0),
(11, 3, 'Bò Mỹ nướng đá nóng', 'Thăn ngoại bò Mỹ nướng trực tiếp trên phiến đá núi lửa kèm hương thảo và 2 loại sốt chấm', 245000, '/assets/images/dishes/bo-nuong-da.jpg', 1, 0),
(12, 3, 'Sườn nướng nguyên tảng (Tạm hết)', 'Sườn nguyên tảng nướng than hoa đặc biệt (tạm hết nguyên liệu trong ngày)', 380000, '/assets/images/dishes/suon-nuong.jpg', 0, 0),
-- Danh muc 4: Mon phu / An kem (2 mon)
(13, 4, 'Cơm chiên tỏi', 'Cơm chiên hạt tơi vàng ruộm thơm mùi tỏi phi giòn và hành lá xanh', 65000, '/assets/images/dishes/com-chien-toi.jpg', 1, 0),
(14, 4, 'Khoai tây chiên giòn', 'Phần khoai tây chiên giòn rụm dùng kèm các món bò nướng và món chính', 45000, '/assets/images/dishes/khoai-tay-chien.jpg', 1, 0),
-- Danh muc 5: Mon trang mieng (2 mon)
(15, 5, 'Tàu hũ nóng nước đường gừng', 'Tàu hũ non mềm mịn ăn nóng cùng nước đường gừng thơm dịu ấm bụng', 22000, '/assets/images/dishes/tau-hu.jpg', 1, 0),
(16, 5, 'Bánh flan caramel nhà làm', 'Bánh flan trứng sữa béo mịn phủ lớp caramel hổ phách thơm ngọt', 25000, '/assets/images/dishes/banh-flan.jpg', 1, 0),
-- Danh muc 6: Do uong da dang (13 mon: Tra, Nuoc suoi, Nuoc ngot, Nuoc ep, Ca phe, Bia, Ruou - gia 15k -> 195k)
(17, 6, 'Trà tắc mật ong', 'Vị chua thanh tự nhiên của tắc tươi cân bằng mật ong dịu nhẹ, giải khát tức thì', 20000, '/assets/images/dishes/tra-tac.jpg', 1, 0),
(18, 6, 'Trà đào cam sả', 'Trà đen ủ lạnh kết hợp đào miếng giòn, lát cam vàng và sả thơm', 35000, '/assets/images/dishes/tra-dao-cam-sa.jpg', 1, 0),
(19, 6, 'Nước suối Aquafina', 'Nước tinh khiết đóng chai 500ml ướp lạnh phục vụ tại bàn', 15000, '/assets/images/drinks/nuoc-suoi.svg', 1, 0),
(20, 6, 'Coca-Cola (Lon)', 'Nước ngọt có gas Coca-Cola lon 320ml ướp lạnh kèm chanh tươi và đá', 20000, '/assets/images/drinks/coca-cola.svg', 1, 0),
(21, 6, '7Up / Sprite (Lon)', 'Nước ngọt vị chanh tươi mát lon 320ml giúp giải ngấy khi ăn đồ nướng', 20000, '/assets/images/drinks/7up.svg', 1, 0),
(22, 6, 'Nước ép cam tươi', 'Cam sành vắt nguyên chất 100%, không chất bảo quản, giàu vitamin C', 35000, '/assets/images/drinks/nuoc-ep-cam.svg', 1, 0),
(23, 6, 'Cà phê sữa đá', 'Cà phê phin đậm đà pha cùng sữa đặc thơm béo, chuẩn vị truyền thống', 29000, '/assets/images/drinks/ca-phe-sua.svg', 1, 0),
(24, 6, 'Bia Huda (Chai)', 'Bia đặc sản miền Trung vị êm dịu, thơm hoa bia, ướp lạnh chuẩn độ', 22000, '/assets/images/drinks/bia-huda.svg', 1, 0),
(25, 6, 'Bia Tiger Crystal (Lon)', 'Bia Tiger Crystal sảng khoái dễ uống, cực hợp khi dùng kèm hải sản và lẩu nướng', 28000, '/assets/images/drinks/bia-tiger.svg', 1, 0),
(26, 6, 'Bia Heineken Silver (Lon)', 'Bia cao cấp vị nhẹ êm mượt, giữ trọn hương thơm đại mạch đặc trưng', 32000, '/assets/images/drinks/bia-heineken.svg', 1, 0),
(27, 6, 'Rượu Soju Hàn Quốc (Chai 360ml)', 'Rượu Soju truyền thống/vị trái cây ướp lạnh nhẹ êm, hợp món nướng đá', 75000, '/assets/images/drinks/ruou-soju.svg', 1, 0),
(28, 6, 'Rượu táo mèo Tây Bắc (500ml)', 'Rượu ngâm táo mèo rừng hậu ngọt dịu, thơm đặc trưng dùng kèm món nhậu', 120000, '/assets/images/drinks/ruou-tao-meo.svg', 1, 0),
(29, 6, 'Rượu vang đỏ Đà Lạt (Chai 750ml)', 'Rượu vang đỏ vị chát nhẹ cân bằng, thích hợp dùng kèm bò nướng và tiệc gia đình', 195000, '/assets/images/drinks/ruou-vang-do.svg', 1, 0);

-- 5. 16 Ban an chia 4 khu vuc (du 4 trang thai: AVAILABLE, OCCUPIED, RESERVED, MAINTENANCE)
INSERT INTO restaurant_tables (id, table_code, area, capacity, status, is_active) VALUES
(1,  'T1-01',  'Tầng 1',    4,  'OCCUPIED',    1),
(2,  'T1-02',  'Tầng 1',    4,  'AVAILABLE',   1),
(3,  'T1-03',  'Tầng 1',    6,  'OCCUPIED',    1),
(4,  'T1-04',  'Tầng 1',    4,  'AVAILABLE',   1),
(5,  'T1-05',  'Tầng 1',    4,  'MAINTENANCE', 1),
(6,  'T2-01',  'Tầng 2',    4,  'AVAILABLE',   1),
(7,  'T2-02',  'Tầng 2',    8,  'OCCUPIED',    1),
(8,  'T2-03',  'Tầng 2',    6,  'AVAILABLE',   1),
(9,  'T2-04',  'Tầng 2',    6,  'RESERVED',    1),
(10, 'VIP-01', 'Phòng VIP', 10, 'AVAILABLE',   1),
(11, 'VIP-02', 'Phòng VIP', 12, 'AVAILABLE',   1),
(12, 'VIP-03', 'Phòng VIP', 8,  'MAINTENANCE', 1),
(13, 'SV-01',  'Sân vườn',  4,  'AVAILABLE',   1),
(14, 'SV-02',  'Sân vườn',  6,  'AVAILABLE',   1),
(15, 'SV-03',  'Sân vườn',  6,  'AVAILABLE',   1),
(16, 'SV-04',  'Sân vườn',  8,  'AVAILABLE',   1);

-- 6. 6 Phieu dat ban mau (PENDING cho duyet/xac nhan coc, CONFIRMED sap don khach trong 2h, CHECKED_IN, COMPLETED)
INSERT INTO reservations (id, reservation_code, user_id, table_id, reservation_date, reservation_time, duration_minutes, guest_count, area_preference, customer_name, customer_phone, note, has_preorder, preorder_subtotal, deposit_required, deposit_paid, deposit_status, status, handled_by) VALUES
(1, 'RES-20261211-1001', 4, NULL, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '19:00:00', 120, 6, 'Phòng VIP', 'Phạm Minh Tuấn', '0905123456', 'Tiệc sinh nhật, chuẩn bị thêm ghế trẻ em', 1, 459000, 137700, 0, 'UNPAID', 'PENDING', NULL),
(2, 'RES-20261211-1002', 5, NULL, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '18:30:00', 120, 4, 'Sân vườn', 'Võ Ngọc Anh', '0914888999', 'Bàn yên tĩnh gần cây xanh', 0, 0, 0, 0, 'NOT_REQUIRED', 'PENDING', NULL),
(3, 'RES-20261211-1003', 3, 6, CURDATE(), SEC_TO_TIME(MOD(TIME_TO_SEC(CURTIME()) + 2700, 86400)), 120, 4, 'Tầng 2', 'Trần Thị Khách Hàng', '0901000003', 'Lên sẵn món khai vị trước 10 phút', 1, 532000, 159600, 159600, 'PAID', 'CONFIRMED', 2),
(4, 'RES-20261211-1004', 4, 9, CURDATE(), SEC_TO_TIME(MOD(TIME_TO_SEC(CURTIME()) + 4500, 86400)), 120, 6, 'Tầng 2', 'Phạm Minh Tuấn', '0905123456', 'Gần cửa sổ', 0, 0, 0, 0, 'NOT_REQUIRED', 'CONFIRMED', 2),
(5, 'RES-20261211-1005', 3, 3, CURDATE(), CURTIME(), 120, 5, 'Tầng 1', 'Trần Thị Khách Hàng', '0901000003', 'Khách đã đến bàn T1-03', 1, 338000, 101400, 101400, 'PAID', 'CHECKED_IN', 2),
(6, 'RES-20261210-1006', 5, 10, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '19:30:00', 120, 8, 'Phòng VIP', 'Võ Ngọc Anh', '0914888999', 'Tiệc công ty', 1, 640000, 192000, 192000, 'PAID', 'COMPLETED', 2);

INSERT INTO reservation_items (reservation_id, menu_item_id, item_name, unit_price, quantity, item_note, line_total) VALUES
(1, 1,  'Chả giò tôm đất', 89000, 1, '[Size Vừa] Ít dầu', 89000),
(1, 6,  'Bò lúc lắc khoai tây', 185000, 2, '[Size Vừa] Chín vừa', 370000),
(3, 5,  'Cá tầm nướng riềng mẻ', 169000, 2, '[Size Vừa] Kèm nhiều rau sống', 338000),
(3, 1,  'Chả giò tôm đất', 89000, 1, '[Size Vừa]', 89000),
(3, 18, 'Trà đào cam sả', 35000, 3, '[Size Vừa] Ít đường', 105000),
(5, 5,  'Cá tầm nướng riềng mẻ', 169000, 2, '[Size Vừa]', 338000),
(6, 9,  'Lẩu Thái hải sản', 260000, 1, '[Size Lớn] Cay vừa', 260000),
(6, 6,  'Bò lúc lắc khoai tây', 185000, 1, '[Size Vừa]', 185000),
(6, 29, 'Rượu vang đỏ Đà Lạt (Chai 750ml)', 195000, 1, NULL, 195000);

-- 7. 10 Don hang mau (3 DINE_IN dang OPEN, 4 Online dang xu ly, 3 COMPLETED cho Hoa don & Dashboard)
INSERT INTO orders (id, order_code, order_type, user_id, staff_id, table_id, reservation_id, receiver_name, receiver_phone, delivery_address, pickup_time, order_note, subtotal, shipping_fee, deposit_deducted, total_amount, status, payment_status, created_at, completed_at) VALUES
-- 3 don tai ban dang OPEN (khop 3 ban OCCUPIED: T1-01, T1-03, T2-02)
(1, 'ORD-20261211-2001', 'DINE_IN', NULL, 2, 1, NULL, NULL, NULL, NULL, NULL, 'Khách vãng lai bàn T1-01', 433000, 0, 0, 433000, 'OPEN', 'UNPAID', NOW(), NULL),
(2, 'ORD-20261211-2002', 'DINE_IN', 3,    2, 3, 5,    NULL, NULL, NULL, NULL, 'Check-in từ đặt bàn RES-20261211-1005 (đã trừ cọc 101.400đ)', 493000, 0, 101400, 391600, 'OPEN', 'PARTIAL', NOW(), NULL),
(3, 'ORD-20261211-2003', 'DINE_IN', NULL, 6, 7, NULL, NULL, NULL, NULL, NULL, 'Nhóm 8 khách bàn T2-02 (có bia & rượu Soju)', 1228000, 0, 0, 1228000, 'OPEN', 'UNPAID', NOW(), NULL),
-- 4 don Online dang xu ly (DELIVERY & TAKEAWAY)
(4, 'ORD-20261211-2004', 'DELIVERY', 3, NULL, NULL, NULL, 'Trần Thị Khách Hàng', '0901000003', '123 Lê Duẩn, Hải Châu, Đà Nẵng', NULL, 'Gọi trước khi giao 5 phút', 219000, 25000, 0, 244000, 'PENDING', 'UNPAID', NOW(), NULL),
(5, 'ORD-20261211-2005', 'DELIVERY', 3, NULL, NULL, NULL, 'Trần Thị Khách Hàng', '0901000003', '123 Lê Duẩn, Hải Châu, Đà Nẵng', NULL, 'Đơn >= 300k được Freeship', 435000, 0, 0, 435000, 'PENDING', 'UNPAID', NOW(), NULL),
(6, 'ORD-20261211-2006', 'TAKEAWAY', 4, 2,    NULL, NULL, 'Phạm Minh Tuấn', '0905123456', NULL, DATE_ADD(NOW(), INTERVAL 30 MINUTE), 'Đóng hộp riêng nước chấm', 245000, 0, 0, 245000, 'PREPARING', 'PAID', NOW(), NULL),
(7, 'ORD-20261211-2007', 'DELIVERY', 5, 6,    NULL, NULL, 'Võ Ngọc Anh', '0914888999', '210 Điện Biên Phủ, Thanh Khê, Đà Nẵng', NULL, NULL, 315000, 0, 0, 315000, 'DELIVERING', 'UNPAID', NOW(), NULL),
-- 3 don da COMPLETED & PAID (phuc vu xem In hoa don & bieu do Dashboard)
(8,  'ORD-20261210-1901', 'DINE_IN',  5, 2, 10, 6,    NULL, NULL, NULL, NULL, 'Tiệc VIP-01 đã hoàn tất', 832000, 0, 192000, 640000, 'COMPLETED', 'PAID', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 22 HOUR)),
(9,  'ORD-20261210-1902', 'DELIVERY', 3, 2, NULL, NULL, 'Trần Thị Khách Hàng', '0901000003', '123 Lê Duẩn, Hải Châu, Đà Nẵng', NULL, NULL, 280000, 25000, 0, 305000, 'COMPLETED', 'PAID', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 23 HOUR)),
(10, 'ORD-20261209-1801', 'TAKEAWAY', 4, 6, NULL, NULL, 'Phạm Minh Tuấn', '0905123456', NULL, DATE_SUB(NOW(), INTERVAL 2 DAY), NULL, 345000, 0, 0, 345000, 'COMPLETED', 'PAID', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 47 HOUR));

-- 8. Chi tiet mon trong 10 don hang
INSERT INTO order_items (order_id, menu_item_id, item_name, unit_price, quantity, item_note, item_status, line_total) VALUES
-- Don 1 (T1-01 = 433k)
(1, 1,  'Chả giò tôm đất', 89000, 2, '[Size Vừa] Chiên giòn', 'SERVED', 178000),
(1, 6,  'Bò lúc lắc khoai tây', 185000, 1, '[Size Vừa] Ít tiêu', 'PREPARING', 185000),
(1, 18, 'Trà đào cam sả', 35000, 2, '[Size Vừa] Ít đá', 'SERVED', 70000),
-- Don 2 (T1-03 = 493k, tru coc 101.4k -> con 391.6k)
(2, 5,  'Cá tầm nướng riềng mẻ', 169000, 2, 'Món đặt trước', 'SERVED', 338000),
(2, 2,  'Gỏi ngó sen tôm thịt', 95000, 1, '[Size Vừa] Không đậu phộng', 'PREPARING', 95000),
(2, 17, 'Trà tắc mật ong', 20000, 3, '[Size Vừa]', 'PENDING', 60000),
-- Don 3 (T2-02 = 1,228k)
(3, 9,  'Lẩu Thái hải sản', 260000, 2, '[Size Lớn] Cay nhiều', 'SERVED', 520000),
(3, 8,  'Sườn nướng mật ong', 195000, 2, '[Size Lớn]', 'SERVED', 390000),
(3, 25, 'Bia Tiger Crystal (Lon)', 28000, 6, 'Ướp lạnh, kèm đá', 'SERVED', 168000),
(3, 27, 'Rượu Soju Hàn Quốc (Chai 360ml)', 75000, 2, 'Ướp lạnh', 'PREPARING', 150000),
-- Don 4 (DELIVERY < 300k, COD = 219k + 25k ship = 244k)
(4, 1,  'Chả giò tôm đất', 89000, 1, NULL, 'PENDING', 89000),
(4, 13, 'Cơm chiên tỏi', 65000, 2, 'Ít hành', 'PENDING', 130000),
-- Don 5 (DELIVERY >= 300k, Freeship, BANK_TRANSFER = 435k)
(5, 9,  'Lẩu Thái hải sản', 260000, 1, 'Đóng riêng nước lẩu', 'PENDING', 260000),
(5, 7,  'Mực ống hấp gừng sả', 175000, 1, NULL, 'PENDING', 175000),
-- Don 6 (TAKEAWAY, PREPARING = 245k)
(6, 8,  'Sườn nướng mật ong', 195000, 1, NULL, 'PREPARING', 195000),
(6, 16, 'Bánh flan caramel nhà làm', 25000, 2, NULL, 'SERVED', 50000),
-- Don 7 (DELIVERY, DELIVERING = 315k)
(7, 11, 'Bò Mỹ nướng đá nóng', 245000, 1, NULL, 'SERVED', 245000),
(7, 22, 'Nước ép cam tươi', 35000, 2, '[Size Vừa] Ít đường', 'SERVED', 70000),
-- Don 8 (COMPLETED DINE_IN = 832k - 192k coc = 640k)
(8, 9,  'Lẩu Thái hải sản', 260000, 1, '[Size Lớn] Cay vừa', 'SERVED', 260000),
(8, 6,  'Bò lúc lắc khoai tây', 185000, 1, NULL, 'SERVED', 185000),
(8, 29, 'Rượu vang đỏ Đà Lạt (Chai 750ml)', 195000, 1, NULL, 'SERVED', 195000),
(8, 26, 'Bia Heineken Silver (Lon)', 32000, 6, 'Ướp lạnh', 'SERVED', 192000),
-- Don 9 (COMPLETED DELIVERY = 280k + 25k ship = 305k)
(9, 2,  'Gỏi ngó sen tôm thịt', 95000, 1, NULL, 'SERVED', 95000),
(9, 6,  'Bò lúc lắc khoai tây', 185000, 1, NULL, 'SERVED', 185000),
-- Don 10 (COMPLETED TAKEAWAY = 345k)
(10, 1,  'Chả giò tôm đất', 89000, 2, NULL, 'SERVED', 178000),
(10, 13, 'Cơm chiên tỏi', 65000, 1, NULL, 'SERVED', 65000),
(10, 15, 'Tàu hũ nóng nước đường gừng', 22000, 2, NULL, 'SERVED', 44000),
(10, 23, 'Cà phê sữa đá', 29000, 2, '[Size Vừa] Ít ngọt', 'SERVED', 58000);

-- 9. Lich su giao dich thanh toan & dat coc
INSERT INTO payments (payment_code, payment_purpose, reservation_id, order_id, payment_method, amount, transfer_reference, status, verified_by, paid_at, verified_at) VALUES
('PAY-20261211-3001', 'DEPOSIT',          1,    NULL, 'BANK_TRANSFER', 137700, 'VCB20261211C1', 'PENDING',  NULL, NOW(), NULL),
('PAY-20261211-3002', 'DEPOSIT',          3,    NULL, 'BANK_TRANSFER', 159600, 'VCB20261211C3', 'VERIFIED', 2,    NOW(), NOW()),
('PAY-20261211-3003', 'DEPOSIT',          5,    NULL, 'BANK_TRANSFER', 101400, 'VCB20261211C5', 'VERIFIED', 2,    NOW(), NOW()),
('PAY-20261210-3004', 'DEPOSIT',          6,    NULL, 'BANK_TRANSFER', 192000, 'VCB20261210C6', 'VERIFIED', 2,    DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
('PAY-20261211-3005', 'ORDER_SETTLEMENT', NULL, 4,    'COD',           244000, NULL,            'PENDING',  NULL, NOW(), NULL),
('PAY-20261211-3006', 'ORDER_SETTLEMENT', NULL, 5,    'BANK_TRANSFER', 435000, 'VCB20261211O5', 'PENDING',  NULL, NOW(), NULL),
('PAY-20261211-3007', 'ORDER_SETTLEMENT', NULL, 6,    'BANK_TRANSFER', 245000, 'VCB20261211O6', 'VERIFIED', 2,    NOW(), NOW()),
('PAY-20261211-3008', 'ORDER_SETTLEMENT', NULL, 7,    'COD',           315000, NULL,            'PENDING',  NULL, NOW(), NULL),
('PAY-20261210-3009', 'ORDER_SETTLEMENT', NULL, 8,    'CASH',          640000, NULL,            'VERIFIED', 2,    DATE_SUB(NOW(), INTERVAL 22 HOUR), DATE_SUB(NOW(), INTERVAL 22 HOUR)),
('PAY-20261210-3010', 'ORDER_SETTLEMENT', NULL, 9,    'COD',           305000, NULL,            'VERIFIED', 2,    DATE_SUB(NOW(), INTERVAL 23 HOUR), DATE_SUB(NOW(), INTERVAL 23 HOUR)),
('PAY-20261209-3011', 'ORDER_SETTLEMENT', NULL, 10,   'BANK_TRANSFER', 345000, 'VCB20261209O10','VERIFIED', 6,    DATE_SUB(NOW(), INTERVAL 47 HOUR), DATE_SUB(NOW(), INTERVAL 47 HOUR));
