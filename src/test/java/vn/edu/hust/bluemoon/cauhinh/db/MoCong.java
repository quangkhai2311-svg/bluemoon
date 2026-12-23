package vn.edu.hust.bluemoon.cauhinh.db;

import java.util.function.Supplier;
import vn.edu.hust.bluemoon.chung.ThucThe;

/** Cho test chạy thẳng lệnh repository trong phạm vi của DbGateway để thử hàng rào; mã nghiệp vụ không có lối này. */
public final class MoCong {

    private MoCong() {
    }

    public static <T> T doc(DbGateway db, Class<? extends ThucThe> bang, Supplier<T> lenh) {
        return db.doc(bang, lenh);
    }

    public static <T> T ghi(DbGateway db, Class<? extends ThucThe> bang, Supplier<T> lenh) {
        return db.ghi(bang, lenh);
    }
}
