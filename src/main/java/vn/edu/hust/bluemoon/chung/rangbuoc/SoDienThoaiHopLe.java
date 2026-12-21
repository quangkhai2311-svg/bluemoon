package vn.edu.hust.bluemoon.chung.rangbuoc;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.*;
import vn.edu.hust.bluemoon.chung.KiemTra;

/** Mở rộng @Valid: kiểm tra số điện thoại hợp lệ (8–20 ký tự, cho phép rỗng nếu không bắt buộc). */
@Documented
@Constraint(validatedBy = SoDienThoaiHopLe.BoKiemTra.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface SoDienThoaiHopLe {
    String message() default "Số điện thoại không hợp lệ";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    final class BoKiemTra implements ConstraintValidator<SoDienThoaiHopLe, String> {
        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            String s = KiemTra.chuanHoa(value);
            return s == null || KiemTra.laSoDienThoaiHopLe(s);
        }
    }
}
