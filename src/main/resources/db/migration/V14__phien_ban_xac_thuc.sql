-- Token chỉ bị thu hồi khi đổi mật khẩu, khóa/mở hoặc đổi vai trò. Trước đây dùng chung phien_ban nên sửa số điện thoại cũng bị đăng xuất.
ALTER TABLE tai_khoan ADD COLUMN phien_ban_xac_thuc BIGINT NOT NULL DEFAULT 0;
-- Token đã phát trước khi nâng cấp vẫn dùng được.
UPDATE tai_khoan SET phien_ban_xac_thuc = phien_ban;
