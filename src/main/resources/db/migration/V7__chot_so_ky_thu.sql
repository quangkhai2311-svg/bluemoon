-- V7: Chốt sổ kỳ thu (khóa sổ kế toán: sau khi chốt không thể lập lại, ghi thêm, điều chỉnh hay hủy phiếu của kỳ đó)
ALTER TABLE ky_thu ADD COLUMN da_chot BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE ky_thu ADD COLUMN nguoi_chot VARCHAR(50);
ALTER TABLE ky_thu ADD COLUMN thoi_diem_chot DATETIME;
