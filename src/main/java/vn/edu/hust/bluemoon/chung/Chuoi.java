package vn.edu.hust.bluemoon.chung;

import java.util.Locale;

/** Chuẩn hóa chữ người dùng gõ. Form gọi trong setter, câu hỏi tìm kiếm gọi khi tạo, nên service luôn nhận giá trị sạch. */
public final class Chuoi {

    private Chuoi() {
    }

    /** Bỏ khoảng trắng hai đầu; chuỗi rỗng coi như không nhập. */
    public static String chuanHoa(String s) {
        return s == null || s.isBlank() ? null : s.trim();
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
