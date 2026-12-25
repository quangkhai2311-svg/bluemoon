package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import vn.edu.hust.bluemoon.chung.CoId;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Đặt trên câu hỏi lấy danh sách dòng cha ({@link CoId}) để rồi chèn hàng loạt dòng con trỏ tới chúng bằng {@link Lenh}.
 * MySQL tự khóa đọc dòng cha khi kiểm khóa ngoại lúc chèn. Lúc đó thao tác đã giữ cổng, còn người đang sửa dòng cha thì giữ
 * dòng rồi mới xin cổng, nên hai bên chờ nhau. Khóa đúng những dòng đó ngay lúc đọc thì ai cũng đi theo thứ tự dòng trước, cổng sau.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface SeTroToi {
    Class<? extends ThucThe> value();
}
