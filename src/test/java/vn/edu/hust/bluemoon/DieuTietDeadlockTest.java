package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import vn.edu.hust.bluemoon.cauhinh.db.DieuTietDeadlock;

/** Điểm deadlock có trọng số 1/12/24 giờ và việc chuyển chế độ riêng cho từng bảng. */
class DieuTietDeadlockTest {

    private static final String BANG = "ky_thu";

    private static final class DongHo extends Clock {
        Instant nay = Instant.parse("2026-01-01T00:00:00Z");

        void troi(Duration d) {
            nay = nay.plus(d);
        }

        @Override
        public Instant instant() {
            return nay;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    private final DongHo dongHo = new DongHo();
    private final DieuTietDeadlock dieuTiet = new DieuTietDeadlock(dongHo);

    private void deadlock(int soLan) {
        dieuTiet.ghiNhan(Collections.nCopies(soLan, BANG));
    }

    @Test
    void diemGiamDanKhiDeadlockRaKhoiTungCuaSo() {
        deadlock(24);
        assertThat(dieuTiet.diem(BANG)).isCloseTo(0.5 * 24 + 0.3 * 2 + 0.2 * 1, within(1e-9));
        dongHo.troi(Duration.ofHours(2));
        assertThat(dieuTiet.diem(BANG)).isCloseTo(0.3 * 2 + 0.2 * 1, within(1e-9));
        dongHo.troi(Duration.ofHours(12));
        assertThat(dieuTiet.diem(BANG)).isCloseTo(0.2, within(1e-9));
        dongHo.troi(Duration.ofHours(10));
        assertThat(dieuTiet.diem(BANG)).isZero();
    }

    @Test
    void deuDanMoiGioBaoNhieuThiDiemBayNhieu() {
        for (int gio = 0; gio < 24; gio++) {
            deadlock(2);
            dongHo.troi(Duration.ofMinutes(gio == 23 ? 0 : 60));
        }
        assertThat(dieuTiet.diem(BANG)).isCloseTo(2, within(1e-9));
    }

    @Test
    void batONguongCaoTatONguongThapVaRiengTungBang() {
        deadlock(5);
        assertThat(dieuTiet.dangXepHang(BANG)).isFalse();
        deadlock(1);
        assertThat(dieuTiet.dangXepHang(BANG)).isTrue();
        assertThat(dieuTiet.dangXepHang("ho")).isFalse();

        // Điểm 1,34: chưa đủ để bật nhưng cũng chưa đủ thấp để tắt.
        deadlock(34);
        dongHo.troi(Duration.ofHours(2));
        assertThat(dieuTiet.diem(BANG)).isBetween(1.0, 3.0);
        assertThat(dieuTiet.dangXepHang(BANG)).isTrue();

        dongHo.troi(Duration.ofHours(11));
        assertThat(dieuTiet.dangXepHang(BANG)).isFalse();
    }

    @Test
    void haiNguoiKhaiBaoNguocThuTuVanKhongKetNhau() throws Exception {
        dieuTiet.ghiNhan(Collections.nCopies(6, "a"));
        dieuTiet.ghiNhan(Collections.nCopies(6, "b"));
        var xong = new CountDownLatch(2);
        long batDau = System.nanoTime();
        for (List<String> thuTu : List.of(List.of("a", "b"), List.of("b", "a"))) {
            Thread.ofVirtual().start(() -> {
                for (int i = 0; i < 2000; i++) {
                    try (var luot = dieuTiet.xepHang(thuTu, 0, System.nanoTime())) {
                        Thread.onSpinWait();
                    }
                }
                xong.countDown();
            });
        }
        assertThat(xong.await(10, TimeUnit.SECONDS)).isTrue();
        assertThat(Duration.ofNanos(System.nanoTime() - batDau)).as("không ai phải chờ hết 3 giây").isLessThan(Duration.ofSeconds(3));
    }
}
