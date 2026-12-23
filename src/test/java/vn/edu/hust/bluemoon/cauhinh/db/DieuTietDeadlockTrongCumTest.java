package vn.edu.hust.bluemoon.cauhinh.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;

/** Hai máy chủ cùng đếm deadlock và cùng xếp một hàng; mất Redis thì từng máy tự lo. */
class DieuTietDeadlockTrongCumTest {

    private static final String BANG = "ky_thu";

    /** Phần chung của cụm, nằm trong RAM. */
    private static final class Cum {
        final List<DieuTietDeadlock> may = new ArrayList<>();
        final Map<String, Boolean> dangGiu = new ConcurrentHashMap<>();

        DieuTietDeadlock themMay() {
            var cua = new DieuTietDeadlock[1];
            cua[0] = new DieuTietDeadlock(Clock.systemUTC(), new DieuTietCum() {
                @Override
                public void bao(Collection<String> dsBang) {
                    may.stream().filter(m -> m != cua[0]).forEach(m -> m.demDeadlock(dsBang));
                }

                @Override
                public DieuTietDeadlock.Luot thuGiu(String bang, String the, long daChoMs) {
                    return dangGiu.putIfAbsent(bang, true) == null ? () -> dangGiu.remove(bang) : null;
                }

                @Override
                public void thoiCho(String bang, String the) { }
            });
            may.add(cua[0]);
            return cua[0];
        }
    }

    private final Cum cum = new Cum();
    private final DieuTietDeadlock mayA = cum.themMay();
    private final DieuTietDeadlock mayB = cum.themMay();

    @Test
    void deadlockChiaDeuHaiMayVanDuDeXepHang() {
        mayA.ghiNhan(Collections.nCopies(3, BANG));
        mayB.ghiNhan(Collections.nCopies(3, BANG));
        assertThat(mayA.dangXepHang(BANG)).isTrue();
        assertThat(mayB.dangXepHang(BANG)).isTrue();
    }

    @Test
    void haiMayKhongCungGhiBangDangNong() throws Exception {
        mayA.ghiNhan(Collections.nCopies(6, BANG));
        var dangGhi = new AtomicInteger();
        var nhieuNhat = new AtomicInteger();
        var xong = new CountDownLatch(8);
        for (int i = 0; i < 8; i++) {
            var may = i % 2 == 0 ? mayA : mayB;
            Thread.ofVirtual().start(() -> {
                try (var luot = may.xepHang(List.of(BANG), 0, System.nanoTime())) {
                    nhieuNhat.accumulateAndGet(dangGhi.incrementAndGet(), Math::max);
                    Thread.sleep(20);
                    dangGhi.decrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                xong.countDown();
            });
        }
        assertThat(xong.await(10, TimeUnit.SECONDS)).isTrue();
        assertThat(nhieuNhat).hasValue(1);
        assertThat(cum.dangGiu).as("đã nhả hết lượt").isEmpty();
    }

    @Test
    void mayKiaGiuMaiThiHetGioVanChayVaKhongKetHangTrongMay() {
        mayA.ghiNhan(Collections.nCopies(6, BANG));
        cum.dangGiu.put(BANG, true);
        long batDau = System.nanoTime();
        mayB.xepHang(List.of(BANG), 0, System.nanoTime()).close();
        assertThat(Duration.ofNanos(System.nanoTime() - batDau)).isBetween(Duration.ofMillis(2900), Duration.ofSeconds(5));
        cum.dangGiu.clear();
        batDau = System.nanoTime();
        mayB.xepHang(List.of(BANG), 0, System.nanoTime()).close();
        assertThat(Duration.ofNanos(System.nanoTime() - batDau)).isLessThan(Duration.ofSeconds(1));
    }

    @Test
    void matRedisThiTungMayTuLoVaKhongHoiLaiMoiLan() {
        var redis = mock(StringRedisTemplate.class);
        when(redis.execute(any(), any(), any(Object[].class))).thenThrow(new RedisConnectionFailureException("mất Redis"));
        var may = new DieuTietDeadlock(Clock.systemUTC(), new RedisDieuTietCum(redis));
        may.ghiNhan(Collections.nCopies(6, BANG));
        for (int i = 0; i < 3; i++) may.xepHang(List.of(BANG), 0, System.nanoTime()).close();
        assertThat(may.dangXepHang(BANG)).isTrue();
        verify(redis, times(1)).execute(any(), any(), any(Object[].class));
    }

    @Test
    void tinCuaChinhMinhKhongDemHaiLan() {
        var redis = mock(StringRedisTemplate.class);
        var cumA = new RedisDieuTietCum(redis);
        var a = new DieuTietDeadlock(Clock.systemUTC(), cumA);
        var cumB = new RedisDieuTietCum(mock(StringRedisTemplate.class));
        var b = new DieuTietDeadlock(Clock.systemUTC(), cumB);
        when(redis.convertAndSend(any(), any())).then(goi -> {
            cumA.nhanTin(goi.getArgument(1), a);
            cumB.nhanTin(goi.getArgument(1), b);
            return 2L;
        });
        a.ghiNhan(List.of(BANG, "ho"));
        assertThat(a.diem(BANG)).isPositive().isEqualTo(b.diem(BANG));
        assertThat(b.diem("ho")).isPositive();
    }
}
