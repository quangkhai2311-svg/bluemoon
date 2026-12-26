package vn.edu.hust.bluemoon.cauhinh.db;

import java.util.Collection;

/** Phần điều tiết deadlock dùng chung giữa các máy chủ. Lỗi mạng không được ném ra ngoài: mất phần này thì từng máy tự lo. */
interface DieuTietCum {

    DieuTietCum MOT_MAY = new DieuTietCum() {
        @Override
        public void bao(Collection<String> dsBang) { }

        @Override
        public DieuTietDeadlock.Luot thuGiu(String bang, String maThe, long daChoMs) {
            return DieuTietDeadlock.KHONG_XEP_HANG;
        }

        @Override
        public void thoiCho(String bang, String maThe) { }
    };

    /** Báo cho các máy khác biết vừa có deadlock trên những bảng này. */
    void bao(Collection<String> dsBang);

    /**
     * Ghi tên vào hàng chung và thử giữ lượt ghi của bảng, không chờ. Trả null khi chưa tới lượt, phải gọi lại đều đặn
     * với cùng thẻ để giữ chỗ.
     *
     * @param daChoMs thời gian đã chờ, cộng phần được tính thêm nhờ điểm ưu tiên; số lớn hơn đi trước
     */
    DieuTietDeadlock.Luot thuGiu(String bang, String maThe, long daChoMs);

    /** Rời hàng chung khi không chờ nữa. */
    void thoiCho(String bang, String maThe);
}
