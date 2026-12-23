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
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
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
public class ThuLaiKhiDeadlockAspect {

    static final int SO_LAN_TOI_DA = 3;
    /** Mã SQLState chuẩn cho giao dịch bị hủy vì deadlock, giống nhau ở H2 và MySQL. */
    private static final String DEADLOCK = "40001";
    /** Driver MySQL gắn cùng SQLState cho lỗi hết giờ chờ khóa. Không thử lại, nếu không người dùng phải chờ gấp ba. */
    private static final int MYSQL_HET_GIO_CHO_KHOA = 1205;
    private static final Pattern BANG_TRONG_SQL = Pattern.compile("(?i)\\b(?:from|into|update)\\s+(\\w+)");
    private static final Logger log = LoggerFactory.getLogger(ThuLaiKhiDeadlockAspect.class);

    private final Map<Method, List<String>> boNhoBangGhi = new ConcurrentHashMap<>();
    private final DieuTietDeadlock dieuTiet;

    public ThuLaiKhiDeadlockAspect(DieuTietDeadlock dieuTiet) {
        this.dieuTiet = dieuTiet;
    }

    @Around("within(vn.edu.hust.bluemoon..service..*)"
            + " && (@annotation(vn.edu.hust.bluemoon.cauhinh.db.BangGhiBoSung)"
            + " || @within(vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen)"
            + " || @annotation(vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen))")
    public Object chay(ProceedingJoinPoint jp) throws Throwable {
        // Đang trong giao dịch của hàm ngoài: chỉ hàm ngoài cùng mới được chạy lại cả khối.
        if (TransactionSynchronizationManager.isActualTransactionActive()) return motThaoTac(jp);
        List<String> bangGhi = boNhoBangGhi.computeIfAbsent(((MethodSignature) jp.getSignature()).getMethod(),
                ThuLaiKhiDeadlockAspect::docBangGhi);
        // Rollback không thu hồi được những dòng đã gửi ra HTTP. Không phát lại báo cáo.
        if (bangGhi.isEmpty()) return jp.proceed();
        boolean chayLaiKhiTrung = AnnotatedElementUtils.hasAnnotation(((MethodSignature) jp.getSignature()).getMethod(), ChayLaiKhiTrungKhoa.class);
        UuTien uuTien = AnnotatedElementUtils.findMergedAnnotation(((MethodSignature) jp.getSignature()).getMethod(), UuTien.class);
        long tuLuc = System.nanoTime();
        for (int lan = 1; ; lan++) {
            try (var luot = dieuTiet.xepHang(bangGhi, uuTien == null ? 0 : uuTien.value(), tuLuc)) {
                return motThaoTac(jp);
            } catch (RuntimeException e) {
                // Khóa qua EntityManager ném lỗi JPA, qua repository ném DataAccessException: nhận diện bằng mã SQL gốc.
                String ham = jp.getSignature().toShortString();
                if (chayLaiKhiTrung && lan < SO_LAN_TOI_DA && LoiCsdl.trungKhoa(e)) {
                    log.info("{} vừa bị một yêu cầu cùng mã ghi trước, chạy lại để lấy kết quả đó", ham);
                    continue;
                }
                if (!laDeadlock(e)) throw e;
                List<String> bangLoi = bangGapLoi(e, bangGhi);
                dieuTiet.ghiNhan(bangLoi);
                if (lan == SO_LAN_TOI_DA) {
                    log.error("Deadlock tại {} trên {}, đã thử {} lần vẫn không xong", ham, bangLoi, lan);
                    throw e;
                }
                log.warn("Deadlock tại {} trên {}, đã rollback, chạy lại lần {}", ham, bangLoi, lan + 1);
                nghi(lan, e);
            }
        }
    }

    /** Thứ tự khóa được kiểm tra trong phạm vi một thao tác nghiệp vụ. */
    private static Object motThaoTac(ProceedingJoinPoint jp) throws Throwable {
        try (var thaoTac = ThuTuKhoa.batDau()) {
            return jp.proceed();
        }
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
