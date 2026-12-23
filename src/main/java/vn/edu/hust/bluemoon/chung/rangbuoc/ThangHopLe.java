package vn.edu.hust.bluemoon.chung.rangbuoc;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.*;
import java.lang.annotation.*;

/** Tháng 1 đến 12, bắt buộc. */
@NotNull(message = "Chưa nhập tháng")
@Min(value = 1, message = "Tháng phải từ 1 đến 12")
@Max(value = 12, message = "Tháng phải từ 1 đến 12")
@Documented
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ThangHopLe {
    String message() default "";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
