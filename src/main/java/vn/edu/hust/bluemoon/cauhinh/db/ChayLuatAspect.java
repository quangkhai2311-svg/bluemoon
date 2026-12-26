package vn.edu.hust.bluemoon.cauhinh.db;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.ApplicationContext;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.type.classreading.SimpleMetadataReaderFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.NghiepVuException;

/**
 * Phần chạy của {@link TheoLuat}. Aspect chỉ ghi lại luật nào đang chờ; DbGateway gọi {@link #daGiuDong} khi đã khóa xong để xét,
 * và gọi {@link #phaiDaXet} trước mỗi lệnh ghi, nên không có đường nào ghi dữ liệu mà bỏ qua luật.
 * Nằm trong phần chạy lại khi deadlock, để lần chạy lại xét luật trên dữ liệu mới.
 */
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 25)
class ChayLuatAspect implements SmartInitializingSingleton {

    /** Lấy một thành phần của record từ các dòng đang giữ hoặc tham số của hàm service. */
    private interface Nguon {
        Object lay(DaLay d, Object[] doiSo);
    }

    record MotLuat(Method ham, Luat luat) {
        /** Null khi hợp lệ. */
        String loi(Object boLuat) {
            Object kq = ReflectionUtils.invokeMethod(ham, boLuat);
            return kq instanceof Boolean thoaMan ? (thoaMan ? null : luat.loi()) : (String) kq;
        }
    }

    private record BoLuat(Constructor<?> tao, List<Nguon> nguon, List<MotLuat> luat) {
        void xet(DaLay d, Object[] doiSo) {
            xetHet(BeanUtils.instantiateClass(tao, nguon.stream().map(n -> n.lay(d, doiSo)).toArray()), luat);
        }
    }

    private enum Buoc { CHUA_XET, DANG_XET, DA_XET }

    private static final class DangCho {
        final BoLuat boLuat;
        final Object[] doiSo;
        Buoc buoc = Buoc.CHUA_XET;

        DangCho(BoLuat boLuat, Object[] doiSo) {
            this.boLuat = boLuat;
            this.doiSo = doiSo;
        }
    }

    private static final ThreadLocal<DangCho> DANG_CHO = new ThreadLocal<>();

    private final Map<Method, BoLuat> theoHam = new HashMap<>();
    private final ApplicationContext ctx;

    ChayLuatAspect(ApplicationContext ctx) {
        this.ctx = ctx;
    }

    /** Lập sẵn lúc khởi động, để luật viết sai thì ứng dụng không chạy chứ không đợi tới khi có người bấm. */
    @Override
    public void afterSingletonsInstantiated() {
        for (String ten : ctx.getBeanDefinitionNames()) {
            Class<?> loai = ctx.getType(ten);
            if (loai == null || !loai.getName().startsWith("vn.edu.hust.bluemoon.")) continue;
            for (Method m : ClassUtils.getUserClass(loai).getDeclaredMethods()) {
                TheoLuat t = m.getAnnotation(TheoLuat.class);
                if (t != null) theoHam.put(m, new BoLuat(taoCua(t.value()), nguonCua(t.value(), m), luatCua(t.value())));
            }
        }
    }

    @Around("@annotation(vn.edu.hust.bluemoon.cauhinh.db.TheoLuat)")
    public Object chay(ProceedingJoinPoint jp) throws Throwable {
        DangCho ngoai = DANG_CHO.get();
        DangCho luatDangCho = new DangCho(theoHam.get(((MethodSignature) jp.getSignature()).getMethod()), jp.getArgs());
        DANG_CHO.set(luatDangCho);
        try {
            Object kq = jp.proceed();
            if (luatDangCho.buoc != Buoc.DA_XET) throw new IllegalStateException(jp.getSignature().toShortString() + " có @TheoLuat nhưng không gọi db.lay");
            return kq;
        } finally {
            if (ngoai == null) DANG_CHO.remove();
            else DANG_CHO.set(ngoai);
        }
    }

    /** Luật xét một lần, ở lần {@code db.lay} đầu tiên của thao tác. */
    static void daGiuDong(DaLay d) {
        DangCho luatDangCho = DANG_CHO.get();
        if (luatDangCho == null || luatDangCho.buoc == Buoc.DA_XET) return;
        if (luatDangCho.buoc == Buoc.DANG_XET) throw new IllegalStateException("Luật không được gọi db.lay");
        luatDangCho.buoc = Buoc.DANG_XET;
        luatDangCho.boLuat.xet(d, luatDangCho.doiSo);
        luatDangCho.buoc = Buoc.DA_XET;
    }

