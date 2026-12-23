package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.annotation.*;

/**
 * Đặt trên hàm repository: hàm này trả lời {@link CauHoi} hoặc thực hiện {@link Lenh} nào.
 * Tham số của hàm khớp lần lượt với các thành phần của record. Sai thì ứng dụng không khởi động, xem {@link DanhBaTruyVan}.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface TraLoi {
    Class<? extends Record> value();
}
