package vn.edu.hust.bluemoon.chung.rangbuoc;

import jakarta.validation.ConstraintValidatorContext;

/** Cách báo lỗi chung của các bộ kiểm tra có thông báo tùy giá trị. */
public final class BaoLoi {

    private BaoLoi() {
    }

    /** @param loi null nghĩa là hợp lệ */
    public static boolean neuCo(ConstraintValidatorContext c, String loi) {
        if (loi == null) return true;
        c.disableDefaultConstraintViolation();
        c.buildConstraintViolationWithTemplate(thoat(loi)).addConstraintViolation();
        return false;
    }

    /** Gắn lỗi của cả form vào một trường, để giao diện hiện đúng ô. */
    public static boolean taiTruong(ConstraintValidatorContext c, String truong, String loi) {
        if (loi == null) return true;
        c.disableDefaultConstraintViolation();
        c.buildConstraintViolationWithTemplate(thoat(loi)).addPropertyNode(truong).addConstraintViolation();
        return false;
    }

    /** Thông báo có thể chứa giá trị người dùng gõ; không để Bean Validation hiểu thành biểu thức. */
    private static String thoat(String s) {
        return s.replace("\\", "\\\\").replace("{", "\\{").replace("}", "\\}").replace("$", "\\$");
    }
}
