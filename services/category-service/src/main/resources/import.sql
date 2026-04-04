-- Bước 1: Xóa trắng dữ liệu và reset identity về 1
-- RESTART IDENTITY là cách an toàn nhất cho cột ID tự tăng trong Postgres
TRUNCATE TABLE category RESTART IDENTITY CASCADE;

-- Bước 2: Chèn dữ liệu (Giữ nguyên các cột của bạn)
INSERT INTO category (id, name, image, salon_id) 
VALUES (1, 'Cắt tóc & Tạo kiểu', 'https://cdn-icons-png.flaticon.com/512/2821/2821012.png', 1);

INSERT INTO category (id, name, image, salon_id) 
VALUES (2, 'Gội đầu & Massage', 'https://cdn-icons-png.flaticon.com/512/2907/2907214.png', 1);

INSERT INTO category (id, name, image, salon_id) 
VALUES (3, 'Uốn & Nhuộm chuyên sâu', 'https://cdn-icons-png.flaticon.com/512/3461/3461474.png', 1);

INSERT INTO category (id, name, image, salon_id) 
VALUES (4, 'Combo Barber Đặc Biệt', 'https://cdn-icons-png.flaticon.com/512/4359/4359140.png', 2);

INSERT INTO category (id, name, image, salon_id) 
VALUES (5, 'Tẩy tóc & Màu thời trang', 'https://cdn-icons-png.flaticon.com/512/2311/2311145.png', 2);

INSERT INTO category (id, name, image, salon_id) 
VALUES (6, 'Cắt tóc cho trẻ em', 'https://cdn-icons-png.flaticon.com/512/1869/1869371.png', 3);

-- Bước 3: Đồng bộ lại Sequence mà không cần biết tên chính xác của nó
-- pg_get_serial_sequence sẽ tự tìm tên sequence gắn với cột 'id' của bảng 'category'
SELECT setval(pg_get_serial_sequence('category', 'id'), (SELECT MAX(id) FROM category));