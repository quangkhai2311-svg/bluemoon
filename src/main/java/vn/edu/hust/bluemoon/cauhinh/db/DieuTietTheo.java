package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import vn.edu.hust.bluemoon.chung.ThucThe;

/** Phạm vi xếp hàng trước giao dịch. ID là tham số đầu (Long), hoặc lấy qua getter trên form đầu. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface DieuTietTheo {
    Class<? extends ThucThe> value();
    String getter() default "";
}
