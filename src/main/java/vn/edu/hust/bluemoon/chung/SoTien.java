package vn.edu.hust.bluemoon.chung;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;

/** Tiền tính bằng đồng, không có phần lẻ. */
public final class SoTien {

    /** Trần cho số tiền một lần ghi (cột DECIMAL(15)): chặn gõ nhầm thừa nhiều chữ số. */
    public static final BigDecimal TOI_DA = new BigDecimal("999999999999");
    private static final Pattern MAU_DON_VI = Pattern.compile("[ \\u00A0]*[đĐ]$");
    private static final Pattern MAU_SO_NGUYEN = Pattern.compile("\\d+|\\d{1,3}([., \\u00A0])\\d{3}(?:\\1\\d{3})*");
    private static final Pattern MAU_NGAN_CACH = Pattern.compile("[., \\u00A0]");

    private SoTien() {
    }

    /**
     * Đọc số tiền người dùng gõ, chấp nhận dấu chấm, dấu phẩy hoặc khoảng trắng ngăn cách hàng nghìn
     * (500.000, 500,000, 500 000). Trả về null nếu không phải số nguyên dương hoặc 0.
     */
    public static BigDecimal doc(String s) {
        String sach = Chuoi.chuanHoa(s);
        if (sach == null) return null;
        String t = MAU_DON_VI.matcher(sach).replaceFirst("");
        // chỉ coi dấu chấm, phẩy là ngăn cách hàng nghìn khi đứng trước đúng 3 chữ số: "7.5" bị từ chối, không hiểu thành 75
        if (!MAU_SO_NGUYEN.matcher(t).matches()) return null;
        return new BigDecimal(MAU_NGAN_CACH.matcher(t).replaceAll(""));
    }

    /** Người dùng gõ số âm (để báo "không được âm" thay vì "không phải số"). */
    public static boolean laSoAm(String s) {
        return s != null && s.trim().startsWith("-") && doc(s.trim().substring(1)) != null;
    }

    public static BigDecimal lamTron(BigDecimal x) {
        return x.setScale(0, RoundingMode.HALF_UP);
    }

    /** 528500 → "528.500 đ" */
    public static String hienThi(BigDecimal x) {
        if (x == null) return "–";
        DecimalFormat f = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN")));
        f.setRoundingMode(RoundingMode.HALF_UP);
        return f.format(x) + " đ";
    }

    public static final BigDecimal TOI_DA_CSDL = new BigDecimal("999999999999999");

    private static final String[] CHU_SO = {"không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín"};
    private static final String[] DON_VI_NHOM = {"", "nghìn", "triệu"};

    /** US-013: số tiền bằng chữ trên giấy xác nhận. 1005000 → "Một triệu không trăm linh năm nghìn đồng". */
    public static String bangChu(BigDecimal x) {
        if (lamTron(x).compareTo(TOI_DA) > 0) throw new IllegalArgumentException("Ngoài khoảng đọc được: " + x);
        return bangChuTrenPhieu(x);
    }

    /** Đọc được cả giao dịch cũ đã lưu đủ 15 chữ số trước khi áp dụng trần ghi mới. */
    public static String bangChuTrenPhieu(BigDecimal x) {
        if (lamTron(x).compareTo(TOI_DA_CSDL) > 0) throw new IllegalArgumentException("Ngoài khoảng đọc được: " + x);
        return bangChuTong(x);
    }

    /** Tổng nhiều khoản có thể vượt cả DECIMAL(15) lẫn long. Mỗi ba nhóm tăng thêm một bậc tỷ. */
    public static String bangChuTong(BigDecimal x) {
        BigDecimal soLamTron = lamTron(x);
        if (soLamTron.signum() < 0) throw new IllegalArgumentException("Ngoài khoảng đọc được: " + x);
        if (soLamTron.signum() == 0) return "Không đồng";
        String chuSo = soLamTron.toPlainString();
        StringBuilder sb = new StringBuilder();
        boolean coTrongBacTy = false;
        for (int i = (chuSo.length() - 1) / 3; i >= 0; i--) {
            int cuoi = chuSo.length() - 3 * i;
            int nhom = Integer.parseInt(chuSo, Math.max(0, cuoi - 3), cuoi, 10);
            if (nhom > 0) {
                boolean docDu = !sb.isEmpty();
                if (docDu) sb.append(' ');
                sb.append(docBaSo(nhom, docDu));
                String donVi = DON_VI_NHOM[i % 3];
                if (!donVi.isEmpty()) sb.append(' ').append(donVi);
                coTrongBacTy = true;
            }
            if (i % 3 == 0) {
                if (coTrongBacTy && i > 0) sb.append(" tỷ".repeat(i / 3));
                coTrongBacTy = false;
            }
        }
        return Character.toUpperCase(sb.charAt(0)) + sb.substring(1) + " đồng";
    }

    private static String docBaSo(int n, boolean docDu) {
        int tram = n / 100, chuc = n / 10 % 10, dv = n % 10;
        StringBuilder sb = new StringBuilder();
        if (tram > 0 || docDu) sb.append(CHU_SO[tram]).append(" trăm");
        if (chuc == 0) {
            if (dv > 0 && !sb.isEmpty()) sb.append(" linh");
        } else if (chuc == 1) {
            sb.append(sb.isEmpty() ? "" : " ").append("mười");
        } else {
            sb.append(sb.isEmpty() ? "" : " ").append(CHU_SO[chuc]).append(" mươi");
        }
        if (dv > 0) {
            String chuHangDonVi = dv == 1 && chuc > 1 ? "mốt" : dv == 5 && chuc > 0 ? "lăm" : CHU_SO[dv];
            sb.append(sb.isEmpty() ? "" : " ").append(chuHangDonVi);
        }
        return sb.toString();
    }
}
