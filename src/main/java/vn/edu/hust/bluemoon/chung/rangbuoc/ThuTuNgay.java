package vn.edu.hust.bluemoon.chung.rangbuoc;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.*;
import java.time.LocalDate;
import org.springframework.beans.PropertyAccessorFactory;
import vn.edu.hust.bluemoon.chung.NgayThang;

/** Đặt trên form: ngày ở trường {@code den} không trước ngày ở trường {@code tu}. Lỗi báo ở trường {@code den}. */
@Documented
@Constraint(validatedBy = ThuTuNgay.BoKiemTra.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ThuTuNgay {
    String tu();
    String den();
    String message() default "Ngày kết thúc phải từ ngày bắt đầu trở đi";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    final class BoKiemTra implements ConstraintValidator<ThuTuNgay, Object> {
        private ThuTuNgay a;

        @Override
        public void initialize(ThuTuNgay a) {
            this.a = a;
        }

        @Override
        public boolean isValid(Object form, ConstraintValidatorContext c) {
            var truong = PropertyAccessorFactory.forDirectFieldAccess(form);
            LocalDate tu = NgayThang.doc((String) truong.getPropertyValue(a.tu()));
            LocalDate den = NgayThang.doc((String) truong.getPropertyValue(a.den()));
            return BaoLoi.taiTruong(c, a.den(), tu != null && den != null && den.isBefore(tu) ? a.message() : null);
        }
    }
}
