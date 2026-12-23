package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Đặt trên hàm service: các {@link Luat} trong record này phải đúng thì hàm mới được làm tiếp. {@link DbGateway#lay} tự xét chúng
 * ngay khi vừa giữ xong các dòng, nên luật luôn thấy dữ liệu không ai đổi được nữa, và thân hàm service không có bước kiểm tra nào.
 * Mỗi thành phần của record được điền tự động: {@link DaLay} là các dòng vừa giữ, thành phần trùng tên và kiểu với tham số của
 * hàm thì lấy tham số đó, còn lại là bean. Không điền được thì ứng dụng dừng ngay lúc khởi động.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface TheoLuat {
    Class<? extends Record> value();
}
