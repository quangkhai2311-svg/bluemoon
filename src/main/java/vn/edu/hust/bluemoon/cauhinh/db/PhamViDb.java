package vn.edu.hust.bluemoon.cauhinh.db;

import java.util.function.Supplier;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.ThucThe;

/** Bảng và mức đọc/ghi mà {@link DbGateway} vừa duyệt cho đoạn việc đang chạy trên luồng này. */
final class PhamViDb {

    private static final ThreadLocal<String> PHAM_VI_DA_DUYET = new ThreadLocal<>();

    private PhamViDb() {
    }

    /** Viết như trong quyền của vai trò, ví dụ {@code ho:w}. */
    static String ten(Class<? extends ThucThe> bang, HanhDongDb hanhDong) {
        return BangEntity.tenBang(bang) + ":" + hanhDong.ma();
    }

    static <T> T trong(String yeuCau, Supplier<? extends T> lenh) {
        String truoc = PHAM_VI_DA_DUYET.get();
        PHAM_VI_DA_DUYET.set(yeuCau);
        try {
            return lenh.get();
        } finally {
            if (truoc == null) {
                PHAM_VI_DA_DUYET.remove();
            } else {
                PHAM_VI_DA_DUYET.set(truoc);
            }
        }
    }

    /**
     * Cho phép BaoVeTruyCapDbAspect xác nhận lệnh đang đi hợp lệ qua DbGateway cho ĐÚNG bảng và ĐÚNG mức đọc/ghi
     * (chống bypass, chống gọi chéo bảng, và chống lệnh ghi lọt vào phạm vi chỉ đọc).
     */
    static boolean daDuyetCho(String bang, boolean laGhi) {
        String phamVi = PHAM_VI_DA_DUYET.get();
        if (phamVi == null) return false;
        if (phamVi.equals(bang + ":w")) return true;
        return !laGhi && (phamVi.equals(bang + ":r") || phamVi.equals(bang + ":e"));
    }
}
