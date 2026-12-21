-- Phiếu cũ giữ nguyên dữ liệu gốc. Nếu thiếu tên lúc thu, dùng tên hiện tại như trước.
ALTER TABLE lan_nop ADD COLUMN chu_ho_luc_thu VARCHAR(100);
ALTER TABLE lan_nop ADD COLUMN ten_nguoi_thu VARCHAR(100);
ALTER TABLE dong_gop ADD COLUMN chu_ho_luc_thu VARCHAR(100);
ALTER TABLE dong_gop ADD COLUMN ten_nguoi_thu VARCHAR(100);
ALTER TABLE tam_tru_tam_vang ADD COLUMN ngay_dung DATE;
