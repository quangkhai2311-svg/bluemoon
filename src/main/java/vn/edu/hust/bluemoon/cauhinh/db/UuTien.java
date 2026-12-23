package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.annotation.*;

/**
 * Điểm ưu tiên của một thao tác ghi, khai trên hàm service. Không khai là 0, số càng cao càng được đi trước.
 * Chỉ có tác dụng khi bảng đang xếp hàng vì nhiều deadlock ({@link DieuTietDeadlock}).
 * Người chờ cứ mỗi {@link DieuTietDeadlock#MS_MOI_DIEM} ms được thêm một điểm, nên điểm thấp không bị chen mãi.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface UuTien {
    int value();
}
