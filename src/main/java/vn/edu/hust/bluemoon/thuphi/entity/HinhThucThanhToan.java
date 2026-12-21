package vn.edu.hust.bluemoon.thuphi.entity;

/** Hình thức thanh toán khi ghi nhận nộp phí hoặc đóng góp tự nguyện. */
public enum HinhThucThanhToan {
    TIEN_MAT("Tiền mặt"),
    CHUYEN_KHOAN("Chuyển khoản");

    private final String ten;

    HinhThucThanhToan(String ten) {
        this.ten = ten;
    }

    public String getTen() {
        return ten;
    }

    public static HinhThucThanhToan tuChuoi(String s) {
        if (s == null || s.isBlank()) return TIEN_MAT;
        try {
            return HinhThucThanhToan.valueOf(s.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
