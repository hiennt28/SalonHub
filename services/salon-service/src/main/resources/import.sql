-- 1. XÓA DỮ LIỆU CŨ VÀ RESET TRÌNH TỰ ID (SEQUENCE)
-- RESTART IDENTITY: Đưa bộ đếm ID về lại 1 ngay lập tức
-- CASCADE: Tự động xóa dữ liệu ở các bảng con (như salon_images) liên kết với bảng salon
TRUNCATE TABLE salon RESTART IDENTITY CASCADE;

-- 2. CHÈN DỮ LIỆU VÀO BẢNG SALON
-- Chèn ID cứng để khớp với các service khác (Category, ServiceOffering)
<<<<<<< Updated upstream
INSERT INTO salon (id, name, address, phone_number, email, city, owner_id, open_time, close_time) 
VALUES (1, '30Shine Hà Đông', '123 Quang Trung, Hà Đông', '0912345678', 'hadong@30shine.com', 'Hanoi', 52, '08:00:00', '21:00:00');
=======
INSERT INTO salon (id, name, address, phone_number, email, city, owner_id, open_time, close_time)
VALUES (1, '30Shine Hà Đông', '123 Quang Trung, Hà Đông', '0912345678', 'hadong@30shine.com', 'Hanoi', 1, '08:00:00', '21:00:00');
>>>>>>> Stashed changes

INSERT INTO salon (id, name, address, phone_number, email, city, owner_id, open_time, close_time)
VALUES (2, 'Barber Shop Classic', '456 Lê Lợi, Quận 1', '0988888888', 'classic@gmail.com', 'HCM', 3, '09:00:00', '20:30:00');

INSERT INTO salon (id, name, address, phone_number, email, city, owner_id, open_time, close_time)
VALUES (3, 'Liem Barber Shop', '79 Nguyễn Trãi, Thanh Xuân', '0901234567', 'liem@barber.vn', 'Hanoi', 2, '10:00:00', '19:00:00');

INSERT INTO salon (id, name, address, phone_number, email, city, owner_id, open_time, close_time)
VALUES (4, 'Seoul Hair Salon', '12 Cầu Giấy', '0944556677', 'seoul@hair.com', 'Hanoi', 4, '08:30:00', '22:00:00');

-- 3. CHÈN ẢNH VÀO BẢNG SALON_IMAGES
-- Lưu ý: Tên bảng này phải khớp với @ElementCollection hoặc @OneToMany trong Entity của bạn
INSERT INTO salon_images (salon_id, images) VALUES (1, 'https://images.unsplash.com/photo-1585747860715-2ba37e788b70?w=800');
INSERT INTO salon_images (salon_id, images) VALUES (1, 'https://images.unsplash.com/photo-1503951914875-452162b0f3f1?w=800');
INSERT INTO salon_images (salon_id, images) VALUES (2, 'https://images.unsplash.com/photo-1585747860715-2ba37e788b70?w=800');
INSERT INTO salon_images (salon_id, images) VALUES (3, 'https://images.unsplash.com/photo-1585747860715-2ba37e788b70?w=800');
INSERT INTO salon_images (salon_id, images) VALUES (4, 'https://images.unsplash.com/photo-1521590832167-7bcbfaa6381f?w=800');

-- 4. ĐỒNG BỘ LẠI SEQUENCE (QUAN TRỌNG NHẤT)
-- Lệnh này tự động tìm tên sequence của cột ID trong bảng 'salon'
-- và cập nhật giá trị tiếp theo là MAX(id) + 1.
-- Điều này giúp bạn không bị lỗi "Duplicate Key" khi tạo salon mới từ UI/Postman.
SELECT setval(pg_get_serial_sequence('salon', 'id'), (SELECT MAX(id) FROM salon));
