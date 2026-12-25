package vn.edu.hust.bluemoon.taikhoan.dto;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.*;
import java.nio.charset.StandardCharsets;

/** Độ dài mật khẩu đặt mới. BCrypt giới hạn 72 byte UTF-8; giới hạn 64 ký tự và tối đa 72 byte để không vượt biên BCrypt. */
@Documented
@Constraint(validatedBy = MatKhauHopLe.BoKiemTra.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface MatKhauHopLe {
    int TOI_THIEU = 8;
    int TOI_DA = 64;
    int TOI_DA_BYTE_UTF8 = 72;
    String THONG_BAO = "Mật khẩu từ " + TOI_THIEU + " đến " + TOI_DA + " ký tự";
    String THONG_BAO_BYTE = "Mật khẩu không quá " + TOI_DA_BYTE_UTF8 + " byte UTF-8";

    String message() default THONG_BAO;
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    final class BoKiemTra implements ConstraintValidator<MatKhauHopLe, String> {
        /** Trống thì để {@code @NotBlank} báo. */
        @Override
        public boolean isValid(String s, ConstraintValidatorContext c) {
            if (s == null || s.isBlank()) return true;
            if (s.length() < TOI_THIEU || s.length() > TOI_DA) return false;
            if (s.getBytes(StandardCharsets.UTF_8).length > TOI_DA_BYTE_UTF8) {
                if (c != null) {
                    c.disableDefaultConstraintViolation();
                    c.buildConstraintViolationWithTemplate(THONG_BAO_BYTE).addConstraintViolation();
                }
                return false;
            }
            return true;
        }

        public static boolean dungDoDai(String matKhau) {
            return matKhau.length() >= TOI_THIEU && matKhau.length() <= TOI_DA
                    && matKhau.getBytes(StandardCharsets.UTF_8).length <= TOI_DA_BYTE_UTF8;
        }
    }
}
