package vn.edu.hust.bluemoon.taikhoan.dto;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.*;
import vn.edu.hust.bluemoon.cauhinh.baomat.QuyenChuoi;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.rangbuoc.BaoLoi;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;

/** Chuỗi quyền đúng dạng {@code <bang>:<r|w|e>} và vừa cột CSDL sau khi chuẩn hóa. */
@Documented
@Constraint(validatedBy = QuyenHopLe.BoKiemTra.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface QuyenHopLe {
    String message() default "";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    final class BoKiemTra implements ConstraintValidator<QuyenHopLe, String> {
        @Override
        public boolean isValid(String s, ConstraintValidatorContext c) {
            return BaoLoi.neuCo(c, loi(s));
        }

        private static String loi(String s) {
            try {
                int toiDa = BangEntity.doDaiCot(VaiTroEntity.class, "quyenChuoi");
                return QuyenChuoi.chuanHoaVaKiemTra(s).length() > toiDa ? "Chuỗi quyền tối đa " + toiDa + " ký tự" : null;
            } catch (NghiepVuException e) {
                return e.getLoi().get("quyenChuoi");
            }
        }
    }
}
