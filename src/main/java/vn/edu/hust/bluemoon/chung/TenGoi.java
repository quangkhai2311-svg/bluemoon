package vn.edu.hust.bluemoon.chung;

import java.lang.annotation.*;

/** Tên tiếng Việt của một dòng, để báo "Không tìm thấy hộ" hay "Dữ liệu hộ đã được người khác cập nhật". */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface TenGoi {
    String value();
}
