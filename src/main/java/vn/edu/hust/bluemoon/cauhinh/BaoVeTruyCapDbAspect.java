package vn.edu.hust.bluemoon.cauhinh;

import jakarta.persistence.LockModeType;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Hàng rào chống đi lách & kiểm chứng đọc/ghi (Anti-Bypass + Read/Write Guard) trên tầng Repository:
 * - Mọi lệnh truy cập CSDL nghiệp vụ bắt buộc đi qua DbGateway đúng bảng (BangDb) VÀ đúng loại đọc/ghi.
 * - Chặn cả 3 lỗi: gọi thẳng Repository ngoài DbGateway, gọi chéo bảng khác, hoặc đặt nhầm lệnh GHI (save/delete/khoa/@Modifying)
 *   bên trong db.doc(...) khi người dùng chỉ có quyền đọc.
 * - Phân loại đọc/ghi fail-closed theo metadata JPA (@Modifying, @Lock ghi, @Query select, whitelist tiền tố đọc chuẩn) và cache O(1).
 */
@Aspect
@Component
public class BaoVeTruyCapDbAspect {

    private static final Map<String, String> REPO_BANG = Map.ofEntries(
            Map.entry("CanHoRepository", "can_ho"),
            Map.entry("HoRepository", "ho"),
            Map.entry("NhanKhauRepository", "nhan_khau"),
            Map.entry("BienDongRepository", "bien_dong"),
            Map.entry("TamTruTamVangRepository", "tam_tru_tam_vang"),
            Map.entry("KhoanThuRepository", "khoan_thu"),
            Map.entry("DotDongGopRepository", "dot_dong_gop"),
            Map.entry("KyThuRepository", "ky_thu"),
            Map.entry("KhoanPhaiThuRepository", "khoan_phai_thu"),
            Map.entry("LanNopRepository", "lan_nop"),
            Map.entry("DongGopRepository", "dong_gop"),
            Map.entry("TaiKhoanRepository", "tai_khoan"),
            Map.entry("VaiTroRepository", "vai_tro")
    );

    private final Map<Method, Boolean> boNhoLaGhi = new ConcurrentHashMap<>();

    @Before("execution(* vn.edu.hust.bluemoon..*Repository+.*(..))")
    public void chanGoiLachVaSaiMucQuyen(JoinPoint jp) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return; // Khởi tạo hệ thống / bước đăng nhập chưa có phiên
        }

        String bang = timBang(jp);
        if (bang == null) return;

        boolean laGhi = xacDinhLaGhi(jp);

        // Đi đúng qua DbGateway cho đúng bảng VÀ đúng mức đọc/ghi -> cho qua O(1), không kiểm tra lặp lại
        if (DbGateway.daDuyetCho(bang, laGhi)) {
            return;
        }

        // Ngoại lệ nội bộ (chỉ các truy vấn ĐỌC đếm tổng quan & tra cứu xác thực / vai trò)
        if (!laGhi) {
            String method = jp.getSignature().getName();
            if ("count".equals(method) || "countByTrangThai".equals(method)
                    || ("tai_khoan".equals(bang) && "findByTenDangNhapIgnoreCase".equals(method))
                    || ("vai_tro".equals(bang) && "findByMaVaiTroIgnoreCase".equals(method))) {
                return;
            }
        }

        throw new AccessDeniedException(
                "Bị chặn tại Repository Guard: thao tác " + (laGhi ? "GHI (w)" : "ĐỌC (r)")
                        + " trên bảng '" + bang + "' không khớp cổng DbGateway đã duyệt");
    }

    private boolean xacDinhLaGhi(JoinPoint jp) {
        if (!(jp.getSignature() instanceof MethodSignature sig)) {
            return true; // fail-closed
        }
        return boNhoLaGhi.computeIfAbsent(sig.getMethod(), BaoVeTruyCapDbAspect::phanTichLaGhi);
    }

    static boolean phanTichLaGhi(Method method) {
        if (AnnotatedElementUtils.hasAnnotation(method, Modifying.class)) {
            return true;
        }
        Lock lock = AnnotatedElementUtils.findMergedAnnotation(method, Lock.class);
        if (lock != null && (lock.value() == LockModeType.PESSIMISTIC_WRITE
                || lock.value() == LockModeType.PESSIMISTIC_FORCE_INCREMENT)) {
            return true;
        }
        Query query = AnnotatedElementUtils.findMergedAnnotation(method, Query.class);
        if (query != null && !query.value().isBlank()) {
            String jpql = query.value().stripLeading().toLowerCase(Locale.ROOT);
            return !jpql.startsWith("select");
        }
        String ten = method.getName();
        boolean laDocChuan = ten.startsWith("find") || ten.startsWith("exists")
                || ten.startsWith("count") || ten.startsWith("get")
                || ten.startsWith("read") || ten.startsWith("query")
                || ten.startsWith("stream");
        return !laDocChuan;
    }

    private static String timBang(JoinPoint jp) {
        String bang = REPO_BANG.get(jp.getSignature().getDeclaringType().getSimpleName());
        if (bang != null) return bang;
        for (Class<?> iface : jp.getTarget().getClass().getInterfaces()) {
            bang = REPO_BANG.get(iface.getSimpleName());
            if (bang != null) return bang;
        }
        return null;
    }
}
