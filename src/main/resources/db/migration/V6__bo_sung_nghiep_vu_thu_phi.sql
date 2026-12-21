-- V6: Bổ sung nghiệp vụ thu phí (hình thức thanh toán, hủy phiếu có lý do không xóa cứng, đếm số lần in bản sao)
ALTER TABLE lan_nop ADD COLUMN hinh_thuc VARCHAR(20) NOT NULL DEFAULT 'TIEN_MAT';
ALTER TABLE lan_nop ADD COLUMN trang_thai VARCHAR(20) NOT NULL DEFAULT 'HOP_LE';
ALTER TABLE lan_nop ADD COLUMN ly_do_huy VARCHAR(255);
ALTER TABLE lan_nop ADD COLUMN nguoi_huy VARCHAR(50);
ALTER TABLE lan_nop ADD COLUMN thoi_diem_huy DATETIME;
ALTER TABLE lan_nop ADD COLUMN so_lan_in INT NOT NULL DEFAULT 0;

ALTER TABLE dong_gop ADD COLUMN hinh_thuc VARCHAR(20) NOT NULL DEFAULT 'TIEN_MAT';
ALTER TABLE dong_gop ADD COLUMN trang_thai VARCHAR(20) NOT NULL DEFAULT 'HOP_LE';
ALTER TABLE dong_gop ADD COLUMN ly_do_huy VARCHAR(255);
ALTER TABLE dong_gop ADD COLUMN nguoi_huy VARCHAR(50);
ALTER TABLE dong_gop ADD COLUMN thoi_diem_huy DATETIME;
ALTER TABLE dong_gop ADD COLUMN so_lan_in INT NOT NULL DEFAULT 0;

CREATE INDEX ix_lan_nop_tt_thoi_diem ON lan_nop (trang_thai, thoi_diem);
CREATE INDEX ix_dong_gop_tt_thoi_diem ON dong_gop (trang_thai, thoi_diem);
