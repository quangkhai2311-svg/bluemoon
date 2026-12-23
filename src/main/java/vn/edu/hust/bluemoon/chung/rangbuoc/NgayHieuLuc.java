package vn.edu.hust.bluemoon.chung.rangbuoc;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.*;
import java.lang.annotation.*;

/** Ngày hiệu lực của một biến động: bắt buộc, có thật, không ở tương lai. */
@NotBlank(message = "Chưa nhập ngày hiệu lực")
@NgayHopLe(khongTuongLai = true, messageTuongLai = "Ngày hiệu lực không được ở tương lai")
@Documented
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface NgayHieuLuc {
    String message() default "";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
