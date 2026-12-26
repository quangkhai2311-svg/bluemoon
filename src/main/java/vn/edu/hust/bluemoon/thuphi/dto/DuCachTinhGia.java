package vn.edu.hust.bluemoon.thuphi.dto;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.*;
import java.math.BigDecimal;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.chung.rangbuoc.BaoLoi;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;

/** Khoản bắt buộc phải có cách tính và đơn giá lớn hơn 0, vì kỳ thu tính tiền từ hai thứ đó. */
@Documented
@Constraint(validatedBy = DuCachTinhGia.BoKiemTra.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface DuCachTinhGia {
    String message() default "";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    final class BoKiemTra implements ConstraintValidator<DuCachTinhGia, KhoanThuForm> {
        @Override
        public boolean isValid(KhoanThuForm f, ConstraintValidatorContext c) {
            if (f.getLoai() != LoaiKhoanThu.BAT_BUOC) return true;
            BigDecimal donGia = SoTien.doc(f.getDonGia());
            boolean duCachTinh = BaoLoi.taiTruong(c, "cachTinh", f.getCachTinh() == null ? "Chưa chọn cách tính" : null);
            boolean duGia = BaoLoi.taiTruong(c, "donGia", f.getDonGia() == null ? "Chưa nhập đơn giá"
                    : donGia != null && donGia.signum() == 0 ? "Đơn giá khoản bắt buộc phải lớn hơn 0" : null);
            return duCachTinh && duGia;
        }
    }
}
