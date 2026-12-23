package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Một luật nghiệp vụ, đặt trên hàm không tham số của record luật (xem {@link TheoLuat}). Hàm chỉ trả lời đúng hay sai:
 * trả {@code boolean} thì true là hợp lệ và câu báo lấy ở {@link #loi}; trả {@code String} thì null là hợp lệ, dùng khi câu báo
 * phải nêu số liệu. Gom lỗi và ném lỗi là việc của {@link ChayLuatAspect}.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Luat {
    /** Ô trên form sẽ hiện lỗi. Mỗi ô chỉ giữ lỗi của luật đứng trước. */
    String truong() default "chung";
    String loi() default "";
    /** Sai thì dừng, không xét các luật viết sau, vì chúng chỉ có nghĩa khi luật này đúng. */
    boolean chan() default false;
    /** Sai nghĩa là đường dẫn trỏ tới thứ không có: báo 404 thay vì 400. */
    boolean khongTimThay() default false;
}