    /** Từ chối lệnh ghi khi luật chưa xét xong; nhờ vậy chính luật cũng không ghi được. */
    static void phaiDaXet() {
        DangCho luatDangCho = DANG_CHO.get();
        if (luatDangCho != null && luatDangCho.buoc != Buoc.DA_XET) throw new IllegalStateException("Phải gọi db.lay để xét @TheoLuat trước khi ghi");
    }

    static void xetHet(Object boLuat, List<MotLuat> luat) {
        Map<String, String> loi = new LinkedHashMap<>();
        for (MotLuat l : luat) {
            String cauBaoLoi = l.loi(boLuat);
            if (cauBaoLoi == null) continue;
            if (l.luat().khongTimThay()) throw new KhongTimThayException(cauBaoLoi);
            loi.putIfAbsent(l.luat().truong(), cauBaoLoi);
            if (l.luat().chan()) break;
        }
        if (!loi.isEmpty()) throw new NghiepVuException(loi);
    }

    private static Constructor<?> taoCua(Class<? extends Record> boLuat) {
        Constructor<?> c = boLuat.getDeclaredConstructors()[0];
        ReflectionUtils.makeAccessible(c);
        return c;
    }

    private List<Nguon> nguonCua(Class<? extends Record> boLuat, Method ham) {
        return Stream.of(boLuat.getRecordComponents()).map(c -> nguonCua(boLuat, c, ham)).toList();
    }

    private Nguon nguonCua(Class<?> boLuat, RecordComponent c, Method ham) {
        if (c.getType() == DaLay.class) return (d, doiSo) -> d;
        Parameter[] thamSo = ham.getParameters();
        for (int i = 0; i < thamSo.length; i++) {
            int viTri = i;
            if (thamSo[i].getName().equals(c.getName()) && thamSo[i].getType() == c.getType()) return (d, doiSo) -> doiSo[viTri];
        }
        Object bean = ctx.getBeanProvider(c.getType()).getIfUnique();
        if (bean == null) {
            throw loi(boLuat, "'" + c.getName() + "' không phải tham số cùng tên, cùng kiểu của " + ham + ", cũng không phải bean");
        }
        return (d, doiSo) -> bean;
    }

    /** Luật của các interface mà record cài đặt (kể cả interface cha, cha trước con) đứng trước, rồi tới luật của record, đúng thứ tự viết trong file. */
    static List<MotLuat> luatCua(Class<? extends Record> boLuat) {
        List<MotLuat> kq = new ArrayList<>();
        Set<Class<?>> interfaces = new LinkedHashSet<>();
        gomInterface(boLuat, interfaces);
        for (Class<?> i : interfaces) kq.addAll(luatKhaiO(i));
        kq.addAll(luatKhaiO(boLuat));
        if (kq.isEmpty()) throw loi(boLuat, "không có hàm @Luat nào");
        return List.copyOf(kq);
    }

    private static void gomInterface(Class<?> lop, Set<Class<?>> kq) {
        for (Class<?> i : lop.getInterfaces()) {
            gomInterface(i, kq);
            kq.add(i);
        }
    }

    private static List<MotLuat> luatKhaiO(Class<?> lop) {
        // Reflection không giữ thứ tự hàm; đọc file .class thì có, cũng là cách Spring xếp thứ tự các @Bean.
        try {
            return new SimpleMetadataReaderFactory(lop.getClassLoader()).getMetadataReader(lop.getName()).getAnnotationMetadata()
                    .getAnnotatedMethods(Luat.class.getName()).stream().map(m -> motLuat(lop, m.getMethodName())).toList();
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được " + lop, e);
        }
    }

    private static MotLuat motLuat(Class<?> lop, String ten) {
        Method m = ReflectionUtils.findMethod(lop, ten);
        if (m == null) throw loi(lop, ten + " có @Luat thì không được có tham số");
        Luat l = m.getAnnotation(Luat.class);
        boolean coCauBao = !l.loi().isBlank();
        if (m.getReturnType() != (coCauBao ? boolean.class : String.class)) {
            throw loi(lop, ten + " phải trả boolean kèm loi, hoặc trả String và không đặt loi");
        }
        ReflectionUtils.makeAccessible(m);
        return new MotLuat(m, l);
    }

    private static IllegalStateException loi(Class<?> lop, String lyDo) {
        return new IllegalStateException(lop.getName() + ": " + lyDo);
    }
}
