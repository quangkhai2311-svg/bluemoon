package vn.edu.hust.bluemoon.chung;

import java.text.Normalizer;
import java.util.Locale;

/** Chuẩn hóa chữ người dùng gõ. Form gọi trong setter, câu hỏi tìm kiếm gọi khi tạo, nên service luôn nhận giá trị sạch. */
public final class Chuoi {

    private Chuoi() {
    }

    /**
     * Bỏ khoảng trắng hai đầu; chuỗi rỗng coi như không nhập. Chữ có dấu đưa về một dạng: "ộ" chép từ PDF hay tên file trên Mac
     * là ba ký tự rời, nhìn y hệt nhưng tìm không ra và không bị coi là trùng.
     */
    public static String chuanHoa(String s) {
        if (s == null) return null;
        int dau = 0, cuoi = s.length();
        while (dau < cuoi && khongThay(s.charAt(dau))) dau++;
        while (cuoi > dau && khongThay(s.charAt(cuoi - 1))) cuoi--;
        return dau == cuoi ? null : Normalizer.normalize(s.substring(dau, cuoi), Normalizer.Form.NFC);
    }

    /**
     * Ký tự người dùng không nhìn thấy: dấu cách các loại, kể cả dấu cách không ngắt dán từ web hay Word, ký tự điều khiển và ký tự
     * độ rộng bằng 0. trim() và isBlank() mỗi hàm bỏ sót một nhóm khác nhau, nên một ô trông như trống vẫn lọt.
     */
    private static boolean khongThay(char c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c) || Character.isISOControl(c) || Character.getType(c) == Character.FORMAT;
    }

    /** Mã (căn hộ, hộ, nhân khẩu, khoản thu, vai trò) luôn lưu chữ hoa. */
    public static String ma(String s) {
        String t = chuanHoa(s);
        return t == null ? null : t.toUpperCase(Locale.ROOT);
    }

    /**
     * Mẫu LIKE "chứa chuỗi" (chữ thường), thoát ký tự đặc biệt bằng '!'; null nếu không nhập.
     * Không dùng '\\' vì MySQL coi '\\' là ký tự thoát của chuỗi. Câu truy vấn phải có "escape '!'".
     */
    public static String mauChua(String s) {
        String q = chuanHoa(s);
        return q == null ? null : "%" + thoatLike(q.toLowerCase(Locale.ROOT)) + "%";
    }

    public static String thoatLike(String q) {
        return q.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
