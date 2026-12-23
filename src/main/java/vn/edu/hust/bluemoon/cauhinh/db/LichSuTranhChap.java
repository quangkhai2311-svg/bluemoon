package vn.edu.hust.bluemoon.cauhinh.db;

/**
 * Một bit cho mỗi lần thử gần nhất đã thành công hoặc gặp tranh chấp CSDL.
 * Chỉ điều tiết lượt vào, không quyết định bỏ khóa bảo vệ dữ liệu.
 */
final class LichSuTranhChap {
    private long loi;
    private int mau;
    private int soDong;
    private boolean nong;

    synchronized void ghi(boolean xungDot, int dong) {
        loi = (loi << 1) | (xungDot ? 1 : 0);
        mau = Math.min(Long.SIZE, mau + 1);
        // Ghi nhớ quy mô động của lần gần nhất (ví dụ số khoản của một kỳ).
        if (dong > 0) soDong = dong;
    }

    synchronized boolean choPhepThemCha() {
        return soDong <= 3;
    }

    synchronized boolean canCho(int coSo, int uuTien) {
        int soLoi = Long.bitCount(loi);
        // Ngưỡng cơ sở 1/8. Ưu tiên và giao dịch nhiều khóa hạ ngưỡng, tối thiểu hai va chạm để bật.
        int heSo = 8;
        if (uuTien > 0) heSo *= 2;
        int gia = Math.max(coSo, soDong);
        if (gia > DbGateway.CO_LO_KHOA) heSo *= 2;
        else if (gia >= 3) heSo += heSo / 2;
        if (nong) {
            if (soLoi * heSo * 2 < mau) nong = false;
        } else if (soLoi >= 2 && soLoi * heSo >= mau) {
            nong = true;
        }
        return nong;
    }
}
