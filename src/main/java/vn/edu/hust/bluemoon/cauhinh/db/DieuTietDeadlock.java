package vn.edu.hust.bluemoon.cauhinh.db;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Với @DieuTietTheo, cửa sổ theo ID quyết định xếp hàng; Redis phối hợp lượt cùng ID giữa các máy.
 * Các thao tác không có ID vẫn dùng tần suất theo bảng:
 * <ul>
 *   <li>Hiếm: phát hiện và phục hồi. Cứ chạy song song, gặp deadlock thì chạy lại.</li>
 *   <li>Thường xuyên: ngăn từ đầu. Các thao tác ghi bảng đó xếp hàng TRƯỚC khi mở giao dịch.</li>
 * </ul>
 * Điểm = trung bình có trọng số của số deadlock mỗi giờ trong 1, 12 và 24 giờ gần nhất, giống tải trung bình 1/5/15 phút
 * của Unix. Ngưỡng bật cao hơn ngưỡng tắt để không bật tắt liên tục.
 * <p>Tần suất deadlock quyết định khi nào xếp hàng; {@link UuTien} quyết định ai đi trước trong hàng.
 * <p>Chạy cụm thì {@link DieuTietCum} báo deadlock cho các máy cùng đếm và thêm một lượt chung sau hàng đợi của từng máy.
 * Chỉ là tối ưu: tính đúng vẫn do khóa của CSDL bảo đảm.
 */
@Component
public class DieuTietDeadlock {

    private record CuaSo(int gio, double trongSo) { }

    private static final List<CuaSo> CUA_SO = List.of(new CuaSo(1, 0.5), new CuaSo(12, 0.3), new CuaSo(24, 0.2));
    /** Đơn vị: deadlock mỗi giờ. */
    static final double NGUONG_BAT = 3;
    static final double NGUONG_TAT = 1;
    private static final int SO_MOC_TOI_DA = 1000;
    private static final long CHO_TOI_DA_MS = 3000;
    /** Chờ thêm chừng này thì được một điểm ưu tiên. */
    static final long MS_MOI_DIEM = 100;
    private static final Logger log = LoggerFactory.getLogger(DieuTietDeadlock.class);

    /** Lượt đang giữ, đóng lại để nhường người sau. */
    public interface Luot extends AutoCloseable {
        @Override
        void close();
    }

    static final Luot KHONG_XEP_HANG = () -> { };

    private static final class Bang {
        final Deque<Instant> cacLanDeadlock = new ArrayDeque<>();
        final HangDoiUuTien hang = new HangDoiUuTien();
        boolean xepHang;
    }

    private final LongAdder deadlock = new LongAdder();
    private final LongAdder xungDot = new LongAdder();

    /** Đếm một lần cho mỗi giao dịch bị hủy trên máy này, kể cả khi retry thành công. */
    public long soDeadlock() {
        return deadlock.sum();
    }

    /** Số lần rollback vì dữ liệu đã đọc bị người khác đổi trước khi ghi. */
    public long soXungDot() {
        return xungDot.sum();
    }

    void biHuy(String nhom, List<String> bang, boolean laXungDot) {
        (laXungDot ? xungDot : deadlock).increment();
        if (nhom == null) ghiNhan(bang);
    }

    // Lịch sử cục bộ có giới hạn. Tách hàng đang giữ để cache bị loại không tạo hai hàng cho một ID.
    private final Cache<String, LichSuTranhChap> lichSu = Caffeine.newBuilder()
            .maximumSize(8192).expireAfterAccess(Duration.ofMinutes(10)).build();
    private final Map<String, LuotNhom> dangCho = new ConcurrentHashMap<>();

    private static final class LuotNhom {
        final HangDoiUuTien hang = new HangDoiUuTien();
        int soNguoi;
    }

    LichSuTranhChap lichSu(String nhom) {
        return lichSu.get(nhom, k -> new LichSuTranhChap());
    }

    Luot xepTheoId(String nhom, int uuTien, long tuLuc) {
        LuotNhom q = dangCho.compute(nhom, (k, cu) -> {
            LuotNhom moi = cu == null ? new LuotNhom() : cu;
            moi.soNguoi++;
            return moi;
        });
        try {
            Luot luot = q.hang.luongNayDangGiu() ? KHONG_XEP_HANG
                    : vaoHang(List.of(nhom), uuTien, tuLuc, k -> q.hang);
            return () -> {
                try {
                    luot.close();
                } finally {
                    roiNhom(nhom);
                }
            };
        } catch (RuntimeException | Error e) {
            roiNhom(nhom);
            throw e;
        }
    }

    private void roiNhom(String nhom) {
        dangCho.computeIfPresent(nhom, (k, q) -> --q.soNguoi == 0 ? null : q);
    }

    private final Map<String, Bang> theoBang = new ConcurrentHashMap<>();
    private final Clock clock;
    private final DieuTietCum cum;

    @Autowired
    DieuTietDeadlock(Clock clock, ObjectProvider<DieuTietCum> cum) {
        this(clock, cum.getIfAvailable(() -> DieuTietCum.MOT_MAY));
    }

    DieuTietDeadlock(Clock clock, DieuTietCum cum) {
        this.clock = clock;
        this.cum = cum;
    }

