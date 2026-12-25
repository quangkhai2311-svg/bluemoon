package vn.edu.hust.bluemoon.cauhinh.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.DonCsdl;
import vn.edu.hust.bluemoon.VoiQuyenQuanTri;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.MoiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.XoaKhoanCuaKy;

/** Khi nào cổng của một bảng bị giữ, nhìn từ phía người khác đang muốn ghi vào bảng đó. */
@SpringBootTest
@VoiQuyenQuanTri
class GiuCongTest {

    @Autowired DbGateway db;
    @Autowired EntityManager em;
    @Autowired ThuTuKhoa thuTu;
    @Autowired TransactionTemplate giaoDich;
    @Autowired JdbcTemplate jdbc;

    private final AtomicInteger so = new AtomicInteger();

    @BeforeEach
    @AfterEach
    void don() {
        DonCsdl.nghiepVu(jdbc);
    }

    /** Trong hàm service: lần đầu hỏi giữa hai lần ghi thì phát hiện lúc cuối và rollback, lần sau thì giữ ngay từ đầu. */
    @Test
    void hoiGiuaHaiLanGhiThiHocDuocSauMotLan() throws Exception {
        var k = new KinhNghiem(new KinhNghiem.DungChung(System::nanoTime));
        try (var luong = Executors.newSingleThreadExecutor()) {
            assertThatThrownBy(() -> trongHam(k, () -> {
                themCanHo();
                assertThat(db.hoi(new MoiKhoanThu())).isEmpty();
                luong.submit(themKhoanThu()).get(5, TimeUnit.SECONDS);
                themCanHo();
            })).isInstanceOf(XungDotException.class);
            assertThat(dem("can_ho")).as("đã rollback cả lần ghi đầu").isZero();
            assertThat(dem("khoan_thu")).isOne();

            var chen = new Future<?>[1];
            trongHam(k, () -> {
                themCanHo();
                assertThat(db.hoi(new MoiKhoanThu())).hasSize(1);
                chen[0] = luong.submit(themKhoanThu());
                assertThatThrownBy(() -> chen[0].get(400, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
                themCanHo();
            });
            chen[0].get(5, TimeUnit.SECONDS);
        }
        assertThat(dem("can_ho")).isEqualTo(2);
        assertThat(dem("khoan_thu")).isEqualTo(2);
    }

    /** Hỏi xong không ghi nữa, như lúc đọc lại để trả kết quả, thì không cản ai và không bao giờ phải chạy lại. */
    @Test
    void hoiSauLanGhiCuoiThiKhongCanAi() throws Exception {
        var k = new KinhNghiem(new KinhNghiem.DungChung(System::nanoTime));
        try (var luong = Executors.newSingleThreadExecutor()) {
            trongHam(k, () -> {
                themCanHo();
                db.hoi(new MoiKhoanThu());
                luong.submit(themKhoanThu()).get(5, TimeUnit.SECONDS);
            });
        }
        assertThat(k.hoiSauKhiGhi()).isEmpty();
        assertThat(dem("can_ho")).isOne();
    }

    /** "Xóa mọi khoản của kỳ" cũng là một lần đọc: trước khi commit không ai được thêm khoản mới vào bảng đó. */
    @Test
    void lenhHangLoatCanNguoiGhiCungBang() throws Exception {
        try (var luong = Executors.newSingleThreadExecutor()) {
            Future<?> chen = giaoDich.execute(s -> {
                db.chay(new XoaKhoanCuaKy(-1L));
                var f = luong.submit(() -> giaoDich.executeWithoutResult(x -> {
                    KiemTraCuoi.cuaGiaoDich(em, thuTu);
                    jdbc.update("update khoan_phai_thu set ly_do = 'x' where id = -1");
                }));
                assertThatThrownBy(() -> f.get(400, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
                return f;
            });
            chen.get(5, TimeUnit.SECONDS);
        }
    }

    private interface Viec {
        void lam() throws Exception;
    }

    private void trongHam(KinhNghiem k, Viec viec) {
        try (var thaoTac = ThuTuKhoa.batDau()) {
            thaoTac.theo(List.of("can_ho"), k);
            giaoDich.executeWithoutResult(s -> {
                try {
                    viec.lam();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            });
        }
    }

    private void themCanHo() {
        db.them(new CanHo("GC" + so.incrementAndGet(), 1, BigDecimal.TEN, null));
    }

    private Runnable themKhoanThu() {
        var ngu = SecurityContextHolder.getContext();
        return () -> {
            SecurityContextHolder.setContext(ngu);
            giaoDich.executeWithoutResult(s -> db.them(new KhoanThu("GC" + so.incrementAndGet(), "x", LoaiKhoanThu.BAT_BUOC,
                    CachTinh.THEO_HO, BigDecimal.TEN, null, "x", LocalDateTime.now())));
        };
    }

    private long dem(String bang) {
        return jdbc.queryForObject("select count(*) from " + bang, Long.class);
    }
}
