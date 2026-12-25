-- Hai người cùng sửa số phải thu hoặc khoản thu: người sau phải biết mình đang xem bản cũ, không được đè lên người trước.
ALTER TABLE khoan_phai_thu ADD COLUMN phien_ban BIGINT NOT NULL DEFAULT 0;
ALTER TABLE khoan_thu ADD COLUMN phien_ban BIGINT NOT NULL DEFAULT 0;
