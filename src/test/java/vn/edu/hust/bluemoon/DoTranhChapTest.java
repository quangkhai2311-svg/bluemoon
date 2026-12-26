package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.management.ManagementFactory;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.event.EventListener;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;

/** Chạy riêng với -Dtest=DoTranhChapTest -Ddo.tranhchap=true. Dùng H2 riêng, không dùng dữ liệu ứng dụng.
 * Đo trên MySQL: thêm -Ddo.tranhchap.url=jdbc:mysql://... trỏ tới một CSDL trống. */
@SpringBootTest(properties = {
        "spring.datasource.url=${do.tranhchap.url:jdbc:h2:mem:do-tranh-chap;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1}",
        "bluemoon.redis.enabled=false"
})
@EnabledIfSystemProperty(named = "do.tranhchap", matches = "true")
@VoiQuyenQuanTri
class DoTranhChapTest {
    private static final int LUONG = 8;
    @Autowired JdbcTemplate sql;
    @Autowired KyThuService ky;
    @Autowired NopTienService nop;

    @Autowired LoiThu loi;

    /** Tạo cùng một lịch sử xung đột trên hai phiên bản. Chỉ phát lỗi sau INSERT trong giao dịch thử. */
    @TestConfiguration(proxyBeanMethods = false)
    static class LoiThu {
        volatile boolean lanDau;
        int daNem;

        @EventListener
        public void sauKhiThem(DbGateway.DaGhi e) {
            if (lanDau && !e.capNhat() && e.dongDuLieu() instanceof LanNop) {
                lanDau = false;
                daNem++;
                throw new CannotAcquireLockException("Giả lập rollback", new SQLException("insert into lan_nop", "40001", 1213));
            }
        }
    }

    @Test
    void doChotVaNop() throws Exception {
        sql.update("""
                insert into khoan_thu (id,ma_khoan_thu,ten_khoan_thu,loai,cach_tinh,don_gia,nguoi_tao,thoi_diem_tao)
                values (1,'PDV','Dich vu','BAT_BUOC','THEO_DIEN_TICH',7000,'admin',CURRENT_TIMESTAMP)
                """);
        sql.update("""
                insert into ky_thu(id,khoan_thu_id,nam,thang,don_gia,cach_tinh,nguoi_lap,thoi_diem_lap)
                values (1,1,2026,1,7000,'THEO_DIEN_TICH','admin',CURRENT_TIMESTAMP)
                """);
        int truoc = 0;
        for (int n : new int[]{1, 100, 500, 2000, 10000}) {
            var lo = IntStream.rangeClosed(truoc + 1, n).boxed().toList();
            sql.batchUpdate("insert into can_ho(id,ma_can_ho,tang,dien_tich) values (?,?,1,70)",
                    lo.stream().map(x -> new Object[]{x, "T" + x}).toList());
            sql.batchUpdate("""
                    insert into ho(id,ma_ho,can_ho_id,can_ho_dang_o_id,nguoi_dai_dien,ngay_lap)
                    values (?,?,?,?,'Test',CURRENT_DATE)""",
                    lo.stream().map(x -> new Object[]{x, "H" + x, x, x}).toList());
            sql.batchUpdate("""
                    insert into khoan_phai_thu(id,ky_thu_id,ho_id,dien_tich,so_phai_thu,so_da_thu,trang_thai)
                    values (?,1,?,70,1000000000,0,'DA_LAP')""",
                    lo.stream().map(x -> new Object[]{x, x}).toList());
            truoc = n;
            doChot(n);
        }
        int tong = 0;
        for (int vong = -3; vong < 5; vong++) {
            for (int nong : new int[]{0, 50, 100}) {
                tong += doNop(vong, nong);
                assertThat(sql.queryForObject("select sum(so_da_thu) from khoan_phai_thu", Long.class)).isEqualTo(tong * 1000L);
                assertThat(sql.queryForObject("select count(*) from lan_nop", Long.class)).isEqualTo(tong);
            }
        }
        // Sáu lần nộp ở khoản 1, mỗi lần bị hủy đúng một lần. Đo lại các khoản 2..9 độc lập.
        for (int i = 0; i < 6; i++) {
            var f = new NopTienForm();
            f.setKhoanPhaiThuId(1L);
            f.setMaPhien(UUID.randomUUID().toString());
            f.setSoTien("1.000");
            loi.lanDau = true;
            nop.ghi(f, "admin");
            tong++;
        }
        assertThat(loi.daNem).isEqualTo(6);
        for (int vong = -1; vong < 5; vong++) tong += doNop(vong, 0);
        assertThat(sql.queryForObject("select count(*) from lan_nop", Long.class)).isEqualTo(tong);
        assertThat(sql.queryForObject("select sum(so_da_thu) from khoan_phai_thu", Long.class)).isEqualTo(tong * 1000L);
        assertThat(sql.queryForObject("""
                select count(*) from khoan_phai_thu p where p.so_da_thu > p.so_phai_thu or p.so_da_thu <>
                (select coalesce(sum(l.so_tien),0) from lan_nop l where l.khoan_phai_thu_id=p.id)
                """, Long.class)).isZero();
    }

