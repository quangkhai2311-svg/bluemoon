package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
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
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.ThaoTacThu;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaGhiNop;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;
import vn.edu.hust.bluemoon.thuphi.service.ThongKeService;

/**
 * Chốt sổ tranh chấp với ghi nộp, và quy tắc sửa phiếu theo ngày lập.
 * Không dùng @Transactional trên lớp để mỗi luồng chạy giao dịch CSDL riêng.
 */
@SpringBootTest
@VoiQuyenQuanTri
class ChotSoVaSuaPhieuTest {

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired NopTienService nopTienService;
    @Autowired ThongKeService thongKeService;
    @Autowired TransactionTemplate tx;
    @Autowired JdbcTemplate jdbc;
    @Autowired DbGateway db;

    final ExecutorService luongKhac = Executors.newSingleThreadExecutor();
    Long kyId;
    List<Long> phaiThuIds;

    @BeforeEach
    void chuanBi() {
        donSach();
        for (int i = 1; i <= 2; i++) {
            var c = canHoService.tao(CuDanTest.canHo("CS10" + i, "80"));
            hoService.tao(CuDanTest.ho("HCS" + i, c.getId(), "Chủ Hộ " + (i == 1 ? "Một" : "Hai")));
        }
        var k = khoanThuService.tao(ThuPhiTest.khoanThu("CS_DV", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "500.000"), "admin");
        kyId = kyThuService.lapKy(k.getId(), ThuPhiTest.thang(9, 2026), "admin").kyThu().getId();
        phaiThuIds = kyThuService.dsPhaiThu(kyId).stream().map(p -> p.getId()).toList();
    }

    @AfterEach
    void ketThuc() {
        luongKhac.shutdownNow();
        donSach();
    }

    private void donSach() {
        for (String bang : List.of("lan_nop", "khoan_phai_thu", "ky_thu", "dong_gop", "dot_dong_gop", "khoan_thu", "ho", "can_ho", "nhat_ky_kiem_toan")) {
            jdbc.update("delete from " + bang);
        }
    }

    private KetQuaGhiNop nop(int ho, String soTien, String nguoiThu) {
        NopTienForm f = new NopTienForm();
        f.setKhoanPhaiThuId(phaiThuIds.get(ho));
        f.setMaPhien(UUID.randomUUID().toString());
        f.setSoTien(soTien);
        return nopTienService.ghi(f, nguoiThu);
    }

    private <T> Future<T> chayLuongKhac(Callable<T> viec) {
        SecurityContext ctx = SecurityContextHolder.getContext();
        return luongKhac.submit(() -> {
            SecurityContextHolder.setContext(ctx);
            try {
                return viec.call();
            } finally {
                SecurityContextHolder.clearContext();
            }
        });
    }

