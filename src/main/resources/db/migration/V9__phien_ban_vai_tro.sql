-- Flyway V9: @Version cho vai_tro, để hai quản trị viên cùng sửa một vai trò không ghi đè nhau
ALTER TABLE vai_tro ADD COLUMN phien_ban BIGINT NOT NULL DEFAULT 0;
