package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhPhaiThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;

/** Hai giao dịch thật. Dùng chốt đồng bộ để giữ giao dịch thứ nhất qua lúc giao dịch thứ hai vào. */
@SpringBootTest(properties = "bluemoon.db.khoa-ky=CHA")
@VoiQuyenQuanTri
class KhoaKyChaTest {
    @Autowired CanHoService canHo;
    @Autowired HoService ho;
    @Autowired KhoanThuService phi;
    @Autowired KyThuService ky;
    @Autowired NopTienService nop;
    @Autowired JdbcTemplate sql;
    @Autowired TransactionTemplate tx;
    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private Long kyId;
    private Long khoan;

    @BeforeEach
    void tao() {
        var can = canHo.tao(CuDanTest.canHo("KK01", "70"));
        ho.tao(CuDanTest.ho("HKK1", can.getId(), "Chủ hộ"));
        var k = phi.tao(ThuPhiTest.khoanThu("KCHA", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "500.000"), "admin");
        kyId = ky.lapKy(k.getId(), ThuPhiTest.thang(9, 2026), "admin").kyThu().getId();
        khoan = ky.dsPhaiThu(kyId).getFirst().getId();
    }

    @AfterEach
    void don() throws Exception {
        pool.shutdownNow();
        assertThat(pool.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
        for (var bang : List.of("lan_nop", "khoan_phai_thu", "ky_thu", "khoan_thu", "ho", "can_ho", "nhat_ky_kiem_toan")) {
            sql.update("delete from " + bang);
        }
    }

    private Long ghi() {
        var f = new NopTienForm();
        f.setKhoanPhaiThuId(khoan);
        f.setMaPhien(UUID.randomUUID().toString());
        f.setSoTien("100.000");
        return nop.ghi(f, "admin").lanNop().getId();
    }

    private <T> Future<T> vaoSau(Callable<T> viec) {
        var ctx = SecurityContextHolder.getContext();
        var vao = new CountDownLatch(1);
        var f = pool.submit(() -> {
            SecurityContextHolder.setContext(ctx);
            try {
                vao.countDown();
                return viec.call();
            } finally {
                SecurityContextHolder.clearContext();
            }
        });
        try {
            assertThat(vao.await(3, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
        assertThatThrownBy(() -> f.get(200, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
        return f;
    }

    @Test
    void chotChoGhiNopCommit() throws Exception {
        var sau = tx.execute(s -> {
            ghi();
            return vaoSau(() -> ky.chotKy(kyId, "admin").isDaChot());
        });
        assertThat(sau.get(5, TimeUnit.SECONDS)).isTrue();
        assertThat(sql.queryForObject("select so_da_thu from khoan_phai_thu where id=?", Long.class, khoan)).isEqualTo(100000);
    }

    @ParameterizedTest
    @ValueSource(strings = {"nop", "huy", "suaPhieu", "suaKhoan"})
    void chotTruocThiKhongDuocGhiSau(String viec) {
        Long phieu = ghi();
        var sau = tx.execute(s -> {
            ky.chotKy(kyId, "admin");
            return vaoSau(() -> {
                switch (viec) {
                    case "nop" -> ghi();
                    case "huy" -> nop.huy(phieu, new HuyGiaoDichForm("Sai tiền"), "admin");
                    case "suaPhieu" -> nop.dieuChinh(phieu, new DieuChinhGiaoDichForm("120.000", "Sai tiền"), "admin");
                    case "suaKhoan" -> ky.dieuChinhPhaiThu(khoan, new DieuChinhPhaiThuForm("400.000", "Miễn giảm", null));
                    default -> throw new AssertionError(viec);
                }
                return null;
            });
        });
        assertThatThrownBy(() -> sau.get(5, TimeUnit.SECONDS)).isInstanceOf(ExecutionException.class)
                .hasCauseInstanceOf(NghiepVuException.class).hasMessageContaining("chốt");
        assertThat(sql.queryForObject("select count(*) from lan_nop where trang_thai='HOP_LE'", Long.class)).isOne();
        assertThat(sql.queryForObject("select so_da_thu from khoan_phai_thu where id=?", Long.class, khoan)).isEqualTo(100000);
    }

    @Test
    void chotRollbackThiNguoiDangChoVanNopDuoc() throws Exception {
        var sau = tx.execute(s -> {
            ky.chotKy(kyId, "admin");
            s.setRollbackOnly();
            return vaoSau(this::ghi);
        });
        assertThat(sau.get(5, TimeUnit.SECONDS)).isNotNull();
        assertThat(ky.lay(kyId).isDaChot()).isFalse();
    }

    @Test
    void chotKhongQuetKhoaCon() {
        tx.executeWithoutResult(s -> {
            sql.queryForList("select id from khoan_phai_thu where id=? for update", khoan);
            var ctx = SecurityContextHolder.getContext();
            var f = pool.submit(() -> {
                SecurityContextHolder.setContext(ctx);
                try {
                    return ky.chotKy(kyId, "admin").isDaChot();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
            assertThat(f).succeedsWithin(java.time.Duration.ofSeconds(2)).isEqualTo(true);
        });
    }
}
