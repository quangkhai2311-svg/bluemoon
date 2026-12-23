package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.reflect.Method;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.ApplicationContext;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.util.ClassUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.LoiCsdl;

/**
 * Phục hồi sau deadlock: CSDL đã chọn một giao dịch để rollback toàn bộ, nên chạy lại từ đầu là an toàn.
 * Bọc ngoài {@code @Transactional} để mỗi lần chạy là một giao dịch mới. Cache và sự kiện live chỉ phát sau commit
 * nên lần bị rollback không để lại dấu vết.
 */
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class ThuLaiKhiDeadlockAspect implements SmartInitializingSingleton {

    static final int SO_LAN_TOI_DA = 3;
    /** Mã SQLState chuẩn cho giao dịch bị hủy vì deadlock, giống nhau ở H2 và MySQL. */
    private static final String DEADLOCK = "40001";
    /** Driver MySQL gắn cùng SQLState cho lỗi hết giờ chờ khóa. Không thử lại, nếu không người dùng phải chờ gấp ba. */
    private static final int MYSQL_HET_GIO_CHO_KHOA = 1205;
    private static final Pattern BANG_TRONG_SQL = Pattern.compile("(?i)\\b(?:from|into|update)\\s+(\\w+)");
    private static final Logger log = LoggerFactory.getLogger(ThuLaiKhiDeadlockAspect.class);

    private final Map<Method, List<String>> boNhoBangGhi = new ConcurrentHashMap<>();
    private final Map<Method, KeHoachTranhChap> keHoach = new ConcurrentHashMap<>();
    private final DieuTietDeadlock dieuTiet;
    private final ApplicationContext ctx;
    private final ThuTuKhoa thuTu;

    public ThuLaiKhiDeadlockAspect(DieuTietDeadlock dieuTiet, ApplicationContext ctx, ThuTuKhoa thuTu) {
        this.dieuTiet = dieuTiet;
        this.ctx = ctx;
        this.thuTu = thuTu;
    }

    @Override
    public void afterSingletonsInstantiated() {
        for (String ten : ctx.getBeanNamesForAnnotation(Service.class)) {
            Class<?> loai = ctx.getType(ten);
            if (loai == null) continue;
            for (Method m : ClassUtils.getUserClass(loai).getDeclaredMethods()) {
                if (m.isAnnotationPresent(DieuTietTheo.class)) {
                    if (docBangGhi(m).isEmpty()) throw new IllegalStateException("Không có bảng ghi: " + m);
                    keHoach.put(m, KeHoachTranhChap.lap(m, thuTu));
                }
            }
        }
    }

    @Around("within(vn.edu.hust.bluemoon..service..*)"
            + " && (@annotation(vn.edu.hust.bluemoon.cauhinh.db.BangGhiBoSung)"
            + " || @within(vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen)"
            + " || @annotation(vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen))")
    public Object chay(ProceedingJoinPoint jp) throws Throwable {
        // Đang trong giao dịch của hàm ngoài: chỉ hàm ngoài cùng mới được chạy lại cả khối.
        if (TransactionSynchronizationManager.isActualTransactionActive()) return motThaoTac(jp, null, false);
        Method method = ((MethodSignature) jp.getSignature()).getMethod();
        List<String> bangGhi = boNhoBangGhi.computeIfAbsent(method,
                ThuLaiKhiDeadlockAspect::docBangGhi);
        // Rollback không thu hồi được những dòng đã gửi ra HTTP. Không phát lại báo cáo.
        if (bangGhi.isEmpty()) return jp.proceed();
        boolean chayLaiKhiTrung = AnnotatedElementUtils.hasAnnotation(method, ChayLaiKhiTrungKhoa.class);
        UuTien uuTien = AnnotatedElementUtils.findMergedAnnotation(method, UuTien.class);
        int diem = uuTien == null ? 0 : uuTien.value();
        KeHoachTranhChap kh = keHoach.get(method);
        String nhom = kh == null ? null : kh.nhom(jp.getArgs());
        LichSuTranhChap lichSu = nhom == null ? null : dieuTiet.lichSu(nhom);
        boolean sauDeadlock = false;
        long tuLuc = System.nanoTime();
        for (int lan = 1; ; lan++) {
            // Retry giữ mốc ban đầu và luôn vào hàng theo ID, kể cả khi chưa đủ mẫu.
            DieuTietDeadlock.Luot luot = nhom == null ? dieuTiet.xepHang(bangGhi, diem, tuLuc)
                    : lan > 1 || lichSu.canCho(kh.coSo(), diem) ? dieuTiet.xepTheoId(nhom, diem, tuLuc)
                    : DieuTietDeadlock.KHONG_XEP_HANG;
            try (luot) {
                boolean themCha = sauDeadlock && nhom != null && kh.themMotCha() && lichSu.choPhepThemCha();
                return motThaoTac(jp, lichSu, themCha);
            } catch (RuntimeException e) {
                // Khóa qua EntityManager ném lỗi JPA, qua repository ném DataAccessException: nhận diện bằng mã SQL gốc.
                String ham = jp.getSignature().toShortString();
                if (chayLaiKhiTrung && lan < SO_LAN_TOI_DA && LoiCsdl.trungKhoa(e)) {
                    log.info("{} vừa bị một yêu cầu cùng mã ghi trước, chạy lại để lấy kết quả đó", ham);
                    continue;
                }
                if (!laDeadlock(e)) throw e;
                List<String> bangLoi = bangGapLoi(e, bangGhi);
                dieuTiet.biHuy(nhom, bangLoi);
                if (lan == SO_LAN_TOI_DA) {
                    log.error("Deadlock tại {} trên {}, đã thử {} lần vẫn không xong", ham, bangLoi, lan);
                    throw e;
                }
                log.warn("Deadlock tại {} trên {}, đã rollback, chạy lại lần {}", ham, bangLoi, lan + 1);
                sauDeadlock = true;
                nghi(lan, e);
            }
        }
    }

    /** Thứ tự khóa được kiểm tra trong phạm vi một thao tác nghiệp vụ. */
    private static Object motThaoTac(ProceedingJoinPoint jp, LichSuTranhChap lichSu, boolean themCha) throws Throwable {
        try (var thaoTac = ThuTuKhoa.batDau()) {
            if (lichSu == null || thaoTac == null) return jp.proceed();
            if (themCha) thaoTac.batKhoaBoSung();
            try {
                Object kq = jp.proceed();
                lichSu.ghi(false, thaoTac.soDong());
                return kq;
            } catch (RuntimeException e) {
                // Không coi lỗi nhập liệu, bản ghi cũ hay gửi trùng mã là deadlock.
                if (laDeadlock(e) || hetGioKhoa(e)) lichSu.ghi(true, thaoTac.soDong());
                throw e;
            }
        }
    }

    private static boolean hetGioKhoa(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && (sql.getErrorCode() == MYSQL_HET_GIO_CHO_KHOA
                    || sql.getErrorCode() == 50200)) return true; // H2 LOCK_TIMEOUT
        }
        return false;
    }

    /** Chờ ngẫu nhiên, tăng dần, để hai bên không lao vào nhau lần nữa. */
    private static void nghi(int lan, RuntimeException loi) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextInt(20, 80) * (long) lan);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw loi;
        }
    }

    /** Chỉ thao tác ghi mới tham gia. */
    private static List<String> docBangGhi(Method ham) {
        Transactional tx = AnnotatedElementUtils.findMergedAnnotation(ham, Transactional.class);
        if (tx == null) tx = AnnotatedElementUtils.findMergedAnnotation(ham.getDeclaringClass(), Transactional.class);
        if (tx != null && tx.readOnly()) return List.of();

        YeuCauQuyen quyen = AnnotatedElementUtils.findMergedAnnotation(ham, YeuCauQuyen.class);
        if (quyen == null) quyen = AnnotatedElementUtils.findMergedAnnotation(ham.getDeclaringClass(), YeuCauQuyen.class);
        BangGhiBoSung boSung = AnnotatedElementUtils.findMergedAnnotation(ham, BangGhiBoSung.class);
        var bang = Stream.<String>builder();
        if (quyen != null) {
            for (var lop : quyen.ghi()) bang.add(BangEntity.tenBang(lop));
            for (var lop : quyen.ghiXuat()) bang.add(BangEntity.tenBang(lop));
        }
        if (boSung != null) {
            for (var lop : boSung.value()) bang.add(BangEntity.tenBang(lop));
        }
        return bang.build().distinct().toList();
    }

    /** Bảng trong câu SQL bị hủy; không đọc được thì tính cho mọi bảng thao tác này ghi. */
    private static List<String> bangGapLoi(Throwable e, List<String> bangGhi) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            Matcher m = BANG_TRONG_SQL.matcher(String.valueOf(t.getMessage()));
            while (m.find()) {
                if (bangGhi.contains(m.group(1).toLowerCase())) return List.of(m.group(1).toLowerCase());
            }
        }
        return bangGhi;
    }

    private static boolean laDeadlock(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && DEADLOCK.equals(sql.getSQLState())
                    && sql.getErrorCode() != MYSQL_HET_GIO_CHO_KHOA) {
                return true;
            }
        }
        return false;
    }
}
