-- Flyway V5: Nhật ký kiểm toán bất biến (append-only audit log) cho thao tác nhạy cảm
CREATE TABLE nhat_ky_kiem_toan (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    thoi_diem TIMESTAMP NOT NULL,
    nguoi_thuc_hien VARCHAR(50) NOT NULL,
    hanh_dong VARCHAR(40) NOT NULL,
    doi_tuong VARCHAR(100) NOT NULL,
    chi_tiet VARCHAR(255)
);

CREATE INDEX idx_nhat_ky_thoi_diem ON nhat_ky_kiem_toan(thoi_diem);