    private static void dangCho(Future<?> f) {
        assertThatThrownBy(() -> f.get(700, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
    }

    private long tongDaGhi() {
        return jdbc.queryForObject("select coalesce(sum(so_tien), 0) from lan_nop where trang_thai = 'HOP_LE'", Long.class);
    }

    @Test
    void chotSoPhaiChoLanNopDangGhiNenTongLucChotLaTongCuoiCung() throws Exception {
        Future<Long> tongLucChot = tx.execute(s -> {
            nop(0, "200.000", "admin");
            Future<Long> f = chayLuongKhac(() -> {
                kyThuService.chotKy(kyId, "admin");
                return tongDaGhi();
            });
            dangCho(f);
            return f;
        });
        assertThat(tongLucChot.get(5, TimeUnit.SECONDS)).isEqualTo(200_000);
        assertThat(tongDaGhi()).isEqualTo(200_000);
    }

    @Test
    void lanNopDenTrongLucDangChotSoBiTuChoi() {
        Future<KetQuaGhiNop> lanNop = tx.execute(s -> {
            kyThuService.chotKy(kyId, "admin");
            Future<KetQuaGhiNop> f = chayLuongKhac(() -> nop(0, "200.000", "admin"));
            dangCho(f);
            return f;
        });
        assertThatThrownBy(() -> lanNop.get(5, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class).hasCauseInstanceOf(NghiepVuException.class);
        assertThat(tongDaGhi()).isZero();
        assertThat(layPhaiThu(phaiThuIds.getFirst()).getSoDaThu()).isEqualByComparingTo("0");
    }

    @Test
    void haiHoNopCungKyKhongPhaiChoNhau() {
        // H2 không có khóa đọc: hai người cùng đọc một kỳ phải lần lượt, mỗi lượt vài ms.
        assumeFalse(jdbc.<Boolean>execute((ConnectionCallback<Boolean>) c -> "H2".equals(c.getMetaData().getDatabaseProductName())));
        tx.executeWithoutResult(s -> {
            nop(0, "200.000", "admin");
            assertThat(chayLuongKhac(() -> nop(1, "300.000", "admin"))).succeedsWithin(java.time.Duration.ofSeconds(2));
        });
        assertThat(tongDaGhi()).isEqualTo(500_000);
    }

    @Test
    void phieuNgayCuChiQuanTriSuaDuocVaPhieuMoiGiuNgayThuNguoiThuGoc() {
        SecurityContext quanTri = SecurityContextHolder.getContext();
        Long id = nop(0, "200.000", "thuquy").lanNop().getId();
        LocalDateTime ngayThu = LocalDate.now().minusMonths(2).withDayOfMonth(10).atTime(9, 30);
        jdbc.update("update lan_nop set thoi_diem = ? where id = ?", ngayThu, id);

        SecurityContextHolder.setContext(new SecurityContextImpl(new UsernamePasswordAuthenticationToken("thuquy", "x",
                AuthorityUtils.createAuthorityList("perm:khoan_phai_thu:r", "perm:khoan_phai_thu:w", "perm:lan_nop:r", "perm:lan_nop:w"))));
        assertThat(nopTienService.layLanNopDto(id).coTheSuaHuy()).isFalse();
        assertThat(nopTienService.layLanNopDto(id).lyDoKhongSuaHuy()).contains("trong ngày lập");
        assertThatThrownBy(() -> nopTienService.huy(id, new HuyGiaoDichForm("Ghi nhầm"), "thuquy"))
                .isInstanceOf(NghiepVuException.class).hasMessageContaining("trong ngày lập");
        assertThatThrownBy(() -> nopTienService.dieuChinh(id, new DieuChinhGiaoDichForm("250.000", "Ghi nhầm"), "thuquy"))
                .isInstanceOf(NghiepVuException.class).hasMessageContaining("trong ngày lập");

        SecurityContextHolder.setContext(quanTri);
        var moi = nopTienService.dieuChinh(id, new DieuChinhGiaoDichForm("250.000", "Sửa theo biên lai"), "admin");
        assertThat(moi.thoiDiem()).isEqualTo(ngayThu);
        assertThat(moi.nguoiThu()).isEqualTo("thuquy");
        var goc = nopTienService.layLanNopDto(id);
        assertThat(goc.nguoiHuy()).isEqualTo("admin");
        assertThat(goc.thoiDiemHuy().toLocalDate()).isEqualTo(LocalDate.now());

        String ngay = ngayThu.toLocalDate().toString();
        assertThat(thongKeService.thongKe(ngay, ngay).tongBatBuoc()).isEqualByComparingTo("250000");
        String nay = LocalDate.now().toString();
        assertThat(thongKeService.thongKe(nay, nay).tongBatBuoc()).isEqualByComparingTo("0");
    }

    /** Service chỉ khóa phiếu; khoản phải thu của phiếu phải được khóa kèm. */
    @Test
    void khoaPhieuThiKhoaLuonKhoanPhaiThu() {
        Long id = nop(0, "200.000", "admin").lanNop().getId();
        ThaoTacThu.chay(() -> tx.executeWithoutResult(s -> {
            db.layDeSua(LanNop.class, id);
            dangCho(chayLuongKhac(() -> jdbc.update("update khoan_phai_thu set ly_do = 'x' where id = ?", phaiThuIds.getFirst())));
        }));
    }

    private void docKyRoiChotTrenLuongKhac() {
        assertThat(kyThuService.lay(kyId).isDaChot()).isFalse();
        try {
            chayLuongKhac(() -> kyThuService.chotKy(kyId, "admin")).get(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private void sauKhiLuongKhacChot(Runnable thaoTac) {
        assertThatThrownBy(() -> tx.executeWithoutResult(s -> {
            docKyRoiChotTrenLuongKhac();
            thaoTac.run();
        })).isInstanceOf(NghiepVuException.class).hasMessageContaining("chốt sổ");
        assertThat(kyThuService.lay(kyId).isDaChot()).isTrue();
    }

    @Test
    void khongGhiNopKhiGiaoDichNgoaiDaDocKyCu() {
        sauKhiLuongKhacChot(() -> nop(0, "200.000", "admin"));
        assertThat(tongDaGhi()).isZero();
    }

    @Test
    void khongHuyKhiGiaoDichNgoaiDaDocKyCu() {
        Long id = nop(0, "200.000", "admin").lanNop().getId();
        sauKhiLuongKhacChot(() -> nopTienService.huy(id, new HuyGiaoDichForm("Sai tiền"), "admin"));
        assertThat(tongDaGhi()).isEqualTo(200_000);
    }

    @Test
    void khongSuaKhiGiaoDichNgoaiDaDocKyCu() {
        Long id = nop(0, "200.000", "admin").lanNop().getId();
        sauKhiLuongKhacChot(() -> nopTienService.dieuChinh(id,
                new DieuChinhGiaoDichForm("250.000", "Sai tiền"), "admin"));
        assertThat(tongDaGhi()).isEqualTo(200_000);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void haiDuongLapLaiKhongDungKyCu(boolean quaLapKy) {
        Long khoanId = kyThuService.lay(kyId).getKhoanThu().getId();
        var can = canHoService.tao(CuDanTest.canHo("CS103", "80"));
        hoService.tao(CuDanTest.ho("HCS3", can.getId(), "Chủ Hộ Ba"));
        sauKhiLuongKhacChot(() -> {
            if (quaLapKy) kyThuService.lapKy(khoanId, ThuPhiTest.thang(9, 2026), "admin");
            else kyThuService.lapLai(kyId);
        });
        assertThat(kyThuService.dsPhaiThu(kyId)).hasSize(2);
    }

    @Test
    void giaoDichRepeatableReadKhoaKyVaNhanRaKyDaChot() {
        var rr = new TransactionTemplate(tx.getTransactionManager());
        rr.setIsolationLevel(TransactionTemplate.ISOLATION_REPEATABLE_READ);
        rr.executeWithoutResult(s -> nop(0, "200.000", "admin"));
        kyThuService.chotKy(kyId, "admin");
        assertThatThrownBy(() -> rr.executeWithoutResult(s -> nop(1, "100.000", "admin")))
                .isInstanceOf(NghiepVuException.class).hasMessageContaining("chốt sổ");
        assertThat(tongDaGhi()).isEqualTo(200_000);
    }

    @Test
    void khongGhiTrenSnapshotRepeatableReadDaCu() {
        var rr = new TransactionTemplate(tx.getTransactionManager());
        rr.setIsolationLevel(TransactionTemplate.ISOLATION_REPEATABLE_READ);
        assertThatThrownBy(() -> rr.executeWithoutResult(s -> {
            docKyRoiChotTrenLuongKhac();
            nop(0, "200.000", "admin");
        })).isInstanceOfAny(NghiepVuException.class, org.springframework.dao.ConcurrencyFailureException.class,
                jakarta.persistence.LockTimeoutException.class, jakarta.persistence.PessimisticLockException.class);
        assertThat(kyThuService.lay(kyId).isDaChot()).isTrue();
        assertThat(tongDaGhi()).isZero();
    }

    private KhoanPhaiThu layPhaiThu(Long id) {
        return db.tim(KhoanPhaiThu.class, id);
    }
}
