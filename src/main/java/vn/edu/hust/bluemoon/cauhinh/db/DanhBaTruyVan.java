package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.ResolvableType;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.RegexPatternTypeFilter;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Nối câu hỏi của service với hàm repository trả lời, lập một lần lúc khởi động. Nhờ nó service không biết có repository,
 * còn thêm bảng mới không phải sửa DbGateway. Câu hỏi không ai trả lời, có hai nơi trả lời, lệch kiểu, hoặc
 * {@link CauHoi} mà lại ghi dữ liệu đều làm ứng dụng dừng ngay lúc khởi động.
 */
@Component
class DanhBaTruyVan {

    /** Một hàm repository và cách lấy tham số từ record. */
    record CachTraLoi(Object kho, Method ham, Class<? extends ThucThe> bang, boolean ghi, Method[] thanhPhan) {
        Object chay(Object cauHoi) {
            Object[] thamSo = new Object[thanhPhan.length];
            for (int i = 0; i < thamSo.length; i++) thamSo[i] = ReflectionUtils.invokeMethod(thanhPhan[i], cauHoi);
            return ReflectionUtils.invokeMethod(ham, kho, thamSo);
        }
    }

    /** Repository của một bảng, kèm các quan hệ mà {@code findById} khai nạp cùng. */
    private record KhoCuaBang(JpaRepository<ThucThe, Long> kho, List<String> napKem) {}

    private final Map<Class<?>, CachTraLoi> theoCauHoi = new HashMap<>();
    private final Map<Class<?>, KhoCuaBang> theoBang = new HashMap<>();

    @SuppressWarnings("unchecked")
    DanhBaTruyVan(ApplicationContext ctx) {
        for (Object kho : ctx.getBeansOfType(JpaRepository.class).values()) {
            for (Class<?> loaiKho : ClassUtils.getAllInterfacesForClass(kho.getClass())) {
                Class<?> bang = ResolvableType.forClass(loaiKho).as(Repository.class).getGeneric(0).resolve();
                if (bang == null || !ThucThe.class.isAssignableFrom(bang)) continue;
                theoBang.put(bang, new KhoCuaBang((JpaRepository<ThucThe, Long>) kho, napKem(loaiKho)));
                them(theoCauHoi, kho, loaiKho, bang.asSubclass(ThucThe.class), false);
            }
        }
        for (Object kho : ctx.getBeansWithAnnotation(BangJdbc.class).values()) {
            Class<?> loaiKho = AopUtils.getTargetClass(kho);
            them(theoCauHoi, kho, loaiKho, AnnotatedElementUtils.findMergedAnnotation(loaiKho, BangJdbc.class).value(), true);
        }
        phaiCoNguoiTraLoi(theoCauHoi.keySet(), moiCauHoi());
    }

    private static final Pattern NAP_KEM = Pattern.compile("(?i)\\bfetch\\b");

    static void them(Map<Class<?>, CachTraLoi> danhBa, Object kho, Class<?> loaiKho, Class<? extends ThucThe> bang, boolean jdbc) {
        for (Method ham : loaiKho.getMethods()) {
            TraLoi traLoi = ham.getAnnotation(TraLoi.class);
            if (traLoi == null || ham.isBridge()) continue;
            chiKhoaBangChinh(traLoi.value(), ham);
            boolean ghi = jdbc || BaoVeTruyCapDbAspect.phanTichLaGhi(ham);
            CachTraLoi cu = danhBa.put(traLoi.value(), new CachTraLoi(kho, ham, bang, ghi, khop(traLoi.value(), ham, ghi)));
            if (cu != null) throw loi(traLoi.value(), "có hai nơi trả lời: " + cu.ham() + " và " + ham);
        }
    }

