package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Bỏ bước hỏi lại của {@link KiemTraCuoi} cho một câu hỏi, chỉ để chạy nhanh hơn. Không khai thì vẫn đúng.
 * Các dòng nó nạp vẫn được kiểm tra như thường, trừ dòng đã khóa thật.
 * Chỉ dùng khi đã có thứ khác bảo đảm câu trả lời: UNIQUE trong CSDL, hoặc dòng mà mọi bên đổi câu trả lời đều phải khóa.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface KhongCanHoiLai {
    /** Thứ gì bảo đảm câu trả lời. */
    String value();
}
