-- Flyway V1: Khởi tạo toàn bộ 12 bảng, khóa ngoại, ràng buộc UNIQUE và 15 Composite Index cho BlueMoon
-- Tương thích cả H2 (MODE=MySQL) và MySQL 8+

CREATE TABLE can_ho (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ma_can_ho VARCHAR(20) NOT NULL,
    tang INT,
    dien_tich DECIMAL(8, 2) NOT NULL,
    ghi_chu VARCHAR(255),
    CONSTRAINT uk_can_ho_ma UNIQUE (ma_can_ho)
);

CREATE TABLE ho (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ma_ho VARCHAR(20) NOT NULL,
    can_ho_id BIGINT NOT NULL,
    nguoi_dai_dien VARCHAR(100) NOT NULL,
    so_dien_thoai VARCHAR(20),
    ngay_lap DATE NOT NULL,
    CONSTRAINT uk_ho_ma UNIQUE (ma_ho),
    CONSTRAINT uk_ho_can_ho UNIQUE (can_ho_id),
    CONSTRAINT fk_ho_can_ho FOREIGN KEY (can_ho_id) REFERENCES can_ho (id)
);
CREATE INDEX ix_ho_nguoi_dai_dien ON ho (nguoi_dai_dien);

CREATE TABLE nhan_khau (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ma_nhan_khau VARCHAR(20) NOT NULL,
    ho_ten VARCHAR(100) NOT NULL,
    ngay_sinh DATE NOT NULL,
    gioi_tinh VARCHAR(10),
    so_cccd VARCHAR(20),
    quan_he_chu_ho VARCHAR(50),
    ho_id BIGINT NOT NULL,
    trang_thai VARCHAR(20) NOT NULL,
    CONSTRAINT uk_nhan_khau_ma UNIQUE (ma_nhan_khau),
    CONSTRAINT fk_nhan_khau_ho FOREIGN KEY (ho_id) REFERENCES ho (id)
);
CREATE INDEX ix_nhan_khau_ho_tt ON nhan_khau (ho_id, trang_thai);
CREATE INDEX ix_nhan_khau_tt ON nhan_khau (trang_thai);

CREATE TABLE bien_dong (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nhan_khau_id BIGINT NOT NULL,
    ho_id BIGINT NOT NULL,
    loai VARCHAR(20) NOT NULL,
    ngay_hieu_luc DATE NOT NULL,
    dia_diem VARCHAR(255),
    nguoi_ghi VARCHAR(50) NOT NULL,
    thoi_diem_ghi TIMESTAMP NOT NULL,
    CONSTRAINT fk_bien_dong_nk FOREIGN KEY (nhan_khau_id) REFERENCES nhan_khau (id),
    CONSTRAINT fk_bien_dong_ho FOREIGN KEY (ho_id) REFERENCES ho (id)
);
CREATE INDEX ix_bien_dong_ho_ngay ON bien_dong (ho_id, ngay_hieu_luc, id);
CREATE INDEX ix_bien_dong_nk_ngay ON bien_dong (nhan_khau_id, ngay_hieu_luc, id);

CREATE TABLE tam_tru_tam_vang (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nhan_khau_id BIGINT NOT NULL,
    ho_id BIGINT NOT NULL,
    loai VARCHAR(20) NOT NULL,
    tu_ngay DATE NOT NULL,
    den_ngay DATE NOT NULL,
    dia_diem VARCHAR(255),
    ly_do VARCHAR(255),
    nguoi_ghi VARCHAR(50) NOT NULL,
    thoi_diem_ghi TIMESTAMP NOT NULL,
    CONSTRAINT fk_tam_tru_nk FOREIGN KEY (nhan_khau_id) REFERENCES nhan_khau (id),
    CONSTRAINT fk_tam_tru_ho FOREIGN KEY (ho_id) REFERENCES ho (id)
);
CREATE INDEX ix_tam_tru_nk_ngay ON tam_tru_tam_vang (nhan_khau_id, tu_ngay, den_ngay);
CREATE INDEX ix_tam_tru_ho_ngay ON tam_tru_tam_vang (ho_id, tu_ngay, id);
CREATE INDEX ix_tam_tru_hieu_luc ON tam_tru_tam_vang (tu_ngay, den_ngay);

CREATE TABLE khoan_thu (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ma_khoan_thu VARCHAR(20) NOT NULL,
    ten_khoan_thu VARCHAR(100) NOT NULL,
    loai VARCHAR(20) NOT NULL,
    cach_tinh VARCHAR(20),
    don_gia DECIMAL(15, 2),
    ghi_chu VARCHAR(255),
    nguoi_tao VARCHAR(50) NOT NULL,
    thoi_diem_tao TIMESTAMP NOT NULL,
    CONSTRAINT uk_khoan_thu_ma UNIQUE (ma_khoan_thu)
);

