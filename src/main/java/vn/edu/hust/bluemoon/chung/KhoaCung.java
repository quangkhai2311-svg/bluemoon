package vn.edu.hust.bluemoon.chung;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Sửa dòng này phải dựa vào dòng cha, nên {@code DbGateway.lay} tự lo luôn dòng cha; service không phải khóa thêm.
 * - Mặc định: chỉ dựa vào dòng cha (ví dụ kỳ đã chốt chưa). DbGateway bảo đảm đọc được trạng thái mới nhất.
 *   Thao tác chốt khóa ghi cha rồi khóa các con, trừ khi mọi bên ghi con đã giữ khóa đọc cha.
 * - {@code ghi = true}: sửa luôn dòng cha, nên khóa ghi dòng cha trước.
 * Chỉ dùng cho quan hệ không bao giờ đổi ({@code updatable = false}), nếu không có thể khóa nhầm cha cũ.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface KhoaCung {
    boolean ghi() default false;
}
