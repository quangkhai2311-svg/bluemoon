package vn.edu.hust.bluemoon.cauhinh.db;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Chọn cách xử lý deadlock riêng cho từng bảng theo tần suất thực tế:
 * <ul>
 *   <li>Hiếm: phát hiện và phục hồi. Cứ chạy song song, gặp deadlock thì chạy lại.</li>
 *   <li>Thường xuyên: ngăn từ đầu. Các thao tác ghi bảng đó xếp hàng TRƯỚC khi mở giao dịch.</li>
 * </ul>
 * Điểm = trung bình có trọng số của số deadlock mỗi giờ trong 1, 12 và 24 giờ gần nhất, giống tải trung bình 1/5/15 phút
 * của Unix. Ngưỡng bật cao hơn ngưỡng tắt để không bật tắt liên tục.
 * <p>Số liệu và hàng đợi nằm trong RAM của từng máy chủ. Chỉ là tối ưu: tính đúng vẫn do khóa của CSDL bảo đảm.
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
    private static final Logger log = LoggerFactory.getLogger(DieuTietDeadlock.class);

    /** Lượt đang giữ, đóng lại để nhường người sau. */
    public interface Luot extends AutoCloseable {
        @Override
        void close();
    }

    private static final Luot KHONG_XEP_HANG = () -> { };

    private static final class Bang {
        final Deque<Instant> moc = new ArrayDeque<>();
        final ReentrantLock hang = new ReentrantLock(true);
        boolean xepHang;
    }

    private final Map<String, Bang> theoBang = new ConcurrentHashMap<>();
    private final Clock clock;

    public DieuTietDeadlock(Clock clock) {
        this.clock = clock;
    }

    public void ghiNhan(Collection<String> dsBang) {
        for (String ten : dsBang) {
            Bang b = theoBang.computeIfAbsent(ten, k -> new Bang());
            synchronized (b) {
                if (b.moc.size() == SO_MOC_TOI_DA) b.moc.removeFirst();
                b.moc.addLast(clock.instant());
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
        Instant nay = clock.instant();
        Instant cuNhat = nay.minus(Duration.ofHours(CUA_SO.getLast().gio()));
        while (!b.moc.isEmpty() && !b.moc.getFirst().isAfter(cuNhat)) b.moc.removeFirst();
        double diem = 0;
        for (CuaSo c : CUA_SO) {
            Instant tu = nay.minus(Duration.ofHours(c.gio()));
            diem += c.trongSo() * b.moc.stream().filter(m -> m.isAfter(tu)).count() / c.gio();
        }
        return diem;
    }

    /**
     * Chờ tới lượt trên các bảng đang nóng. Gọi khi CHƯA mở giao dịch, để người chờ không giữ khóa CSDL nào.
     * Lấy theo thứ tự tên bảng nên các hàng đợi không tự tạo vòng chờ. Quá giờ thì cứ chạy, CSDL vẫn bảo vệ.
     */
    public Luot xepHang(Collection<String> dsBang) {
        List<String> nong = dsBang.stream().filter(this::dangXepHang).sorted().toList();
        if (nong.isEmpty() || theoBang.values().stream().anyMatch(b -> b.hang.isHeldByCurrentThread())) return KHONG_XEP_HANG;
        List<ReentrantLock> daGiu = new ArrayList<>();
        long han = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(CHO_TOI_DA_MS);
        try {
            for (String ten : nong) {
                ReentrantLock hang = theoBang.get(ten).hang;
                if (!hang.tryLock(han - System.nanoTime(), TimeUnit.NANOSECONDS)) {
                    log.warn("Chờ lượt ghi bảng {} quá {} ms, chạy không xếp hàng", ten, CHO_TOI_DA_MS);
                    break;
                }
                daGiu.add(hang);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return () -> daGiu.reversed().forEach(ReentrantLock::unlock);
    }
}
