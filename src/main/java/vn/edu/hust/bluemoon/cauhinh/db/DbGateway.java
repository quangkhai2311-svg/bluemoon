package vn.edu.hust.bluemoon.cauhinh.db;

import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.ThucThe;

import java.util.function.Supplier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen;

/**
 * Cổng truy cập CSDL thống nhất (Unified DB Gateway):
 * Mọi lệnh đọc/ghi từ tầng Service và API đều đi qua một định dạng duy nhất (Entity class, HanhDongDb, lambda).
 *
 * Lợi ích kiến trúc & mở rộng:
 * - Không cần đoán đọc/ghi qua tên hàm: mỗi lệnh khai báo tường minh Entity (@Table) và quyền r/w/e.
 * - Nguồn sự thật duy nhất: tên bảng tự lấy từ @Table(name = "...") qua BangEntity (cache vĩnh viễn O(1)).
 * - Điểm kiểm soát tập trung duy nhất để mở rộng Read Replica, Sharding, Audit Log, Metrics.
 * - Kiểm tra quyền 1 lần tại cổng (không lặp lại ở AOP) và luôn dọn ThreadLocal trong finally.
 */
@Component
public class DbGateway {

    private static final ThreadLocal<String> PHAM_VI_DA_DUYET = new ThreadLocal<>();

    private final BoKiemTraQuyen quyen;

    public DbGateway(BoKiemTraQuyen quyen) {
        this.quyen = quyen;
    }

    public <T> T doc(Class<? extends ThucThe> entityClass, Supplier<T> lenh) {
        return thucThi(entityClass, HanhDongDb.R, lenh);
    }

    public <T> T ghi(Class<? extends ThucThe> entityClass, Supplier<T> lenh) {
        return thucThi(entityClass, HanhDongDb.W, lenh);
    }

    public void ghi(Class<? extends ThucThe> entityClass, Runnable lenh) {
        thucThi(entityClass, HanhDongDb.W, () -> {
            lenh.run();
            return null;
        });
    }

    /**
     * US-018: Chỉ cho phép đọc trên đúng bản ghi tài khoản của CHÍNH người đang đăng nhập (tự xác minh danh tính, chống IDOR).
     */
    public <T> T docCaNhan(String tenDangNhap, Supplier<T> lenh) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken
                || tenDangNhap == null || !auth.getName().equalsIgnoreCase(tenDangNhap)) {
            throw new AccessDeniedException("DbGateway từ chối: chỉ được xem tài khoản của chính mình");
        }
        String truoc = PHAM_VI_DA_DUYET.get();
        PHAM_VI_DA_DUYET.set(BangEntity.tenBang(TaiKhoan.class) + ":r");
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
     * US-018: Chỉ cho phép ghi trên đúng bản ghi tài khoản của CHÍNH người đang đăng nhập (tự đổi mật khẩu / họ tên).
     * Tự kiểm tra danh tính ngay tại cổng (chống IDOR), không tồn tại hàm bỏ qua quyền chung chung.
     */
    public <T> T ghiCaNhan(String tenDangNhap, Supplier<T> lenh) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken
                || tenDangNhap == null || !auth.getName().equalsIgnoreCase(tenDangNhap)) {
            throw new AccessDeniedException("DbGateway từ chối: chỉ được thao tác trên tài khoản của chính mình");
        }
        String truoc = PHAM_VI_DA_DUYET.get();
        PHAM_VI_DA_DUYET.set(BangEntity.tenBang(TaiKhoan.class) + ":w");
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

    public <T> T thucThi(Class<? extends ThucThe> entityClass, HanhDongDb hanhDong, Supplier<T> lenh) {
        String yeuCau = BangEntity.tenBang(entityClass) + ":" + hanhDong.ma();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            if (!quyen.choPhepNhanh(auth, yeuCau)) {
                throw new AccessDeniedException("DbGateway từ chối: thiếu quyền '" + yeuCau + "'");
            }
        }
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
     * (chống bypass, chống gọi chéo bảng, và chống đặt nhầm lệnh ghi như save/delete/khoa bên trong db.doc()).
     */
    static boolean daDuyetCho(String bang, boolean laGhi) {
        String phamVi = PHAM_VI_DA_DUYET.get();
        if (phamVi == null) return false;
        if (phamVi.equals(bang + ":w") || phamVi.equals(bang + ":e")) return true;
        return !laGhi && phamVi.equals(bang + ":r");
    }
}
