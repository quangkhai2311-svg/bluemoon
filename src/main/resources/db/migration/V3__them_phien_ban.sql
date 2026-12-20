-- Flyway V3: Bổ sung cột phien_ban (@Version) chống Lost Update cho cả DB mới lẫn DB cũ đã baseline ở V1
-- Tương thích chuẩn SQL trên cả H2 (MODE=MySQL) và MySQL 8+

ALTER TABLE can_ho ADD COLUMN phien_ban BIGINT NOT NULL DEFAULT 0;
ALTER TABLE ho ADD COLUMN phien_ban BIGINT NOT NULL DEFAULT 0;
ALTER TABLE tai_khoan ADD COLUMN phien_ban BIGINT NOT NULL DEFAULT 0;
