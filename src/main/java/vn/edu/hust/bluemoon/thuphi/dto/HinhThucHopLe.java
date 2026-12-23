package vn.edu.hust.bluemoon.thuphi.dto;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.*;
import vn.edu.hust.bluemoon.thuphi.entity.HinhThucThanhToan;

/** Tên một {@link HinhThucThanhToan}; trống nghĩa là để mặc định. */
@Documented
@Constraint(validatedBy = HinhThucHopLe.BoKiemTra.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface HinhThucHopLe {
    String message() default "Hình thức thanh toán không hợp lệ";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    final class BoKiemTra implements ConstraintValidator<HinhThucHopLe, String> {
        @Override
        public boolean isValid(String s, ConstraintValidatorContext c) {
            return HinhThucThanhToan.tuChuoi(s) != null;
        }
    }
}