    private void doChot(int n) {
        var bean = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long[] tg = new long[40], capPhat = new long[40];
        for (int i = -12; i < tg.length; i++) {
            long b = bean.getCurrentThreadAllocatedBytes(), t = System.nanoTime();
            ky.chotKy(1L, "admin");
            if (i >= 0) {
                tg[i] = System.nanoTime() - t;
                capPhat[i] = bean.getCurrentThreadAllocatedBytes() - b;
            }
            ky.moChotKy(1L, "admin");
        }
        Arrays.sort(tg);
        Arrays.sort(capPhat);
        System.out.printf(Locale.ROOT, "CHOT n=%d p50=%.3f p95=%.3f KiB=%.1f%n", n, tg[19]/1e6, tg[37]/1e6, capPhat[19]/1024.);
    }

    private int doNop(int vong, int nong) throws Exception {
        var ctx = SecurityContextHolder.getContext();
        int lan = vong < 0 ? 600 : 450;
        long[] tg = new long[LUONG * lan];
        var sanSang = new CountDownLatch(LUONG);
        var batDau = new CountDownLatch(1);
        List<Future<?>> ds = new ArrayList<>();
        try (var pool = Executors.newFixedThreadPool(LUONG)) {
            for (int i = 0; i < LUONG; i++) {
                int so = i;
                ds.add(pool.submit(() -> {
                    SecurityContextHolder.setContext(ctx);
                    try {
                        sanSang.countDown();
                        batDau.await();
                        for (int j = 0; j < lan; j++) {
                            var f = new NopTienForm();
                            f.setKhoanPhaiThuId(((j + so) % 2) * 50 < nong ? 1L : so + 2L);
                            f.setMaPhien(UUID.randomUUID().toString());
                            f.setSoTien("1.000");
                            long t = System.nanoTime();
                            nop.ghi(f, "admin");
                            tg[so * lan + j] = System.nanoTime() - t;
                        }
                        return null;
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                }));
            }
            sanSang.await();
            long t = System.nanoTime();
            batDau.countDown();
            for (var f : ds) f.get(60, TimeUnit.SECONDS);
            long dt = System.nanoTime() - t;
            Arrays.sort(tg);
            if (vong >= 0) System.out.printf(Locale.ROOT, "NOP v=%d hot=%d loi=%d ops=%.0f p50=%.3f p95=%.3f p99=%.3f%n",
                    vong, nong, loi.daNem, tg.length * 1e9 / dt, tg[tg.length / 2] / 1e6, tg[tg.length * 95 / 100 - 1] / 1e6, tg[tg.length * 99 / 100 - 1] / 1e6);
            return tg.length;
        }
    }
}
