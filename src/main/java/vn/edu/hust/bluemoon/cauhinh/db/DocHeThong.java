package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.annotation.*;

/**
 * Đánh dấu các hàm hạ tầng nội bộ được phép ĐỌC trực tiếp từ Repository
 * (chỉ cho phép truy vấn đọc !laGhi; mọi lệnh ghi vẫn bị BaoVeTruyCapDbAspect chặn tuyệt đối).
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface DocHeThong {
}
