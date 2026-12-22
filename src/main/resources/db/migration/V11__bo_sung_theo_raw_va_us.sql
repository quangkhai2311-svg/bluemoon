-- Flyway V11: đơn giá theo tháng, ngừng khoản thu, điều chỉnh số phải thu, sửa nhân khẩu

-- Tháng trước mốc đầu tiên dùng khoan_thu.don_gia, nên khoản thu cũ không cần chuyển dữ liệu.
CREATE TABLE don_gia_khoan_thu (
    khoan_thu_id BIGINT NOT NULL,
    hieu_luc_tu DATE NOT NULL,
    don_gia DECIMAL(15, 2) NOT NULL,
    nguoi_dat VARCHAR(50) NOT NULL,
    thoi_diem_dat TIMESTAMP NOT NULL,
    PRIMARY KEY (khoan_thu_id, hieu_luc_tu),
    CONSTRAINT fk_don_gia_khoan_thu FOREIGN KEY (khoan_thu_id) REFERENCES khoan_thu (id) ON DELETE CASCADE,
    CONSTRAINT ck_don_gia_duong CHECK (don_gia > 0)
);

ALTER TABLE khoan_thu ADD COLUMN ngung_ap_dung BOOLEAN NOT NULL DEFAULT FALSE;

-- so_tinh_ban_dau chỉ có giá trị khi số phải thu đã bị sửa tay
ALTER TABLE khoan_phai_thu ADD COLUMN so_tinh_ban_dau DECIMAL(15, 0);
ALTER TABLE khoan_phai_thu ADD COLUMN ly_do_dieu_chinh VARCHAR(255);

ALTER TABLE nhan_khau ADD COLUMN phien_ban BIGINT NOT NULL DEFAULT 0;
CREATE INDEX ix_nhan_khau_cccd ON nhan_khau (so_cccd);
