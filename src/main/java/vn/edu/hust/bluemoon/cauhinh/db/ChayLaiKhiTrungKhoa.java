package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.annotation.*;

/**
 * Hai yêu cầu mang cùng một mã duy nhất (như mã phiên) tới cùng lúc thì UNIQUE chỉ cho một bên ghi. Bên kia rollback rồi
 * chạy lại từ đầu, lần này hàm thấy dòng đã có và trả lời như một lần gửi lại. Hàm phải tự tìm dòng cũ trước khi ghi.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ChayLaiKhiTrungKhoa {
}