    /**
     * Câu khóa mà nạp kèm bảng khác thì trên MySQL chỉ bảng chính bị khóa ("for share of h1_0"), nhưng Hibernate vẫn ghi nhận dòng nạp kèm
     * là đã khóa, nên không gì phía sau phát hiện được. H2 khóa cả hai nên test trên H2 cũng không thấy.
     */
    private static void chiKhoaBangChinh(Class<?> cauHoi, Method ham) {
        if (!ham.isAnnotationPresent(Lock.class)) return;
        Query q = ham.getAnnotation(Query.class);
        if (ham.isAnnotationPresent(EntityGraph.class) || q != null && NAP_KEM.matcher(q.value()).find()) {
            throw loi(cauHoi, "vừa khóa vừa nạp kèm bảng khác ở " + ham + ", hãy tách thành hai câu, mỗi câu khóa một bảng");
        }
    }

    private static Method[] khop(Class<? extends Record> cauHoi, Method ham, boolean ghi) {
        Class<?> vaiTro = ghi ? Lenh.class : CauHoi.class;
        ResolvableType kieu = ResolvableType.forClass(cauHoi).as(vaiTro);
        if (kieu == ResolvableType.NONE) {
            throw loi(cauHoi, "phải là " + vaiTro.getSimpleName() + " vì " + ham + (ghi ? " làm đổi dữ liệu" : " chỉ đọc"));
        }
        RecordComponent[] thanhPhan = cauHoi.getRecordComponents();
        Type[] kieuCanCo = Stream.of(thanhPhan).map(RecordComponent::getGenericType).toArray(Type[]::new);
        if (!Arrays.equals(kieuCanCo, ham.getGenericParameterTypes())) throw loi(cauHoi, "lệch tham số với " + ham.toGenericString());
        if (!boc(ham.getGenericReturnType()).equals(kieu.getGeneric(0).getType())) {
            throw loi(cauHoi, "lệch kiểu trả về với " + ham.toGenericString());
        }
        return Stream.of(thanhPhan).map(RecordComponent::getAccessor).peek(ReflectionUtils::makeAccessible).toArray(Method[]::new);
    }

    private static Type boc(Type t) {
        return t instanceof Class<?> c ? ClassUtils.resolvePrimitiveIfNecessary(c) : t;
    }

    static void phaiCoNguoiTraLoi(Collection<Class<?>> daCo, Collection<Class<?>> cauHoiCanCo) {
        for (Class<?> c : cauHoiCanCo) if (!daCo.contains(c)) throw loi(c, "chưa có hàm repository nào ghi @TraLoi");
    }

    private static List<Class<?>> moiCauHoi() {
        var quet = new ClassPathScanningCandidateComponentProvider(false);
        quet.addIncludeFilter(new RegexPatternTypeFilter(Pattern.compile(".*\\.truyvan\\..*")));
        return quet.findCandidateComponents("vn.edu.hust.bluemoon").stream()
                .<Class<?>>map(b -> ClassUtils.resolveClassName(b.getBeanClassName(), null))
                .filter(c -> CauHoi.class.isAssignableFrom(c) || Lenh.class.isAssignableFrom(c)).toList();
    }

    private static List<String> napKem(Class<?> loaiKho) {
        Method findById = ReflectionUtils.findMethod(loaiKho, "findById", Long.class);
        EntityGraph g = findById == null ? null : findById.getAnnotation(EntityGraph.class);
        return g == null ? List.of() : List.of(g.attributePaths());
    }

    private static IllegalStateException loi(Class<?> cauHoi, String lyDo) {
        return new IllegalStateException(cauHoi.getSimpleName() + ": " + lyDo);
    }

    CachTraLoi cua(Object cauHoi) {
        CachTraLoi c = theoCauHoi.get(cauHoi.getClass());
        if (c == null) throw loi(cauHoi.getClass(), "chưa có hàm repository nào ghi @TraLoi");
        return c;
    }

    @SuppressWarnings("unchecked")
    <T extends ThucThe> JpaRepository<T, Long> kho(Class<T> bang) {
        return (JpaRepository<T, Long>) (JpaRepository<?, Long>) theoBang(bang).kho();
    }

    List<String> napKemCua(Class<? extends ThucThe> bang) {
        return theoBang(bang).napKem();
    }

    private KhoCuaBang theoBang(Class<? extends ThucThe> bang) {
        KhoCuaBang k = theoBang.get(bang);
        if (k == null) throw new IllegalStateException("Bảng " + bang.getSimpleName() + " chưa có repository");
        return k;
    }
}
