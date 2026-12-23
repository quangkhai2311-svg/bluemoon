package vn.edu.hust.bluemoon.chung.rangbuoc;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.*;
import org.springframework.beans.PropertyAccessorFactory;

/** Đặt trên form: hai trường phải giống nhau (nhập lại mật khẩu). Một trong hai còn trống thì để ràng buộc khác báo. */
@Documented
@Constraint(validatedBy = TrungKhop.BoKiemTra.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface TrungKhop {
    String truong();
    String voi();
    String message();
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    final class BoKiemTra implements ConstraintValidator<TrungKhop, Object> {
        private TrungKhop a;

        @Override
        public void initialize(TrungKhop a) {
            this.a = a;
        }

        @Override
        public boolean isValid(Object form, ConstraintValidatorContext c) {
            var truong = PropertyAccessorFactory.forDirectFieldAccess(form);
            Object x = truong.getPropertyValue(a.truong()), y = truong.getPropertyValue(a.voi());
            return BaoLoi.taiTruong(c, a.truong(), trong(x) || trong(y) || x.equals(y) ? null : a.message());
        }

        private static boolean trong(Object o) {
            return o == null || o.toString().isBlank();
        }
    }
}
