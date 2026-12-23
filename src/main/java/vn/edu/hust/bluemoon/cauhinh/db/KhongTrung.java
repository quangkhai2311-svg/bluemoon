package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

/** Giá trị chưa được dùng: câu hỏi (record một thành phần, nhận đúng giá trị của trường) phải trả lời false. Trống thì bỏ qua. */
@Documented
@Constraint(validatedBy = HoiDeKiemTra.KhongTrungValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface KhongTrung {
    Class<? extends CauHoi<Boolean>> value();
    String message();
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