CREATE TABLE dot_dong_gop (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    khoan_thu_id BIGINT NOT NULL,
    ten_dot VARCHAR(100) NOT NULL,
    ngay_bat_dau DATE NOT NULL,
    ngay_ket_thuc DATE NOT NULL,
    nguoi_mo VARCHAR(50) NOT NULL,
    CONSTRAINT fk_dot_khoan_thu FOREIGN KEY (khoan_thu_id) REFERENCES khoan_thu (id)
);
CREATE INDEX ix_dot_ngay ON dot_dong_gop (ngay_bat_dau, ngay_ket_thuc);
CREATE INDEX ix_dot_khoan_thu ON dot_dong_gop (khoan_thu_id, ngay_bat_dau);

CREATE TABLE ky_thu (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    khoan_thu_id BIGINT NOT NULL,
    nam INT NOT NULL,
    thang INT NOT NULL,
    don_gia DECIMAL(15, 2) NOT NULL,
    cach_tinh VARCHAR(20) NOT NULL,
    han_nop DATE,
    nguoi_lap VARCHAR(50) NOT NULL,
    thoi_diem_lap TIMESTAMP NOT NULL,
    CONSTRAINT uk_ky_thu UNIQUE (khoan_thu_id, nam, thang),
    CONSTRAINT fk_ky_thu_khoan_thu FOREIGN KEY (khoan_thu_id) REFERENCES khoan_thu (id)
);
CREATE INDEX ix_ky_thu_nam_thang ON ky_thu (nam, thang, khoan_thu_id);

CREATE TABLE khoan_phai_thu (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ky_thu_id BIGINT NOT NULL,
    ho_id BIGINT NOT NULL,
    dien_tich DECIMAL(8, 2),
    so_phai_thu DECIMAL(15, 0),
    so_da_thu DECIMAL(15, 0) NOT NULL DEFAULT 0,
    trang_thai VARCHAR(20) NOT NULL,
    ly_do VARCHAR(255),
    CONSTRAINT uk_phai_thu_ky_ho UNIQUE (ky_thu_id, ho_id),
    CONSTRAINT fk_phai_thu_ky FOREIGN KEY (ky_thu_id) REFERENCES ky_thu (id),
    CONSTRAINT fk_phai_thu_ho FOREIGN KEY (ho_id) REFERENCES ho (id)
);
CREATE INDEX ix_phai_thu_ho ON khoan_phai_thu (ho_id);
CREATE INDEX ix_phai_thu_ky_tt ON khoan_phai_thu (ky_thu_id, trang_thai, so_da_thu, so_phai_thu);

CREATE TABLE lan_nop (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ma_phien VARCHAR(36) NOT NULL,
    khoan_phai_thu_id BIGINT NOT NULL,
    so_tien DECIMAL(15, 0) NOT NULL,
    nguoi_nop VARCHAR(100),
    nguoi_thu VARCHAR(50) NOT NULL,
    thoi_diem TIMESTAMP NOT NULL,
    ghi_chu VARCHAR(255),
    CONSTRAINT uk_lan_nop_ma_phien UNIQUE (ma_phien),
    CONSTRAINT fk_lan_nop_phai_thu FOREIGN KEY (khoan_phai_thu_id) REFERENCES khoan_phai_thu (id)
);
CREATE INDEX ix_lan_nop_thoi_diem ON lan_nop (thoi_diem);
CREATE INDEX ix_lan_nop_phai_thu ON lan_nop (khoan_phai_thu_id, thoi_diem);

CREATE TABLE dong_gop (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ma_phien VARCHAR(36) NOT NULL,
    dot_dong_gop_id BIGINT NOT NULL,
    ho_id BIGINT NOT NULL,
    so_tien DECIMAL(15, 0) NOT NULL,
    nguoi_dong VARCHAR(100),
    nguoi_thu VARCHAR(50) NOT NULL,
    thoi_diem TIMESTAMP NOT NULL,
    ghi_chu VARCHAR(255),
    CONSTRAINT uk_dong_gop_ma_phien UNIQUE (ma_phien),
    CONSTRAINT fk_dong_gop_dot FOREIGN KEY (dot_dong_gop_id) REFERENCES dot_dong_gop (id),
    CONSTRAINT fk_dong_gop_ho FOREIGN KEY (ho_id) REFERENCES ho (id)
);
CREATE INDEX ix_dong_gop_thoi_diem ON dong_gop (thoi_diem);
CREATE INDEX ix_dong_gop_dot ON dong_gop (dot_dong_gop_id, thoi_diem);
CREATE INDEX ix_dong_gop_ho ON dong_gop (ho_id, thoi_diem);

CREATE TABLE tai_khoan (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ten_dang_nhap VARCHAR(50) NOT NULL,
    mat_khau VARCHAR(100) NOT NULL,
    ho_ten VARCHAR(100) NOT NULL,
    vai_tro VARCHAR(20) NOT NULL,
    hoat_dong BOOLEAN NOT NULL DEFAULT TRUE,
    so_dien_thoai VARCHAR(20),
    CONSTRAINT uk_tai_khoan_ten UNIQUE (ten_dang_nhap)
);
