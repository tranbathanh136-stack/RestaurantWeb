-- ============================================================================
-- DATABASE SCHEMA: RESTAURANT WEB ORDER (DE TAI 23 - JSP/SERVLET MVC)
-- MySQL 8.x | UTF-8 (utf8mb4_unicode_ci) | 10 Tables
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
-- SEED DATA (DU LIEU MAU KHOI TAO)
-- ============================================================================

-- Cau hinh he thong mac dinh
INSERT INTO system_settings (setting_key, setting_value, description) VALUES
('deposit_rate', '30', 'Tỷ lệ đặt cọc mặc định (%) khi đặt bàn có đặt món trước'),
('shipping_fee', '25000', 'Phí giao hàng cố định (VNĐ) cho đơn DELIVERY'),
('free_shipping_threshold', '300000', 'Ngưỡng miễn phí giao hàng (VNĐ)'),
('reservation_duration_minutes', '120', 'Thời lượng giữ bàn mặc định (phút)'),
('bank_name', 'Vietcombank', 'Tên ngân hàng nhận chuyển khoản'),
('bank_account_no', '0123456789', 'Số tài khoản ngân hàng nhà hàng'),
('bank_account_name', 'NHA HANG VIET ORDER', 'Tên chủ tài khoản ngân hàng'),
('bank_qr_image', '/assets/images/default-qr.svg', 'Đường dẫn ảnh mã QR tĩnh chuyển khoản');

-- Tai khoan mau (mat khau mac dinh cho ca 3 tai khoan: 123456 - BCrypt cost 10)
INSERT INTO users (username, password_hash, full_name, email, phone, address, role, is_active) VALUES
('admin', '$2a$10$huXio4it4qLnlzNalLXEvOx9oJJrJytTGcDYsJ.muchH9SW5xwbCS', 'Quản trị viên', 'admin@restaurant.local', '0901000001', '54 Nguyễn Lương Bằng, Đà Nẵng', 'ADMIN', 1),
('staff01', '$2a$10$huXio4it4qLnlzNalLXEvOx9oJJrJytTGcDYsJ.muchH9SW5xwbCS', 'Nguyễn Văn Phục Vụ', 'staff01@restaurant.local', '0901000002', '54 Nguyễn Lương Bằng, Đà Nẵng', 'STAFF', 1),
('user01', '$2a$10$huXio4it4qLnlzNalLXEvOx9oJJrJytTGcDYsJ.muchH9SW5xwbCS', 'Trần Thị Khách Hàng', 'user01@restaurant.local', '0901000003', '123 Lê Duẩn, Đà Nẵng', 'USER', 1);

-- Danh muc mau (gop du 6 danh muc: 5 danh muc cua nhom + Lau & Nuong)
INSERT INTO categories (name, description, display_order, is_active) VALUES
('Món khai vị', 'Kích thích vị giác trước bữa chính như gỏi, salad, súp, chả giò, đồ chiên nhẹ', 1, 1),
('Món chính', 'Phần đậm đà và no nhất của bữa ăn gồm thịt, hải sản, cá, cơm, mì', 2, 1),
('Lẩu & Nướng', 'Các món lẩu và nướng phục vụ theo nhóm', 3, 1),
('Món phụ / Ăn kèm', 'Rau xào, khoai tây chiên/nghiền, cơm trắng, cơm chiên, bánh mì ăn kèm món chính', 4, 1),
('Món tráng miệng', 'Làm dịu vị cuối bữa như bánh ngọt, flan, tàu hũ, rau câu, kem, chè hoặc trái cây tươi', 5, 1),
('Đồ uống', 'Nước ép, trà trái cây, cà phê và thức uống giải khát', 6, 1);

-- Mon an mau (gop bo mon cua nhom + mon mac dinh cua Base)
INSERT INTO menu_items (category_id, name, description, price, image_url, is_available, is_deleted) VALUES
(1, 'Chả giò tôm đất', 'Món cuốn chiên giòn quen thuộc với lớp vỏ giòn rụm bao bọc phần nhân tôm đất đậm đà bên trong', 89000, '/assets/images/default-dish.svg', 1, 0),
(1, 'Gỏi ngó sen tôm thịt', 'Ngó sen giòn kết hợp tôm tươi, thịt ba chỉ và nước mắm chua ngọt', 85000, '/assets/images/default-dish.svg', 1, 0),
(2, 'Cá tầm nướng riềng mẻ', 'Mùi thơm đặc trưng của riềng mẻ, da cá xém cạnh giòn nhẹ, thịt béo ngậy ít xương', 169000, '/assets/images/default-dish.svg', 1, 0),
(2, 'Bò lúc lắc khoai tây', 'Thăn bò mềm xào lửa lớn kèm khoai tây chiên giòn', 165000, '/assets/images/default-dish.svg', 1, 0),
(3, 'Lẩu Thái hải sản (Nhỏ)', 'Nước lẩu chua cay đậm đà kèm tôm, mực, nghêu và rau tươi', 260000, '/assets/images/default-dish.svg', 1, 0),
(4, 'Cơm chiên tỏi', 'Cơm chiên thơm lừng hạt tơi, điểm chút hành lá, hợp ăn kèm các món sốt', 78000, '/assets/images/default-dish.svg', 1, 0),
(5, 'Tàu hũ nóng nước đường gừng', 'Tàu hũ nóng kèm nước đường gừng thơm dịu, ấm bụng và không gây nặng bụng', 20000, '/assets/images/default-dish.svg', 1, 0),
(6, 'Trà tắc', 'Vị chua thanh tự nhiên cân bằng độ ngọt dịu, giải khát nhanh và giúp bữa ăn nhẹ nhàng hơn', 15000, '/assets/images/default-dish.svg', 1, 0),
(6, 'Trà đào cam sả', 'Trà đen ủ lạnh kết hợp đào ngâm, cam vàng và sả thơm', 35000, '/assets/images/default-dish.svg', 1, 0);

-- Ban an mau
INSERT INTO restaurant_tables (table_code, area, capacity, status, is_active) VALUES
('T1-01', 'Tầng 1', 4, 'AVAILABLE', 1),
('T1-02', 'Tầng 1', 4, 'AVAILABLE', 1),
('T1-03', 'Tầng 1', 6, 'AVAILABLE', 1),
('T2-01', 'Tầng 2', 4, 'AVAILABLE', 1),
('T2-02', 'Tầng 2', 8, 'AVAILABLE', 1),
('VIP-01', 'Phòng VIP', 10, 'AVAILABLE', 1),
('SV-01', 'Sân vườn', 6, 'AVAILABLE', 1);
