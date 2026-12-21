package vn.edu.hust.bluemoon.thuphi.dto;


/**
 * US-013: mã giao dịch in trên giấy xác nhận. NT = nộp phí bắt buộc, DG = đóng góp tự nguyện.
 * Mã suy ra từ khóa chính của giao dịch, không lưu riêng, nên xuất lại bao nhiêu lần cũng cùng một mã (AC2).
 */
public final class MaGiaoDich {

    private MaGiaoDich() {
    }

    public static String nopTien(Long id) {
        return "NT-%06d".formatted(id);
    }

    public static String dongGop(Long id) {
        return "DG-%06d".formatted(id);
    }

    public static String phieuThu(Long id) {
        return "PT-" + id;
    }

    public static String phieuDongGop(Long id) {
        return "DG-" + id;
    }
}
