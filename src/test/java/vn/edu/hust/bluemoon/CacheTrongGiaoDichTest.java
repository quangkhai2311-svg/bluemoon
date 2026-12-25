package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.concurrent.DelegatingSecurityContextRunnable;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.chung.DaLuu;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.taikhoan.dto.DangKyRequest;
import vn.edu.hust.bluemoon.taikhoan.service.CacheXacThuc;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanService;
import vn.edu.hust.bluemoon.tongquan.service.CacheTongQuan;
import vn.edu.hust.bluemoon.tongquan.service.TongQuanService;

/** Cache và CSDL thật, đi qua đúng các lớp của ứng dụng. */
@VoiQuyenQuanTri
@SpringBootTest
@Import(CacheTrongGiaoDichTest.ChamSauCommit.class)
class CacheTrongGiaoDichTest {

    static final AtomicBoolean CHAM = new AtomicBoolean();

    /** Phiên bản chắc chắn đã commit xong. */
    static final AtomicLong DA_COMMIT = new AtomicLong();

    /** Chạy ngay sau khi CSDL commit, trước khi giao dịch dọn dẹp xong: ghi lại mốc rồi kéo dài đúng khoảng đó. */
    static class ChamSauCommit {
        @Autowired JdbcTemplate jdbc;

        @EventListener
        void cham(DaLuu d) throws InterruptedException {
            if (!CHAM.get()) return;
            if (d.cacBang().contains("tai_khoan")) {
                DA_COMMIT.accumulateAndGet(jdbc.queryForObject("select phien_ban_xac_thuc from tai_khoan where ten_dang_nhap = 'ck_an'", Long.class), Math::max);
            }
            Thread.sleep(ThreadLocalRandom.current().nextInt(4));
        }
    }

    @Autowired CacheManager caches;
    @Autowired TaiKhoanCacheService phien;
    @Autowired TaiKhoanService taiKhoan;
    @Autowired TongQuanService tongQuan;
    @Autowired CanHoService canHo;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager tm;
    private static final AtomicInteger SO = new AtomicInteger();

    @BeforeEach
    void xoaCache() {
        caches.getCacheNames().forEach(c -> caches.getCache(c).clear());
    }

    @AfterEach
    void don() {
        CHAM.set(false);
        jdbc.update("delete from can_ho where ma_can_ho like 'CK%'");
        jdbc.update("delete from tai_khoan where ten_dang_nhap like 'ck%'");
        xoaCache();
    }

    private long soCanHo() {
        return jdbc.queryForObject("select count(*) from can_ho", Long.class);
    }

    private void themCanHo() {
        canHo.tao(CuDanTest.canHo("CK" + SO.incrementAndGet(), "50"));
    }

    private TransactionTemplate chupMotLuc() {
        var tx = new TransactionTemplate(tm);
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        tx.setReadOnly(true);
        return tx;
    }

    @Test
    void banChupCuKhongLotVaoCache() {
        chupMotLuc().executeWithoutResult(s -> {
            soCanHo();
            Thread t = Thread.ofPlatform().start(new DelegatingSecurityContextRunnable(this::themCanHo));
            try {
                t.join(20_000);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
            tongQuan.lay();
        });
        assertThat(tongQuan.lay().soCanHo()).isEqualTo(soCanHo());
    }

    @Test
    void thuSapRollbackKhongLotVaoCache() {
        new TransactionTemplate(tm).executeWithoutResult(s -> {
            themCanHo();
            assertThat(tongQuan.lay().soCanHo()).as("chính người ghi thấy thứ mình ghi").isEqualTo(soCanHo());
            s.setRollbackOnly();
        });
        assertThat(tongQuan.lay().soCanHo()).isEqualTo(soCanHo());
    }

    /** Khóa/mở tài khoản, thêm căn hộ, rollback, đọc trong bản chụp cũ, tất cả cùng lúc. Người đọc hỏi CSDL trước rồi mới hỏi cache. */
    @Test
    void khongAiNhanDuocBanCuHonBanDaCommit() throws Exception {
        long id = taiKhoan.dangKy(new DangKyRequest("ck_an", "An", "matkhau123", "CHI_XEM")).id();
        DA_COMMIT.set(0);
        CHAM.set(true);
        Queue<Object> loi = new ConcurrentLinkedQueue<>();
        AtomicInteger soGhi = new AtomicInteger();
        AtomicInteger soDoc = new AtomicInteger();
        // Trong lúc H2 đang commit hoặc rollback dở, hai lần đọc thẳng CSDL liên tiếp có thể ra bản mới rồi bản cũ (đo không cache:
        // 351 lần trong 2,5 triệu cặp; count(*) 18 lần trong 60.882). Nên H2 chỉ so với bản đã commit xong, MySQL so thêm với bản vừa nhìn thấy.
        boolean mysql = !"H2".equals(jdbc.execute((java.sql.Connection c) -> c.getMetaData().getDatabaseProductName()));
        long het = System.currentTimeMillis() + 6000;
        List<Runnable> viec = new ArrayList<>(List.of(
                () -> { taiKhoan.khoa(id, "admin"); taiKhoan.moKhoa(id); soGhi.incrementAndGet(); },
                () -> { themCanHo(); soGhi.incrementAndGet(); },
                () -> new TransactionTemplate(tm).executeWithoutResult(s -> { themCanHo(); tongQuan.lay(); phien.lay("ck_an"); s.setRollbackOnly(); }),
                () -> chupMotLuc().executeWithoutResult(s -> { soCanHo(); nghi(3); tongQuan.lay(); phien.lay("ck_an"); })));
        for (int i = 0; i < 4; i++) viec.add(() -> {
            long banDaCo = DA_COMMIT.get();
            if (mysql) banDaCo = Math.max(banDaCo, jdbc.queryForObject("select phien_ban_xac_thuc from tai_khoan where id = ?", Long.class, id));
            long nhan = phien.lay("ck_an").orElseThrow().phienBan();
            if (nhan < banDaCo) loi.add("phiên " + nhan + " < " + banDaCo);
            long daCo = soCanHo();
            long dem = tongQuan.lay().soCanHo();
            if (mysql && dem < daCo) loi.add("căn hộ " + dem + " < " + daCo);
            if (mysql && dem > soCanHo()) loi.add("căn hộ chưa commit lọt ra: " + dem);
            soDoc.incrementAndGet();
        });
        List<Thread> luong = viec.stream().map(v -> Thread.ofPlatform().start(new DelegatingSecurityContextRunnable(() -> {
            while (System.currentTimeMillis() < het) {
                try {
                    v.run();
                } catch (RuntimeException e) {
                    loi.add(e);
                }
            }
        }))).toList();
        for (Thread t : luong) t.join();
        System.out.println("CACHE ghi=" + soGhi + " đọc=" + soDoc);
        assertThat(loi).isEmpty();
        assertThat(soGhi.get()).isGreaterThan(50);
        assertThat(DA_COMMIT.get()).isGreaterThan(50);
        assertThat(tongQuan.lay().soCanHo()).isEqualTo(soCanHo());
        // Không còn ai ghi thì cache phải mở lại, nếu không mọi yêu cầu sẽ đọc CSDL mãi.
        phien.lay("ck_an");
        assertThat(caches.getCache(CacheXacThuc.TEN).get("ck_an")).isNotNull();
        assertThat(caches.getCache(CacheTongQuan.TEN).get("mac-dinh")).isNotNull();
    }

    private static void nghi(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