    /** Một máy chủ. */
    public DieuTietDeadlock(Clock clock) {
        this(clock, DieuTietCum.MOT_MAY);
    }

    /** Deadlock vừa xảy ra trên máy này. */
    public void ghiNhan(Collection<String> dsBang) {
        demDeadlock(dsBang);
        cum.bao(dsBang);
    }

    void demDeadlock(Collection<String> dsBang) {
        for (String ten : dsBang) {
            Bang b = theoBang.computeIfAbsent(ten, k -> new Bang());
            synchronized (b) {
                if (b.cacLanDeadlock.size() == SO_MOC_TOI_DA) b.cacLanDeadlock.removeFirst();
                b.cacLanDeadlock.addLast(clock.instant());
            }
        }
    }

    public double diem(String ten) {
        Bang b = theoBang.get(ten);
        if (b == null) return 0;
        synchronized (b) {
            return tinhDiem(b);
        }
    }

    public boolean dangXepHang(String ten) {
        Bang b = theoBang.get(ten);
        if (b == null) return false;
        synchronized (b) {
            double diem = tinhDiem(b);
            boolean moi = diem >= (b.xepHang ? NGUONG_TAT : NGUONG_BAT);
            if (moi != b.xepHang) {
                b.xepHang = moi;
                log.warn("Bảng {}: {} ({} deadlock/giờ)", ten,
                        moi ? "chuyển sang xếp hàng" : "trở lại chạy song song", String.format("%.2f", diem));
            }
            return moi;
        }
    }

    private double tinhDiem(Bang b) {
        Instant bayGio = clock.instant();
        Instant cuNhat = bayGio.minus(Duration.ofHours(CUA_SO.getLast().gio()));
        while (!b.cacLanDeadlock.isEmpty() && !b.cacLanDeadlock.getFirst().isAfter(cuNhat)) b.cacLanDeadlock.removeFirst();
        double diem = 0;
        for (CuaSo c : CUA_SO) {
            Instant tu = bayGio.minus(Duration.ofHours(c.gio()));
            diem += c.trongSo() * b.cacLanDeadlock.stream().filter(m -> m.isAfter(tu)).count() / c.gio();
        }
        return diem;
    }

    /**
     * Chờ tới lượt trên các bảng đang nóng. Gọi khi CHƯA mở giao dịch, để người chờ không giữ khóa CSDL nào.
     * Lấy theo thứ tự tên bảng nên các hàng đợi không tự tạo vòng chờ. Quá giờ thì cứ chạy, CSDL vẫn bảo vệ.
     *
     * @param uuTien điểm khai ở {@link UuTien}
     * @param tuLuc  {@link System#nanoTime()} lúc thao tác bắt đầu, trước mọi lần chạy lại, để người bị rollback không mất điểm chờ
     */
    public Luot xepHang(Collection<String> dsBang, int uuTien, long tuLuc) {
        List<String> bangTranhChap = dsBang.stream().filter(this::dangXepHang).sorted().toList();
        if (bangTranhChap.isEmpty() || theoBang.values().stream().anyMatch(b -> b.hang.luongNayDangGiu())) return KHONG_XEP_HANG;
        return vaoHang(bangTranhChap, uuTien, tuLuc, ten -> theoBang.get(ten).hang);
    }

    private Luot vaoHang(List<String> bangTranhChap, int uuTien, long tuLuc,
                          Function<String, HangDoiUuTien> timHang) {
        List<Luot> daGiu = new ArrayList<>();
        long mocUuTien = tuLuc - TimeUnit.MILLISECONDS.toNanos(uuTien * MS_MOI_DIEM);
        long han = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(CHO_TOI_DA_MS);
        try {
            for (String ten : bangTranhChap) {
                HangDoiUuTien hang = timHang.apply(ten);
                boolean toiLuot = hang.vao(mocUuTien, han);
                if (toiLuot) {
                    daGiu.add(hang::ra);
                    // Mỗi máy chỉ có một người đứng chờ lượt của cả cụm.
                    Luot luotCum = cum == DieuTietCum.MOT_MAY ? KHONG_XEP_HANG : choLuotCum(ten, mocUuTien, han);
                    toiLuot = luotCum != null;
                    if (toiLuot) daGiu.add(luotCum);
                }
                if (!toiLuot) {
                    log.warn("Chờ lượt ghi bảng {} quá {} ms, chạy không xếp hàng", ten, CHO_TOI_DA_MS);
                    break;
                }
            }
        } catch (RuntimeException | Error e) {
            daGiu.reversed().forEach(Luot::close);
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return () -> daGiu.reversed().forEach(Luot::close);
    }

    /** Null khi hết giờ chờ. */
    private Luot choLuotCum(String ten, long mocUuTien, long han) throws InterruptedException {
        String maThe = UUID.randomUUID().toString();
        Luot luot = null;
        try {
            while (true) {
                luot = cum.thuGiu(ten, maThe, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - mocUuTien));
                if (luot != null || System.nanoTime() >= han) return luot;
                Thread.sleep(ThreadLocalRandom.current().nextInt(10, 40));
            }
        } finally {
            if (luot == null) cum.thoiCho(ten, maThe);
        }
    }
}
