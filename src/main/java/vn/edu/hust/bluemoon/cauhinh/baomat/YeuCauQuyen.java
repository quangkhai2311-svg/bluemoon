package vn.edu.hust.bluemoon.cauhinh.baomat;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import vn.edu.hust.bluemoon.chung.ThucThe;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;

/**
 * Khai báo quyền truy cập an toàn lúc biên dịch (Single Source of Truth theo Entity {@code @Table}):
 * thay thế hoàn toàn chuỗi rời rạc trong {@code @YeuCauQuyen(ghi = CanHo.class)}.
 * Tự suy ra tên bảng từ {@link vn.edu.hust.bluemoon.chung.BangEntity} và cache vĩnh viễn theo vòng đời JVM.
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface YeuCauQuyen {

    /** Yêu cầu quyền đọc (:r) trên các Entity này. */
    Class<? extends ThucThe>[] doc() default {};

    /** Yêu cầu quyền ghi (:w) trên các Entity này. */
    Class<? extends ThucThe>[] ghi() default {};

    /** Yêu cầu quyền xuất (:e) trên các Entity này. */
    Class<? extends ThucThe>[] xuat() default {};

    /** Yêu cầu đồng thời quyền ghi & xuất (:we) trên các Entity này. */
    Class<? extends ThucThe>[] ghiXuat() default {};
}
