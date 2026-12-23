package vn.edu.hust.bluemoon.cauhinh.db;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Điểm cao đi trước, chờ lâu thì điểm tăng, và lượt không bao giờ bị mất. */
class HangDoiUuTienTest {

    private static final String BANG = "ky_thu";
    private final List<String> thuTuChay = Collections.synchronizedList(new ArrayList<>());
    private final List<Thread> luong = new ArrayList<>();

    private static long truoc(long ms) {
        return System.nanoTime() - TimeUnit.MILLISECONDS.toNanos(ms);
    }

    private static DieuTietDeadlock dangNong() {
        var d = new DieuTietDeadlock(Clock.systemUTC());
        d.ghiNhan(Collections.nCopies(6, BANG));
        return d;
    }

    /** Xếp hàng rồi chờ tới khi luồng thật sự đứng trong hàng, để thứ tự đến là chắc chắn. */
    private void den(DieuTietDeadlock d, String ten, int uuTien, long tuLuc) throws InterruptedException {
        Thread t = Thread.ofPlatform().start(() -> {
            try (var luot = d.xepHang(List.of(BANG), uuTien, tuLuc)) {
                thuTuChay.add(ten);
            }
        });
        luong.add(t);
        while (t.getState() != Thread.State.TIMED_WAITING) Thread.sleep(1);
    }

    private void choXong() throws InterruptedException {
        for (Thread t : luong) t.join(5000);
    }

    @Test
    void diemCaoDiTruocCungDiemThiDenTruocDiTruoc() throws Exception {
        var d = dangNong();
        try (var luot = d.xepHang(List.of(BANG), 0, System.nanoTime())) {
            long luc = System.nanoTime();
            den(d, "thường 1", 0, luc);
            den(d, "thấp", -5, luc);
            den(d, "thường 2", 0, luc);
            den(d, "cao", 10, luc);
        }
        choXong();
        assertThat(thuTuChay).containsExactly("cao", "thường 1", "thường 2", "thấp");
    }

    /** 10 điểm bằng 1 giây chờ: đã chờ 1,5 giây thì vượt người điểm 10 vừa tới, chờ 0,5 giây thì chưa. */
    @Test
    void choLauThiDiemTangVaVuotNguoiDiemCaoVuaToi() throws Exception {
        var d = dangNong();
        try (var luot = d.xepHang(List.of(BANG), 0, System.nanoTime())) {
            den(d, "cao vừa tới", 10, truoc(0));
            den(d, "thường chờ 0,5 giây", 0, truoc(500));
            den(d, "thường chờ 1,5 giây", 0, truoc(1500));
        }
        choXong();
        assertThat(thuTuChay).containsExactly("thường chờ 1,5 giây", "cao vừa tới", "thường chờ 0,5 giây");
    }

    /** Người điểm cao tới liên tục, mỗi lúc luôn có người chờ, mà người điểm 0 vẫn được chạy trước hạn 3 giây. */
    @Test
    void diemThapKhongBiChenMai() throws Exception {
        var hang = new HangDoiUuTien();
        long han = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        var dung = new AtomicInteger();
        for (int i = 0; i < 4; i++) {
            luong.add(Thread.ofPlatform().start(() -> {
                while (dung.get() == 0) {
                    try {
                        if (!hang.vao(truoc(1000), han)) return; // điểm 10
                        Thread.sleep(5);
                        hang.ra();
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }));
        }
        Thread.sleep(50);
        long batDau = System.nanoTime();
        assertThat(hang.vao(batDau, han)).isTrue();
        long daCho = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - batDau);
        hang.ra();
        dung.set(1);
        choXong();
        assertThat(daCho).as("chờ khoảng 1 giây, đúng bằng 10 điểm").isBetween(800L, 2000L);
    }

    @Test
    void hetHanVaBiNgatLienTucKhongLamMatLuot() throws Exception {
        var hang = new HangDoiUuTien();
        var dangGiu = new AtomicInteger();
        var viPham = new AtomicInteger();
        var soLanDuoc = new AtomicInteger();
        for (int i = 0; i < 8; i++) {
            luong.add(Thread.ofPlatform().start(() -> {
                for (int lan = 0; lan < 3000; lan++) {
                    try {
                        long nay = System.nanoTime();
                        if (!hang.vao(nay - ThreadLocalRandom.current().nextLong(100_000), nay + ThreadLocalRandom.current().nextLong(60_000))) continue;
                        if (dangGiu.incrementAndGet() != 1) viPham.incrementAndGet();
                        soLanDuoc.incrementAndGet();
                        dangGiu.decrementAndGet();
                        hang.ra();
                    } catch (InterruptedException e) {
                        // bị ngắt thì chưa giữ lượt
                    }
                }
            }));
        }
        while (luong.stream().anyMatch(Thread::isAlive)) {
            luong.get(ThreadLocalRandom.current().nextInt(luong.size())).interrupt();
            Thread.sleep(0, 50_000);
        }
        assertThat(viPham).hasValue(0);
        assertThat(soLanDuoc.get()).isPositive();
        assertThat(hang.vao(0, System.nanoTime())).as("lượt đã được trả").isTrue();
    }
}
