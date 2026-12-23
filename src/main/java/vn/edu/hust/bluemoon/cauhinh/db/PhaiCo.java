package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

/** Giá trị trỏ tới thứ có thật: câu hỏi (record một thành phần, nhận đúng giá trị của trường) phải trả lời true. Trống thì bỏ qua. */
@Documented
@Constraint(validatedBy = HoiDeKiemTra.PhaiCoValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface PhaiCo {
    Class<? extends CauHoi<Boolean>> value();
    String message();
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
