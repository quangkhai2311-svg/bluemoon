package vn.edu.hust.bluemoon.chung.rangbuoc;

import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.*;
import vn.edu.hust.bluemoon.chung.Chuoi;

/**
 * Số điện thoại có thật theo quy tắc từng nước (Google libphonenumber); không có dấu + thì hiểu là số Việt Nam.
 * Trống thì bỏ qua.
 */
@Documented
@Constraint(validatedBy = SoDienThoaiHopLe.BoKiemTra.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface SoDienThoaiHopLe {
    String message() default "Số điện thoại không hợp lệ";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    final class BoKiemTra implements ConstraintValidator<SoDienThoaiHopLe, String> {
        private static final PhoneNumberUtil DOC_SO = PhoneNumberUtil.getInstance();

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            String s = Chuoi.chuanHoa(value);
            return s == null || hopLe(s);
        }

        static boolean hopLe(String s) {
            // Có chữ cái là số dạng quảng cáo ("1800-BLUEMOON"); 20 là độ dài cột.
            if (s.length() > 20 || s.chars().anyMatch(Character::isLetter)) return false;
            try {
                return DOC_SO.isValidNumber(DOC_SO.parse(s, "VN"));
            } catch (NumberParseException e) {
                return false;
            }
        }
    }
}
