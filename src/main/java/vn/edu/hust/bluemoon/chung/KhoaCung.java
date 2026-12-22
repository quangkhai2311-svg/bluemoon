package vn.edu.hust.bluemoon.chung;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Sửa dòng này phải dựa vào dòng cha, nên {@code DbGateway.khoaDeGhi} tự lo luôn dòng cha; service không phải khóa thêm.
 * - Mặc định: chỉ dựa vào dòng cha (ví dụ kỳ đã chốt chưa). DbGateway bảo đảm đọc được trạng thái mới nhất.
 *   Thao tác đổi trạng thái đó phải khóa ghi dòng cha rồi khóa các dòng con.
 * - {@code ghi = true}: sửa luôn dòng cha, nên khóa ghi dòng cha trước.
 * Chỉ dùng cho quan hệ không bao giờ đổi ({@code updatable = false}), nếu không có thể khóa nhầm cha cũ.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface KhoaCung {
    boolean ghi() default false;
}
