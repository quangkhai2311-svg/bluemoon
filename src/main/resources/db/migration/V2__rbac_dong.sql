-- Flyway V2: Chuyển RBAC từ enum cố định sang bảng động vai_tro với chuỗi quyền <bang>:<r|w|e>
-- Tương thích cả H2 (MODE=MySQL) và MySQL 8+

CREATE TABLE vai_tro (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ma_vai_tro VARCHAR(40) NOT NULL,
    ten_vai_tro VARCHAR(100) NOT NULL,
    quyen_chuoi VARCHAR(1000) NOT NULL,
    mac_dinh BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_vai_tro_ma UNIQUE (ma_vai_tro)
);

ALTER TABLE tai_khoan MODIFY COLUMN vai_tro VARCHAR(40) NOT NULL;

INSERT INTO vai_tro (ma_vai_tro, ten_vai_tro, quyen_chuoi, mac_dinh) VALUES
('QUAN_TRI', 'Quản trị viên', '*:rwe', TRUE),
('CAN_BO_CU_DAN', 'Cán bộ cư dân', 'can_ho:rw,ho:rw,nhan_khau:rwe,bien_dong:rw,tam_tru_tam_vang:rw', TRUE),
('CAN_BO_THU_PHI', 'Cán bộ thu phí', 'can_ho:r,ho:r,nhan_khau:r,bien_dong:r,tam_tru_tam_vang:r,khoan_thu:rw,dot_dong_gop:rw,ky_thu:rwe,khoan_phai_thu:rw,lan_nop:r,dong_gop:r', TRUE),
('THU_QUY', 'Thủ quỹ', 'can_ho:r,ho:r,nhan_khau:r,bien_dong:r,tam_tru_tam_vang:r,khoan_thu:r,dot_dong_gop:r,ky_thu:r,khoan_phai_thu:rw,lan_nop:rwe,dong_gop:rwe', TRUE),
('CHI_XEM', 'Chỉ xem', 'can_ho:r,ho:r,nhan_khau:r,bien_dong:r,tam_tru_tam_vang:r,khoan_thu:r,dot_dong_gop:r,ky_thu:r,khoan_phai_thu:r,lan_nop:r,dong_gop:r', TRUE);
