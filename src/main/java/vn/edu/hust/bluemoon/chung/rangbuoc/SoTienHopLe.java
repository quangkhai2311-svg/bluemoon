package vn.edu.hust.bluemoon.chung.rangbuoc;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.*;
import java.math.BigDecimal;
import java.util.Locale;
import vn.edu.hust.bluemoon.chung.SoTien;

/** Số tiền gõ tay ("500.000"): bắt buộc, nguyên đồng, lớn hơn 0, không vượt {@link SoTien#TOI_DA}. */
@Documented
@Constraint(validatedBy = SoTienHopLe.BoKiemTra.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface SoTienHopLe {
    /** Tên hiện trong thông báo, viết hoa chữ đầu. */
    String ten() default "Số tiền";
    boolean batBuoc() default true;
    boolean duocBang0() default false;
    String message() default "";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    final class BoKiemTra implements ConstraintValidator<SoTienHopLe, String> {
        private SoTienHopLe a;

        @Override
        public void initialize(SoTienHopLe a) {
            this.a = a;
        }

        @Override
        public boolean isValid(String s, ConstraintValidatorContext c) {
            return BaoLoi.neuCo(c, loi(s));
        }

        private String loi(String s) {
            if (s == null || s.isBlank()) return a.batBuoc() ? "Chưa nhập " + a.ten().toLowerCase(Locale.ROOT) : null;
            BigDecimal tien = SoTien.doc(s);
            if (SoTien.laSoAm(s) || !a.duocBang0() && tien != null && tien.signum() == 0) {
                return a.ten() + (a.duocBang0() ? " không được âm" : " phải lớn hơn 0");
            }
            if (tien == null) return a.ten() + " phải là số nguyên (đồng), VD: 500.000";
            return tien.compareTo(SoTien.TOI_DA) > 0 ? a.ten() + " không được vượt quá " + SoTien.hienThi(SoTien.TOI_DA) : null;
        }
    }
}
