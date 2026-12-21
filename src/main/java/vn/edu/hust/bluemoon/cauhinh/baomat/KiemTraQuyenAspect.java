package vn.edu.hust.bluemoon.cauhinh.baomat;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.Order;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Aspect kiểm tra {@link YeuCauQuyen} trước khi vào Service/Controller (chạy trước {@code @Transactional}
 * để từ chối sớm mà không mở kết nối CSDL). Danh sách quyền suy từ Entity được cache vĩnh viễn O(1).
 */
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class KiemTraQuyenAspect {

    private static final String[] RONG = new String[0];

    // Cache vĩnh viễn theo vòng đời JVM (không TTL, không evict — chỉ giải phóng khi tắt hệ thống để cập nhật)
    private final Map<Method, String[]> boNhoQuyen = new ConcurrentHashMap<>();

    private final BoKiemTraQuyen quyen;

    public KiemTraQuyenAspect(BoKiemTraQuyen quyen) {
        this.quyen = quyen;
    }

    @Before("@within(vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen) || @annotation(vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen)")
    public void kiemTra(JoinPoint jp) {
        if (!(jp.getSignature() instanceof MethodSignature sig)) {
            return;
        }
        String[] dsQuyen = boNhoQuyen.computeIfAbsent(sig.getMethod(), m -> phanTich(m, jp.getTarget().getClass()));
        if (dsQuyen.length == 0) {
            return;
        }
        if (!quyen.choPhep(dsQuyen)) {
            throw new AccessDeniedException("Không có quyền thực hiện thao tác này");
        }
    }

    private static String[] phanTich(Method method, Class<?> targetClass) {
        YeuCauQuyen ann = AnnotatedElementUtils.findMergedAnnotation(method, YeuCauQuyen.class);
        if (ann == null) {
            ann = AnnotatedElementUtils.findMergedAnnotation(targetClass, YeuCauQuyen.class);
        }
        if (ann == null) {
            return RONG;
        }
        List<String> ds = new ArrayList<>();
        for (Class<? extends ThucThe> e : ann.doc()) ds.add(BangEntity.tenBang(e) + ":r");
        for (Class<? extends ThucThe> e : ann.ghi()) ds.add(BangEntity.tenBang(e) + ":w");
        for (Class<? extends ThucThe> e : ann.xuat()) ds.add(BangEntity.tenBang(e) + ":e");
        for (Class<? extends ThucThe> e : ann.ghiXuat()) ds.add(BangEntity.tenBang(e) + ":we");
        return ds.toArray(String[]::new);
    }
}
