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
    private static final Pattern MAU_DON_VI = Pattern.compile("\\s*[đĐ]$");
    private static final Pattern MAU_SO_NGUYEN = Pattern.compile("\\d+|\\d{1,3}([.,\\s]\\d{3})+");
    private static final Pattern MAU_NGAN_CACH = Pattern.compile("[.,\\s]");

    private SoTien() {
    }

    /**
     * Đọc số tiền người dùng gõ, chấp nhận dấu chấm, dấu phẩy hoặc khoảng trắng ngăn cách hàng nghìn
     * (500.000, 500,000, 500 000). Trả về null nếu không phải số nguyên dương hoặc 0.
     */
    public static BigDecimal doc(String s) {
        if (s == null) return null;
        String t = MAU_DON_VI.matcher(s.trim()).replaceFirst("");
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
        return f.format(x) + " đ";
    }

    public static final BigDecimal TOI_DA_CSDL = new BigDecimal("999999999999999");

    private static final String[] CHU_SO = {"không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín"};
    private static final String[] DON_VI_NHOM = {"", "nghìn", "triệu", "tỷ", "nghìn tỷ"};

    /** US-013: số tiền bằng chữ trên giấy xác nhận. 1005000 → "Một triệu không trăm linh năm nghìn đồng". */
    public static String bangChu(BigDecimal x) {
        if (lamTron(x).compareTo(TOI_DA) > 0) throw new IllegalArgumentException("Ngoài khoảng đọc được: " + x);
        return bangChuTrenPhieu(x);
    }

    /** Đọc được cả giao dịch cũ đã lưu đủ 15 chữ số trước khi áp dụng trần ghi mới. */
    public static String bangChuTrenPhieu(BigDecimal x) {
        long so = lamTron(x).longValueExact();
        if (so < 0 || so > TOI_DA_CSDL.longValue()) throw new IllegalArgumentException("Ngoài khoảng đọc được: " + x);
        if (so == 0) return "Không đồng";
        int[] nhom = new int[DON_VI_NHOM.length];
        for (int i = 0; i < nhom.length; i++, so /= 1000) nhom[i] = (int) (so % 1000);
        int cao = nhom.length - 1;
        while (nhom[cao] == 0) cao--;
        StringBuilder sb = new StringBuilder();
        for (int i = cao; i >= 0; i--) {
            if (nhom[i] == 0) continue;
            if (!sb.isEmpty()) sb.append(' ');
            // nhóm đứng sau nhóm khác đọc đủ "không trăm", "linh": 1.005.000 = một triệu không trăm linh năm nghìn
            sb.append(docBaSo(nhom[i], i < cao));
            if (!DON_VI_NHOM[i].isEmpty()) sb.append(' ').append(DON_VI_NHOM[i]);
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
            String chu = dv == 1 && chuc > 1 ? "mốt" : dv == 5 && chuc > 0 ? "lăm" : CHU_SO[dv];
            sb.append(sb.isEmpty() ? "" : " ").append(chu);
        }
        return sb.toString();
    }
}
