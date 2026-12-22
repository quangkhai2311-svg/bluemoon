-- V10: Chủ hộ là một nhân khẩu, hộ đóng được mà vẫn giữ lịch sử và công nợ
ALTER TABLE ho ADD COLUMN chu_ho_id BIGINT;
ALTER TABLE ho ADD COLUMN ngay_dong DATE;

-- Mỗi căn hộ chỉ có một hộ ĐANG Ở. UNIQUE bỏ qua NULL nên hộ đã đóng không chiếm căn nữa.
ALTER TABLE ho ADD COLUMN can_ho_dang_o_id BIGINT;
UPDATE ho SET can_ho_dang_o_id = can_ho_id;
-- Khóa ngoại dùng nhờ chỉ mục của UNIQUE cũ: phải gỡ trước, nếu không H2 giữ lại chỉ mục duy nhất đó.
ALTER TABLE ho DROP CONSTRAINT fk_ho_can_ho;
ALTER TABLE ho DROP CONSTRAINT uk_ho_can_ho;
CREATE INDEX ix_ho_can_ho ON ho (can_ho_id);
ALTER TABLE ho ADD CONSTRAINT fk_ho_can_ho FOREIGN KEY (can_ho_id) REFERENCES can_ho (id);
ALTER TABLE ho ADD CONSTRAINT uk_ho_can_ho_dang_o UNIQUE (can_ho_dang_o_id);
ALTER TABLE ho ADD CONSTRAINT ck_ho_dang_o CHECK (
    (ngay_dong IS NULL AND can_ho_dang_o_id IS NOT NULL AND can_ho_dang_o_id = can_ho_id)
    OR (ngay_dong IS NOT NULL AND can_ho_dang_o_id IS NULL));

-- Dữ liệu cũ: chỉ tự gắn khi chắc chắn, tức đúng một người đang ở vừa ghi là chủ hộ vừa trùng tên người đại diện.
UPDATE ho SET chu_ho_id = (
    SELECT MIN(n.id) FROM nhan_khau n
    WHERE n.ho_id = ho.id AND n.trang_thai = 'DANG_O' AND n.ho_ten = ho.nguoi_dai_dien AND n.quan_he_chu_ho = 'Chủ hộ')
WHERE (SELECT COUNT(*) FROM nhan_khau n
    WHERE n.ho_id = ho.id AND n.trang_thai = 'DANG_O' AND n.ho_ten = ho.nguoi_dai_dien AND n.quan_he_chu_ho = 'Chủ hộ') = 1;
ALTER TABLE ho ADD CONSTRAINT uk_ho_chu_ho UNIQUE (chu_ho_id);
ALTER TABLE ho ADD CONSTRAINT fk_ho_chu_ho FOREIGN KEY (chu_ho_id) REFERENCES nhan_khau (id) ON DELETE SET NULL;
