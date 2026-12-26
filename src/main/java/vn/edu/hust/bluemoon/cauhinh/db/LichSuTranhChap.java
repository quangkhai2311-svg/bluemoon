package vn.edu.hust.bluemoon.cauhinh.db;

/**
 * Một bit cho mỗi lần thử gần nhất đã thành công hoặc gặp tranh chấp CSDL.
 * Chỉ điều tiết lượt vào, không quyết định bỏ khóa bảo vệ dữ liệu.
 */
final class LichSuTranhChap {
    private long bitLoi;
    private int soLanThu;
    private int soDongGanNhat;
    private boolean dangTranhChap;

    synchronized void ghi(boolean xungDot, int soDongVuaKhoa) {
        bitLoi = (bitLoi << 1) | (xungDot ? 1 : 0);
        soLanThu = Math.min(Long.SIZE, soLanThu + 1);
        // Ghi nhớ quy mô động của lần gần nhất (ví dụ số khoản của một kỳ).
        if (soDongVuaKhoa > 0) soDongGanNhat = soDongVuaKhoa;
    }

    synchronized boolean choPhepThemCha() {
        return soDongGanNhat <= 3;
    }

    synchronized boolean canCho(int coSo, int uuTien) {
        int soLoi = Long.bitCount(bitLoi);
        // Ngưỡng cơ sở 1/8. Ưu tiên và giao dịch nhiều khóa hạ ngưỡng, tối thiểu hai va chạm để bật.
        int heSo = 8;
        if (uuTien > 0) heSo *= 2;
        int quyMo = Math.max(coSo, soDongGanNhat);
        if (quyMo > KhoaDong.CO_LO_KHOA) heSo *= 2;
        else if (quyMo >= 3) heSo += heSo / 2;
        if (dangTranhChap) {
            if (soLoi * heSo * 2 < soLanThu) dangTranhChap = false;
        } else if (soLoi >= 2 && soLoi * heSo >= soLanThu) {
            dangTranhChap = true;
        }
        return dangTranhChap;
    }
}
