package vn.edu.hust.bluemoon.chung;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Tiền tính bằng đồng, không có phần lẻ. */
public final class SoTien {

    private SoTien() {
    }

    /**
     * Đọc số tiền người dùng gõ, chấp nhận dấu chấm, dấu phẩy hoặc khoảng trắng ngăn cách hàng nghìn
     * (500.000, 500,000, 500 000). Trả về null nếu không phải số nguyên dương hoặc 0.
     */
    public static BigDecimal doc(String s) {
        if (s == null) return null;
        String t = s.trim().replaceFirst("\\s*[đĐ]$", "");
        // chỉ coi dấu chấm, phẩy là ngăn cách hàng nghìn khi đứng trước đúng 3 chữ số: "7.5" bị từ chối, không hiểu thành 75
        if (!t.matches("\\d+|\\d{1,3}([.,\\s]\\d{3})+")) return null;
        return new BigDecimal(t.replaceAll("[.,\\s]", ""));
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
}
