package vn.edu.hust.bluemoon.cauhinh.db;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    private static final Pattern BANG_TRONG_SQL = Pattern.compile("(?i)\\b(?:from|into|update)\\s+(\\w+)");
    private static final Logger log = LoggerFactory.getLogger(ThuLaiKhiDeadlockAspect.class);

    private final Map<Method, List<String>> boNhoBangGhi = new ConcurrentHashMap<>();
    private final KinhNghiem.DungChung dungChung = new KinhNghiem.DungChung(System::nanoTime);
    private final Map<Method, KinhNghiem> theoHam = new ConcurrentHashMap<>();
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
        if (TransactionSynchronizationManager.isActualTransactionActive()) return motThaoTac(jp, null, false, null, null, Set.of());
        Method method = ((MethodSignature) jp.getSignature()).getMethod();
        List<String> bangGhi = boNhoBangGhi.computeIfAbsent(method,
                ThuLaiKhiDeadlockAspect::docBangGhi);
        // Rollback không thu hồi được những dòng đã gửi ra HTTP. Không phát lại báo cáo.
        if (bangGhi.isEmpty()) return jp.proceed();
        UuTien uuTien = AnnotatedElementUtils.findMergedAnnotation(method, UuTien.class);
        int diem = uuTien == null ? 0 : uuTien.value();
        KeHoachTranhChap keHoachHam = keHoach.get(method);
        String nhom = keHoachHam == null ? null : keHoachHam.nhom(jp.getArgs());
        LichSuTranhChap lichSu = nhom == null ? null : dieuTiet.lichSu(nhom);
        KinhNghiem kinhNghiem = theoHam.computeIfAbsent(method, k -> new KinhNghiem(dungChung));
        boolean sauDeadlock = false;
        Set<String> bangXungDot = new HashSet<>();
        long tuLuc = System.nanoTime();
        for (int lan = 1; ; lan++) {
            // Retry giữ mốc ban đầu và luôn vào hàng theo ID, kể cả khi chưa đủ mẫu.
            DieuTietDeadlock.Luot luot = nhom == null ? dieuTiet.xepHang(bangGhi, diem, tuLuc)
                    : lan > 1 || lichSu.canCho(keHoachHam.coSo(), diem) ? dieuTiet.xepTheoId(nhom, diem, tuLuc)
                    : DieuTietDeadlock.KHONG_XEP_HANG;
            try (luot) {
                boolean themCha = sauDeadlock && nhom != null && keHoachHam.themMotCha() && lichSu.choPhepThemCha();
                return motThaoTac(jp, lichSu, themCha, bangGhi, kinhNghiem, bangXungDot);
            } catch (RuntimeException e) {
                // Khóa qua EntityManager ném lỗi JPA, qua repository ném DataAccessException: nhận diện bằng mã SQL gốc.
                String ham = jp.getSignature().toShortString();
                // Hàm đã hỏi "có ai dùng mã này chưa" mà vẫn trùng thì người kia vừa ghi xong; chạy lại sẽ thấy dòng đó và trả lời cho đúng.
                if (lan < SO_LAN_TOI_DA && LoiCsdl.trungKhoa(e)) {
                    log.info("{} vừa bị một yêu cầu cùng mã ghi trước, chạy lại để lấy kết quả đó", ham);
                    continue;
                }
                // Xung đột cũng là hai thao tác giẫm lên nhau và đã rollback sạch, nên xử lý chung một đường với deadlock.
                boolean vuaMatDong = LoiCsdl.dongVuaBiXoa(e);
                boolean xungDot = e instanceof XungDotException || vuaMatDong;
                if (!xungDot && !LoiCsdl.deadlock(e)) throw e;
                String loai = xungDot ? "Xung đột (" + e.getMessage() + ")" : "Deadlock";
                List<String> bangLoi = e instanceof XungDotException x ? x.bang() : bangGapLoi(e, bangGhi);
                dieuTiet.biHuy(nhom, bangLoi, xungDot);
                if (lan == SO_LAN_TOI_DA) {
                    log.error("{} tại {} trên {}, đã thử {} lần vẫn không xong", loai, ham, bangLoi, lan);
                    throw e;
                }
                log.warn("{} tại {} trên {}, đã rollback, chạy lại lần {}", loai, ham, bangLoi, lan + 1);
                sauDeadlock = !xungDot;
                if (xungDot) bangXungDot.addAll(bangLoi);
                // Lần cuối thì không để bảng nào khác chen vào nữa, dù các lần trước hỏng vì xung đột hay deadlock.
                if (lan + 1 == SO_LAN_TOI_DA) bangXungDot.addAll(kinhNghiem.bangDocKhongGiu());
                nghi(lan, e);
            }
        }
    }

    /** Thứ tự khóa được kiểm tra trong phạm vi một thao tác nghiệp vụ. */
    private static Object motThaoTac(ProceedingJoinPoint jp, LichSuTranhChap lichSu, boolean themCha, List<String> bangGhi, KinhNghiem kinhNghiem,
                                     Set<String> bangXungDot) throws Throwable {
        try (var thaoTac = ThuTuKhoa.batDau()) {
            if (thaoTac == null || bangGhi == null) return jp.proceed();
            thaoTac.theo(bangGhi, kinhNghiem);
            thaoTac.tungXungDot(bangXungDot);
            if (themCha) thaoTac.batKhoaBoSung();
            try {
                Object kq = jp.proceed();
                if (lichSu != null) lichSu.ghi(false, thaoTac.soDongDaKhoa());
                return kq;
            } catch (RuntimeException e) {
                // Không coi lỗi nhập liệu, bản ghi cũ hay gửi trùng mã là deadlock.
                if (LoiCsdl.deadlock(e) || LoiCsdl.hetGioChoKhoa(e) || e instanceof XungDotException) {
                    thaoTac.ghiNhanHong();
                    if (lichSu != null) lichSu.ghi(true, thaoTac.soDongDaKhoa());
                }
                throw e;
            }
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
}
