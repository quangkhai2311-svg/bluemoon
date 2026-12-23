package vn.edu.hust.bluemoon.chung.rangbuoc;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.*;
import java.time.LocalDate;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.NgayThang;

/** Mở rộng @Valid: kiểm tra chuỗi ngày tồn tại thật (tránh 30/02) và tùy chọn chặn ngày ở tương lai. */
@Documented
@Constraint(validatedBy = NgayHopLe.BoKiemTra.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface NgayHopLe {
    boolean khongTuongLai() default false;
    String message() default "Ngày không tồn tại";
    String messageTuongLai() default "Ngày không được ở tương lai";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    final class BoKiemTra implements ConstraintValidator<NgayHopLe, String> {
        private boolean khongTuongLai;
        private String messageTuongLai;

        @Override
        public void initialize(NgayHopLe a) {
            this.khongTuongLai = a.khongTuongLai();
            this.messageTuongLai = a.messageTuongLai();
        }

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            String s = Chuoi.chuanHoa(value);
            if (s == null) return true;
            LocalDate d = NgayThang.doc(s);
            if (d == null) return false;
            if (khongTuongLai && d.isAfter(LocalDate.now(context.getClockProvider().getClock()))) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(messageTuongLai).addConstraintViolation();
                return false;
            }
            return true;
        }
    }
}
