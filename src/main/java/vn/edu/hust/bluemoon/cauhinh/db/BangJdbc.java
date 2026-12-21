package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import vn.edu.hust.bluemoon.chung.ThucThe;

/** Bảng được phép ghi bằng JDBC khi không có generic của Spring Data. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface BangJdbc {
    Class<? extends ThucThe> value();
}
