package vn.edu.hust.bluemoon.chung.rangbuoc;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.*;
import java.lang.annotation.*;

/** Năm 2000 đến 2100, bắt buộc. */
@NotNull(message = "Chưa nhập năm")
@Min(value = 2000, message = "Năm không hợp lệ")
@Max(value = 2100, message = "Năm không hợp lệ")
@Documented
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface NamHopLe {
    String message() default "";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
