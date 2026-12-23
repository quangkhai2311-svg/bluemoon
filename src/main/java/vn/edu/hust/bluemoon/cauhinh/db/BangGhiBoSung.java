package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Bảng ghi theo cơ chế riêng (ví dụ layCaNhanDeSua), chỉ dùng cho hàng đợi và thử lại.
 * Không cấp quyền truy cập. DbGateway vẫn kiểm tra phiên và phạm vi thao tác.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface BangGhiBoSung {
    Class<? extends ThucThe>[] value();
}
