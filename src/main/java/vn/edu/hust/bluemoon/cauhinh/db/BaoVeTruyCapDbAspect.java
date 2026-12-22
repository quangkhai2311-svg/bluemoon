package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.LockModeType;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.ResolvableType;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Hàng rào chống đi lách & kiểm chứng đọc/ghi (Anti-Bypass + Read/Write Guard) trên tầng Repository:
 * - Mọi lệnh truy cập CSDL nghiệp vụ bắt buộc đi qua DbGateway đúng bảng (@Table trên Entity) VÀ đúng loại đọc/ghi.
 * - Tự suy ra tên bảng trực tiếp từ generic Entity của Spring Data Repository + @Table(name = "...") và cache vĩnh viễn O(1).
 * - Chặn cả 3 lỗi: gọi thẳng Repository ngoài DbGateway, gọi chéo bảng khác, hoặc đặt nhầm lệnh GHI (save/delete/khoa/@Modifying)
 *   bên trong db.doc(...) khi người dùng chỉ có quyền đọc.
 * - Phân loại đọc/ghi fail-closed theo metadata JPA (@Modifying, @Lock ghi, @Query select, whitelist tiền tố đọc chuẩn) và cache O(1).
 */
@Aspect
@Component
public class BaoVeTruyCapDbAspect {

    private static final String KHONG_PHAI_BANG = "";
    private static final ThreadLocal<Integer> DOC_HE_THONG = ThreadLocal.withInitial(() -> 0);

    // Cache vĩnh viễn theo vòng đời JVM (không TTL, không evict — chỉ giải phóng khi tắt hệ thống để cập nhật)
    private final Map<Method, Boolean> boNhoLaGhi = new ConcurrentHashMap<>();
    private final Map<Class<?>, String> boNhoBang = new ConcurrentHashMap<>();

    private final Map<Method, Boolean> boNhoCoKhoa = new ConcurrentHashMap<>();
    private final ThuTuKhoa thuTuKhoa;

    public BaoVeTruyCapDbAspect(ThuTuKhoa thuTuKhoa) {
        this.thuTuKhoa = thuTuKhoa;
    }

    static boolean dangDocHeThong() {
        return DOC_HE_THONG.get() > 0;
    }

    @Around("@annotation(vn.edu.hust.bluemoon.cauhinh.db.DocHeThong)")
    public Object choPhepDocHeThong(ProceedingJoinPoint pjp) throws Throwable {
        DOC_HE_THONG.set(DOC_HE_THONG.get() + 1);
        try {
            return pjp.proceed();
        } finally {
            int con = DOC_HE_THONG.get() - 1;
            if (con <= 0) DOC_HE_THONG.remove();
            else DOC_HE_THONG.set(con);
        }
    }

    @Before("execution(* vn.edu.hust.bluemoon..*Repository+.*(..)) || @within(vn.edu.hust.bluemoon.cauhinh.db.BangJdbc)")
    public void chanGoiLachVaSaiMucQuyen(JoinPoint jp) {
        // JDBC không có metadata truy vấn JPA. Luôn yêu cầu phạm vi ghi, kể cả khi khởi tạo.
        BangJdbc jdbc = AnnotatedElementUtils.findMergedAnnotation(jp.getTarget().getClass(), BangJdbc.class);
        if (jdbc != null) {
            if (!DbGateway.daDuyetCho(BangEntity.tenBang(jdbc.value()), true)) {
                throw new AccessDeniedException("Thao tác JDBC phải qua DbGateway đúng bảng và mức ghi");
            }
            return;
        }
        String bang = timBang(jp);
        if (bang == null) throw new AccessDeniedException("Không xác định được bảng của Repository");

        boolean laGhi = xacDinhLaGhi(jp);

        // Đi đúng qua DbGateway cho đúng bảng VÀ đúng mức đọc/ghi -> cho qua O(1), không kiểm tra lặp lại
        if (DbGateway.daDuyetCho(bang, laGhi)) {
            // Truy vấn khóa cả nhóm dòng nằm ở repository, cũng phải theo đúng thứ tự khóa.
            if (coKhoa(jp)) thuTuKhoa.sapKhoa(bang);
            return;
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

    private boolean coKhoa(JoinPoint jp) {
        return jp.getSignature() instanceof MethodSignature sig && boNhoCoKhoa.computeIfAbsent(sig.getMethod(),
                m -> AnnotatedElementUtils.hasAnnotation(m, Modifying.class) || AnnotatedElementUtils.hasAnnotation(m, Lock.class));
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

    private String timBang(JoinPoint jp) {
        Class<?> targetClass = jp.getTarget().getClass();
        String bang = boNhoBang.computeIfAbsent(targetClass, BaoVeTruyCapDbAspect::phanTichTenBang);
        return KHONG_PHAI_BANG.equals(bang) ? null : bang;
    }

    private static String phanTichTenBang(Class<?> repoClass) {
        Class<?> entityClass = ResolvableType.forClass(repoClass).as(Repository.class).getGeneric(0).resolve();
        if (entityClass == null) {
            for (Class<?> iface : repoClass.getInterfaces()) {
                entityClass = ResolvableType.forClass(iface).as(Repository.class).getGeneric(0).resolve();
                if (entityClass != null) break;
            }
        }
        if (entityClass == null || !ThucThe.class.isAssignableFrom(entityClass)) {
            return KHONG_PHAI_BANG;
        }
        return BangEntity.tenBang(entityClass.asSubclass(ThucThe.class));
    }
}
