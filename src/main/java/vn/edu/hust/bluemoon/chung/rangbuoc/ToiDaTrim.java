package vn.edu.hust.bluemoon.chung.rangbuoc;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.*;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Mở rộng @Valid: kiểm tra độ dài tối đa sau khi trim khớp trực tiếp {@code @Column(length)} của Entity
 * qua {@link BangEntity#doDaiCot(Class, String)} — cấm nhập số {@code max} bằng tay.
 */
@Documented
@Constraint(validatedBy = ToiDaTrim.BoKiemTra.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ToiDaTrim {
    /** Entity chứa cột CSDL tương ứng. */
    Class<? extends ThucThe> entity();

    /** Tên field trên Entity (phải khớp đúng field String có @Column). */
    String field();

    /** Tên hiển thị dùng để tự sinh thông báo "{tenHienThi} tối đa {max} ký tự" khi không truyền message. */
    String tenHienThi() default "";

    String message() default "";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    final class BoKiemTra implements ConstraintValidator<ToiDaTrim, String> {
        private int max;
        private String thongBao;

        @Override
        public void initialize(ToiDaTrim annotation) {
            this.max = BangEntity.doDaiCot(annotation.entity(), annotation.field());
            if (!annotation.message().isBlank()) {
                this.thongBao = annotation.message();
            } else if (!annotation.tenHienThi().isBlank()) {
                this.thongBao = annotation.tenHienThi() + " tối đa " + this.max + " ký tự";
            } else {
                this.thongBao = "Tối đa " + this.max + " ký tự";
            }
        }

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            String s = KiemTra.chuanHoa(value);
            if (s == null || s.length() <= max) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(thongBao).addConstraintViolation();
            return false;
        }
    }
}
