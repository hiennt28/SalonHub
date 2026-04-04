-- 1. Reset dữ liệu
-- RESTART IDENTITY: Đưa ID tự tăng về 1
-- CASCADE: Tự động xử lý nếu có bảng liên quan
TRUNCATE TABLE service_offering RESTART IDENTITY CASCADE;

-- 2. DỊCH VỤ CHO SALON 1 (30Shine)
-- Lưu ý: Phải khớp category_id với dữ liệu bên Category Service (1, 2)
INSERT INTO service_offering (id, name, description, price, duration, salon_id, category_id, image)
VALUES (1, 'Cắt tóc Standard', 'Cắt tóc nam phong cách hiện đại, bao gồm gội xả', 100000.0, 30, 1, 1, 'https://images.unsplash.com/photo-1585747860715-2ba37e788b70?w=200');

INSERT INTO service_offering (id, name, description, price, duration, salon_id, category_id, image)
VALUES (2, 'Uốn tóc Pre-styling', 'Tạo phồng và nếp tóc chuyên nghiệp', 350000.0, 60, 1, 1, 'https://images.unsplash.com/photo-1621605815971-fbc98d665033?w=200');

INSERT INTO service_offering (id, name, description, price, duration, salon_id, category_id, image)
VALUES (3, 'Gội đầu dưỡng sinh', 'Gội đầu thảo dược và massage cổ vai gáy', 150000.0, 45, 1, 2, 'https://images.unsplash.com/photo-1519415387722-a1c3bbff7160?w=200');

-- 3. DỊCH VỤ CHO SALON 2 (Barber Shop)
-- Khớp category_id = 4
INSERT INTO service_offering (id, name, description, price, duration, salon_id, category_id, image)
VALUES (4, 'Combo Barber Đặc Biệt', 'Combo truyền thống bao gồm cắt và cạo mặt', 120000.0, 40, 2, 4, 'https://images.unsplash.com/photo-1503951914875-452162b0f3f1?w=200');

-- 4. DỊCH VỤ CHO SALON 3 (Liem Barber)
-- Khớp category_id = 6
INSERT INTO service_offering (id, name, description, price, duration, salon_id, category_id, image)
VALUES (5, 'Cắt tóc cho trẻ em', 'Cắt tóc nhẹ nhàng và tạo kiểu cho các bé', 80000.0, 20, 3, 6, 'https://images.unsplash.com/photo-1593351415075-3bac9f45c877?w=200');

-- 5. Cập nhật sequence (PostgreSQL) - GIẢI PHÁP SỬA LỖI CHÍNH
-- pg_get_serial_sequence sẽ tự tìm tên sequence gắn với cột 'id' của bảng 'service_offering'
-- Giúp tránh lỗi khi Hibernate đặt tên sequence là 'service_offering_seq' thay vì 'service_offering_id_seq'
SELECT setval(pg_get_serial_sequence('service_offering', 'id'), (SELECT MAX(id) FROM service_offering));