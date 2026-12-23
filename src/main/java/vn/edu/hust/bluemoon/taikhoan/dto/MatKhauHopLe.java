package vn.edu.hust.bluemoon.taikhoan.dto;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.*;

/** Độ dài mật khẩu đặt mới. BCrypt chỉ dùng 72 byte đầu; giới hạn 64 ký tự để mật khẩu dài không bị cắt ngầm. */
@Documented
@Constraint(validatedBy = MatKhauHopLe.BoKiemTra.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface MatKhauHopLe {
    int TOI_THIEU = 8;
    int TOI_DA = 64;
    String THONG_BAO = "Mật khẩu từ " + TOI_THIEU + " đến " + TOI_DA + " ký tự";

    String message() default THONG_BAO;
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    final class BoKiemTra implements ConstraintValidator<MatKhauHopLe, String> {
        /** Trống thì để {@code @NotBlank} báo. */
        @Override
        public boolean isValid(String s, ConstraintValidatorContext c) {
            return s == null || s.isBlank() || dungDoDai(s);
        }

        public static boolean dungDoDai(String matKhau) {
            return matKhau.length() >= TOI_THIEU && matKhau.length() <= TOI_DA;
        }
    }
}
