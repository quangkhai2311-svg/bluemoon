package vn.edu.hust.bluemoon.cauhinh.db;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class LichSuTranhChapTest {
    private static LichSuTranhChap mau(int n, int loi, int dong) {
        var ls = new LichSuTranhChap();
        for (int i = 0; i < n; i++) ls.ghi(i >= n - loi, dong);
        return ls;
    }

    @Test
    void cungSoLoiNhungKhacTanSuatChiPhiVaUuTien() {
        assertThat(mau(2, 1, 1).canCho(1, 10)).isFalse();
        assertThat(mau(16, 2, 1).canCho(1, 0)).isTrue();
        assertThat(mau(32, 2, 1).canCho(1, 0)).isFalse();
        assertThat(mau(32, 2, 1).canCho(1, 10)).isTrue();
        assertThat(mau(32, 2, 501).canCho(1, 0)).isTrue();
        assertThat(mau(24, 2, 1).canCho(3, 0)).isTrue();
        assertThat(mau(32, 2, 501).choPhepThemCha()).isFalse();
    }

    @Test
    void coNguongTatRiengVaQuenLoiCu() {
        var ls = mau(16, 2, 1);
        assertThat(ls.canCho(1, 0)).isTrue();
        for (int i = 0; i < 16; i++) ls.ghi(false, 1);
        assertThat(ls.canCho(1, 0)).isTrue();
        ls.ghi(false, 1);
        assertThat(ls.canCho(1, 0)).isFalse();
        for (int i = 0; i < 64; i++) ls.ghi(false, 1);
        assertThat(ls.canCho(3, 10)).isFalse();
    }

    @Test
    void cungIdPhaiChoKhacIdVanChay() throws Exception {
        var d = new DieuTietDeadlock(Clock.systemUTC());
        var den = new CountDownLatch(1);
        var xong = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Future<?> cho;
            try (var giu = d.xepTheoId("ho#1", 0, System.nanoTime())) {
                cho = pool.submit(() -> {
                    den.countDown();
                    try (var luot = d.xepTheoId("ho#1", 10, System.nanoTime())) {
                        xong.countDown();
                    }
                });
                assertThat(den.await(1, TimeUnit.SECONDS)).isTrue();
                pool.submit(() -> {
                    try (var luot = d.xepTheoId("ho#2", 0, System.nanoTime())) {
                        return true;
                    }
                }).get(1, TimeUnit.SECONDS);
                assertThat(xong.await(100, TimeUnit.MILLISECONDS)).isFalse();
            }
            cho.get(1, TimeUnit.SECONDS);
            assertThat(xong.getCount()).isZero();
        }
    }
}
