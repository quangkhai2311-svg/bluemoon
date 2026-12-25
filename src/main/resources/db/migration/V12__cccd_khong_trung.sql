-- Flyway V12: mỗi số CCCD chỉ thuộc một nhân khẩu. Trước đây chỉ kiểm tra trong ứng dụng nên hai người thêm cùng lúc lọt cả hai.
-- Dữ liệu trùng sẵn được ChuyenCsdlCu báo trước khi chạy tới đây. Số để trống thì coi như chưa có.
UPDATE nhan_khau SET so_cccd = NULL WHERE TRIM(so_cccd) = '';
ALTER TABLE nhan_khau ADD CONSTRAINT uk_nhan_khau_cccd UNIQUE (so_cccd);
-- Chỉ mục thường thừa vì UNIQUE đã có chỉ mục riêng.
ALTER TABLE nhan_khau DROP INDEX ix_nhan_khau_cccd;
