package vn.edu.hust.bluemoon.cauhinh.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

import com.github.benmanes.caffeine.cache.Ticker;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.cache.Cache;
import org.springframework.cache.concurrent.ConcurrentMapCache;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Thứ đã gửi cho người dùng thì không rút lại được, nên bản cũ không được lọt ra dù chỉ một lần. Chạy cho cả cache một tầng và hai tầng. */
class ChotCacheTest {

    static Stream<Cache> cacLoai() {
        return Stream.of(l1(), new RedisCacheConfig.CacheHaiTang("quyen", l1(), new ConcurrentMapCache("l2"), new RedisCacheConfig.DotChung() {
            private final AtomicInteger dot = new AtomicInteger();
            @Override public String hienTai() { return dot.toString(); }
            @Override public void sangDotMoi(Object key) { dot.incrementAndGet(); }
        }));
    }

    private static CacheConfig.CacheMotTang l1() {
        return CacheConfig.taoCaffeineCache("quyen", 10, Duration.ofMinutes(5), Duration.ZERO, Duration.ofMinutes(2), Ticker.systemTicker(), Set.of());
    }

    private static void nghi(int microToiDa) {
        long han = System.nanoTime() + ThreadLocalRandom.current().nextInt(microToiDa + 1) * 1000L;
        while (System.nanoTime() < han) Thread.onSpinWait();
    }

    /** CSDL giả chỉ có một số tăng dần. Người ghi có lúc rollback, có lúc hai người ghi cùng lúc, có lúc xóa hết thay vì xóa một mục. */
    @ParameterizedTest
    @MethodSource("cacLoai")
    void khongBaoGioTraBanCuHonBanDaCommitTruocLucHoi(Cache cache) throws Exception {
        AtomicLong csdl = new AtomicLong();
        Queue<String> loi = new ConcurrentLinkedQueue<>();
        AtomicLong soDoc = new AtomicLong();
        AtomicLong soNap = new AtomicLong();
        ChotCache chot = ((ChotCache.Co) cache).chot();
        long het = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
        List<Thread> luong = new ArrayList<>();
        for (int i = 0; i < 2; i++) luong.add(Thread.ofPlatform().start(() -> {
            while (System.nanoTime() < het) {
                boolean ca = ThreadLocalRandom.current().nextInt(4) == 0;
                boolean rollback = ThreadLocalRandom.current().nextInt(3) == 0;
                String khoa = ca ? KhaiBaoCache.TAT_CA : "an";
                chot.batDauGhi(khoa);
                nghi(30);
                if (!rollback) csdl.incrementAndGet();
                nghi(60); // commit rồi mà chưa kịp xóa cache
                if (!rollback && ca) cache.clear();
                else if (!rollback) cache.evict("an");
                chot.ghiXong(khoa);
                nghi(300);
            }
        }));
        for (int i = 0; i < 6; i++) luong.add(Thread.ofPlatform().start(() -> {
            while (System.nanoTime() < het) {
                long daCommit = csdl.get();
                long nhan = cache.get("an", () -> {
                    soNap.incrementAndGet();
                    long v = csdl.get();
                    nghi(40);
                    return v;
                });
                soDoc.incrementAndGet();
                if (nhan < daCommit) loi.add(nhan + " < " + daCommit);
            }
        }));
        for (Thread t : luong) t.join();
        assertThat(loi).isEmpty();
        assertThat(cache.<Long>get("an", csdl::get)).isEqualTo(csdl.get());
        assertThat(soNap.get()).as("cache vẫn phải có ích: %s lần đọc", soDoc).isLessThan(soDoc.get() / 2);
    }

    @ParameterizedTest
    @MethodSource("cacLoai")
    void trongGiaoDichKhacThiKhongCatVaKhongChoNguoiDangNap(Cache cache) throws Exception {
        var dangNap = new CountDownLatch(1);
        var tha = new CountDownLatch(1);
        Thread nap = Thread.ofPlatform().start(() -> cache.get("an", () -> {
            dangNap.countDown();
            tha.await(10, TimeUnit.SECONDS);
            return "của người nạp";
        }));
        assertThat(dangNap.await(5, TimeUnit.SECONDS)).isTrue();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            long batDau = System.nanoTime();
            assertThat(cache.<String>get("an", () -> "sắp bị rollback")).isEqualTo("sắp bị rollback");
            assertThat(cache.<String>get("binh", () -> "bản chụp cũ")).isEqualTo("bản chụp cũ");
            assertThat(System.nanoTime() - batDau).as("đang giữ khóa CSDL thì không được chờ").isLessThan(TimeUnit.SECONDS.toNanos(2));
        } finally {
            TransactionSynchronizationManager.setActualTransactionActive(false);
            tha.countDown();
        }
        nap.join();
        assertThat(cache.get("an", String.class)).isEqualTo("của người nạp");
        assertThat(cache.get("binh")).isNull();
    }

    @ParameterizedTest
    @MethodSource("cacLoai")
    void haiNguoiCungGhiThiChiMoKhiCaHaiXong(Cache cache) {
        ChotCache chot = ((ChotCache.Co) cache).chot();
        cache.get("an", () -> 1);
        chot.batDauGhi("an");
        chot.batDauGhi(KhaiBaoCache.TAT_CA);
        chot.ghiXong("an");
        assertThat(cache.get("an")).isNull();
        cache.put("an", 2);
        chot.ghiXong(KhaiBaoCache.TAT_CA);
        assertThat(cache.get("an", Integer.class)).as("cả hai rollback nên bản cũ vẫn đúng").isEqualTo(1);
    }
}
