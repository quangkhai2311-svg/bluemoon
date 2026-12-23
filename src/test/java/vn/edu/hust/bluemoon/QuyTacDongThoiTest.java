package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import jakarta.persistence.PessimisticLockException;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.cauhinh.db.DieuTietDeadlock;
import vn.edu.hust.bluemoon.cauhinh.db.ThuLaiKhiDeadlockAspect;
import vn.edu.hust.bluemoon.cauhinh.db.UuTien;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.taikhoan.dto.ThongTinCaNhanForm;
import vn.edu.hust.bluemoon.taikhoan.service.CaNhanService;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;

/** Quy tắc đồng thời trong QUY_TAC_THIET_KE.md mục 4: ngăn race, khóa hẹp, phát hiện deadlock rồi chạy lại. */
@SpringBootTest
@VoiQuyenQuanTri
class QuyTacDongThoiTest {

    @Autowired ApplicationContext context;
    @Autowired DataSource dataSource;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate tx;
    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired CaNhanService caNhanService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired DieuTietDeadlock dieuTiet;
    @Autowired PasswordEncoder encoder;
    @MockitoSpyBean NhatKyKiemToanService nhatKyService;

    private final ExecutorService pool = Executors.newFixedThreadPool(4);

    @BeforeEach
    void donTruoc() {
        don();
    }

    @AfterEach
    void donSau() throws Exception {
        pool.shutdownNow();
        pool.awaitTermination(10, TimeUnit.SECONDS);
        don();
    }

    private void don() {
        ((Map<?, ?>) ReflectionTestUtils.getField(dieuTiet, "theoBang")).clear();
        for (String bang : List.of("lan_nop", "khoan_phai_thu", "ky_thu", "khoan_thu", "tam_tru_tam_vang", "bien_dong",
                "nhan_khau", "ho", "can_ho", "nhat_ky_kiem_toan")) {
            jdbc.update("delete from " + bang);
        }
        jdbc.update("delete from tai_khoan where ten_dang_nhap like 'dongthoi%'");
    }

    private <T> Future<T> chayLuongKhac(Callable<T> viec) {
        SecurityContext ctx = SecurityContextHolder.getContext();
        return pool.submit(() -> {
            SecurityContextHolder.setContext(ctx);
            try {
                return viec.call();
            } finally {
                SecurityContextHolder.clearContext();
            }
        });
    }

    /** Làm {@code viec} trong một giao dịch, báo {@code daKhoa} rồi giữ khóa tới khi được thả. */
    private Future<?> giuKhoa(Runnable viec, CountDownLatch daKhoa, CountDownLatch tha) {
        return chayLuongKhac(() -> {
            tx.executeWithoutResult(s -> {
                viec.run();
                daKhoa.countDown();
                try {
                    tha.await(10, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            return null;
        });
    }

    private Long taoHo(String ma) {
        var can = canHoService.tao(CuDanTest.canHo("C" + ma, "80"));
        return hoService.tao(CuDanTest.ho("H" + ma, can.getId(), "Chủ Hộ")).getId();
    }

    private Long taoPhi(String ma) {
        return khoanThuService.tao(
                ThuPhiTest.khoanThu(ma, LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "1.000"), "admin").getId();
    }

    private static CannotAcquireLockException loiKhoa(String sqlState, int ma) {
        return new CannotAcquireLockException("giả lập", new SQLException("giả lập", sqlState, ma));
    }

    // ----- Quy tắc tĩnh -----

    @Test
    void truyVanKhoaKhongDungHamTrenCot() {
        var loi = new ArrayList<String>();
        for (var repo : context.getBeansOfType(Repository.class).values()) {
            for (Class<?> giaoDien : AopUtils.getTargetClass(repo).getInterfaces()) kiemTraKhoa(giaoDien, loi);
            for (Class<?> giaoDien : repo.getClass().getInterfaces()) kiemTraKhoa(giaoDien, loi);
        }
        assertThat(loi).as("Tìm ID trước rồi khóa theo khóa chính").isEmpty();
    }

    private static void kiemTraKhoa(Class<?> repo, List<String> loi) {
        if (!repo.getName().startsWith("vn.edu.hust.bluemoon.")) return;
        for (Method m : repo.getDeclaredMethods()) {
            if (!AnnotatedElementUtils.hasAnnotation(m, Lock.class)) continue;
            Query q = AnnotatedElementUtils.findMergedAnnotation(m, Query.class);
            boolean quetBang = q == null ? m.getName().contains("IgnoreCase") || m.getName().contains("Containing")
                    : q.value().toLowerCase().matches("(?s).*(lower\\(|upper\\(|\\slike\\s).*");
            if (quetBang) loi.add(repo.getSimpleName() + "." + m.getName());
        }
    }

    /** Khóa một dòng phải qua DbGateway để có thứ tự, dòng cha và dữ liệu mới nhất; repository chỉ chứa câu lệnh CSDL. */
    @Test
    void repositoryChiCoCauLenhVaKhongTuKhoaMotDong() {
        var loi = new ArrayList<String>();
        for (var repo : context.getBeansOfType(Repository.class).values()) {
            for (Class<?> giaoDien : repo.getClass().getInterfaces()) {
                if (!giaoDien.getName().startsWith("vn.edu.hust.bluemoon.")) continue;
                for (Method m : giaoDien.getDeclaredMethods()) {
                    boolean khoaMotDong = AnnotatedElementUtils.hasAnnotation(m, Lock.class)
                            && !java.util.Collection.class.isAssignableFrom(m.getReturnType());
                    if (m.isDefault() && !m.isBridge() || khoaMotDong) loi.add(giaoDien.getSimpleName() + "." + m.getName());
                }
            }
        }
        assertThat(loi).isEmpty();
    }

    @Test
    void chiGiaoDichDocMoiDungRepeatableRead() {
        var loi = new ArrayList<String>();
        for (Object bean : context.getBeansWithAnnotation(Service.class).values()) {
            Class<?> lop = AopUtils.getTargetClass(bean);
            kiemTraCoLap(lop.getName(), AnnotatedElementUtils.findMergedAnnotation(lop, Transactional.class), loi);
            for (Method m : lop.getDeclaredMethods()) {
                kiemTraCoLap(lop.getName() + "." + m.getName(),
                        AnnotatedElementUtils.findMergedAnnotation(m, Transactional.class), loi);
            }
        }
        assertThat(loi).isEmpty();
    }

    private static void kiemTraCoLap(String ten, Transactional t, List<String> loi) {
        if (t != null && !t.readOnly() && t.isolation() != Isolation.DEFAULT && t.isolation() != Isolation.READ_COMMITTED) {
            loi.add(ten);
        }
    }

    /** Khai trên hàm không được theo dõi deadlock thì không có tác dụng gì mà cũng không ai biết. */
    @Test
    void uuTienChiKhaiTrenHamGhi() {
        var loi = new ArrayList<String>();
        var coKhai = new ArrayList<String>();
        for (Object bean : context.getBeansWithAnnotation(Service.class).values()) {
            for (Method m : AopUtils.getTargetClass(bean).getDeclaredMethods()) {
                if (!AnnotatedElementUtils.hasAnnotation(m, UuTien.class)) continue;
                coKhai.add(m.getName());
                List<?> bangGhi = ReflectionTestUtils.invokeMethod(ThuLaiKhiDeadlockAspect.class, "docBangGhi", m);
                if (bangGhi.isEmpty()) loi.add(m.toString());
            }
        }
        assertThat(coKhai).isNotEmpty();
        assertThat(loi).isEmpty();
    }

    @Test
    void ketNoiMacDinhLaReadCommitted() throws Exception {
        try (Connection c = dataSource.getConnection()) {
            assertThat(c.getTransactionIsolation()).isEqualTo(Connection.TRANSACTION_READ_COMMITTED);
        }
    }

    // ----- Phát hiện và phục hồi -----

    @Test
    void deadlockThiRollbackSachRoiChayLai() {
        taoHo("R1");
        Long kyId = kyThuService.lapKy(taoPhi("R_DV"), ThuPhiTest.thang(9, 2026), "admin").kyThu().getId();
        doThrow(loiKhoa("40001", 1213))
                .doThrow(new PessimisticLockException("giả lập", new SQLException("giả lập", "40001", 40001)))
                .doCallRealMethod()
                .when(nhatKyService).ghi(eq("CHOT_KY_THU"), any(), any());

        assertThat(kyThuService.chotKy(kyId, "admin").isDaChot()).isTrue();

        verify(nhatKyService, times(3)).ghi(eq("CHOT_KY_THU"), any(), any());
        assertThat(kyThuService.lay(kyId).isDaChot()).isTrue();
        assertThat(jdbc.queryForObject("select count(*) from nhat_ky_kiem_toan where hanh_dong='CHOT_KY_THU'", Long.class))
                .isEqualTo(1);
    }

    @Test
    void thuBaLanKhongDuocThiBaoLoiVaKhongGhiGi() {
        taoHo("R2");
        Long kyId = kyThuService.lapKy(taoPhi("R_DV2"), ThuPhiTest.thang(9, 2026), "admin").kyThu().getId();
        doThrow(loiKhoa("40001", 1213)).when(nhatKyService).ghi(eq("CHOT_KY_THU"), any(), any());

        assertThatThrownBy(() -> kyThuService.chotKy(kyId, "admin")).isInstanceOf(CannotAcquireLockException.class);

        verify(nhatKyService, times(3)).ghi(eq("CHOT_KY_THU"), any(), any());
        assertThat(kyThuService.lay(kyId).isDaChot()).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"HYT00, 50200", "40001, 1205"})
    void hetGioChoKhoaThiKhongThuLai(String sqlState, int ma) {
        taoHo("R3");
        Long kyId = kyThuService.lapKy(taoPhi("R_DV3"), ThuPhiTest.thang(9, 2026), "admin").kyThu().getId();
        doThrow(loiKhoa(sqlState, ma)).when(nhatKyService).ghi(eq("CHOT_KY_THU"), any(), any());

        assertThatThrownBy(() -> kyThuService.chotKy(kyId, "admin")).isInstanceOf(CannotAcquireLockException.class);

        verify(nhatKyService, times(1)).ghi(eq("CHOT_KY_THU"), any(), any());
    }

    @Test
    void bangNhieuDeadlockThiXepHangBangKhacVanChayNgay() throws Exception {
        taoHo("X1");
        Long phiA = taoPhi("X_A");
        Long phiB = taoPhi("X_B");
        dieuTiet.ghiNhan(Collections.nCopies(6, "ky_thu"));
        var dangGiu = new CountDownLatch(1);
        var tha = new CountDownLatch(1);
        // Giữ lượt của bảng ky_thu, chưa hề khóa dòng nào trong CSDL.
        var giu = chayLuongKhac(() -> {
            try (var luot = dieuTiet.xepHang(List.of("ky_thu"), 0, System.nanoTime())) {
                dangGiu.countDown();
                tha.await(10, TimeUnit.SECONDS);
            }
            return null;
        });
        assertThat(dangGiu.await(5, TimeUnit.SECONDS)).isTrue();

        var lapKy = chayLuongKhac(() -> kyThuService.lapKy(phiA, ThuPhiTest.thang(9, 2026), "admin"));
        chayLuongKhac(() -> taoHo("X2")).get(2, TimeUnit.SECONDS);
        assertThat(lapKy.isDone()).as("ghi ky_thu phải chờ tới lượt").isFalse();
        tha.countDown();
        lapKy.get(5, TimeUnit.SECONDS);
        giu.get(5, TimeUnit.SECONDS);
        assertThat(kyThuService.lapKy(phiB, ThuPhiTest.thang(9, 2026), "admin")).as("lượt đã được trả").isNotNull();
    }

    // ----- Hai người làm cùng lúc -----

    @Test
    void haiNguoiLapKyDauTienChoHaiKhoanMoiDeuXong() throws Exception {
        taoHo("L1");
        for (int i = 0; i < 15; i++) {
            var cung = new CyclicBarrier(2);
            var viec = new ArrayList<Future<?>>();
            for (Long phi : List.of(taoPhi("LA" + i), taoPhi("LB" + i))) {
                viec.add(chayLuongKhac(() -> {
                    cung.await(5, TimeUnit.SECONDS);
                    return kyThuService.lapKy(phi, ThuPhiTest.thang(9, 2026), "admin");
                }));
            }
            for (var v : viec) v.get(15, TimeUnit.SECONDS);
        }
        assertThat(jdbc.queryForObject("select count(*) from ky_thu", Long.class)).isEqualTo(30);
    }

    /** Khóa đọc hộ rồi mới nâng lên khóa ghi thì hai yêu cầu này deadlock trên MySQL. */
    @Test
    void chuHoCungBamChuyenDiHaiLanKhongDeadlock() throws Exception {
        long truoc = dieuTiet.soDeadlock();
        for (int i = 0; i < 10; i++) {
            Long ho = taoHo("U" + i);
            Long nk = nhanKhauService.them(ho, CuDanTest.nhanKhau("NKU" + i, "Nguyễn Văn Dũng", "2000-01-01"), "canbo").getId();
            jdbc.update("update ho set chu_ho_id = ? where id = ?", nk, ho);
            var cung = new CyclicBarrier(2);
            var viec = new ArrayList<Future<?>>();
            for (int k = 0; k < 2; k++) {
                viec.add(chayLuongKhac(() -> {
                    cung.await(5, TimeUnit.SECONDS);
                    return nhanKhauService.chuyenDi(ho, nk, CuDanTest.chuyenDi(LocalDate.now().toString()), "canbo");
                }));
            }
            int xong = 0;
            for (var v : viec) {
                try {
                    v.get(10, TimeUnit.SECONDS);
                    xong++;
                } catch (java.util.concurrent.ExecutionException e) {
                    assertThat(e.getCause()).isInstanceOf(vn.edu.hust.bluemoon.chung.NghiepVuException.class);
                }
            }
            assertThat(xong).isEqualTo(1);
            jdbc.update("update ho set chu_ho_id = null where id = ?", ho);
        }
        assertThat(dieuTiet.soDeadlock()).isEqualTo(truoc);
        assertThat((Map<?, ?>) ReflectionTestUtils.getField(dieuTiet, "theoBang")).as("số deadlock đã gặp").isEmpty();
    }

    @Test
    void chuyenDenPhaiThayNgayChuyenDiVuaGhi() throws Exception {
        Long ho1 = taoHo("D1");
        Long ho2 = taoHo("D2");
        LocalDate nay = LocalDate.now();
        Long nk = nhanKhauService.them(ho1, CuDanTest.nhanKhau("NKDT", "Nguyễn Văn Dũng", "2000-01-01"), "canbo").getId();
        jdbc.update("update bien_dong set ngay_hieu_luc = ? where nhan_khau_id = ?", nay.minusDays(30), nk);
        var daKhoa = new CountDownLatch(1);
        var tha = new CountDownLatch(1);
        var chuyenDi = giuKhoa(() -> nhanKhauService.chuyenDi(ho1, nk, CuDanTest.chuyenDi(nay.minusDays(2).toString()), "canbo"),
                daKhoa, tha);
        assertThat(daKhoa.await(5, TimeUnit.SECONDS)).isTrue();

        var form = CuDanTest.nhanKhau("nkdt", "Nguyễn Văn Dũng", "2000-01-01");
        form.setNgayChuyenDen(nay.minusDays(10).toString());
        var chuyenDen = chayLuongKhac(() -> nhanKhauService.chuyenDen(ho2, form, "canbo"));
        Thread.sleep(500);
        assertThat(chuyenDen.isDone()).as("phải chờ lần ghi chuyển đi").isFalse();
        tha.countDown();
        chuyenDi.get(5, TimeUnit.SECONDS);

        assertThatThrownBy(() -> chuyenDen.get(10, TimeUnit.SECONDS)).hasMessageContaining("Ngày phải từ");
        assertThat(jdbc.queryForObject("select ho_id from nhan_khau where id = ?", Long.class, nk)).isEqualTo(ho1);
    }

    @Test
    void suaHoSoCuaMinhKhongChanNguoiKhac() throws Exception {
        for (String ten : List.of("dongthoi1", "dongthoi2")) {
            jdbc.update("insert into tai_khoan (ten_dang_nhap, mat_khau, ho_ten, vai_tro, hoat_dong) values (?, 'x', ?, 'CHI_XEM', true)",
                    ten, ten);
        }
        var daKhoa = new CountDownLatch(1);
        var tha = new CountDownLatch(1);
        var nguoi1 = giuKhoa(() -> suaHoSo("dongthoi1", "An"), daKhoa, tha);
        assertThat(daKhoa.await(5, TimeUnit.SECONDS)).isTrue();
        try {
            chayLuongKhac(() -> {
                suaHoSo("dongthoi2", "Bình");
                return null;
            }).get(2, TimeUnit.SECONDS);
        } finally {
            tha.countDown();
        }
        nguoi1.get(5, TimeUnit.SECONDS);
        assertThat(jdbc.queryForList("select ho_ten from tai_khoan where ten_dang_nhap like 'dongthoi%' order by ten_dang_nhap", String.class))
                .containsExactly("An", "Bình");
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void thaoTacCaNhanChoDungHangTaiKhoan(boolean doiMatKhau) throws Exception {
        String ten = "dongthoi3";
        jdbc.update("""
                insert into tai_khoan (ten_dang_nhap, mat_khau, ho_ten, vai_tro, hoat_dong)
                values (?, ?, 'An', 'CHI_XEM', true)
                """, ten, encoder.encode(CaNhanTest.CU));
        dieuTiet.ghiNhan(Collections.nCopies(6, "tai_khoan"));
        assertThat(dieuTiet.dangXepHang("tai_khoan")).isTrue();
        var batDau = new CountDownLatch(1);
        Future<?> sua;
        try (var luot = dieuTiet.xepHang(List.of("tai_khoan"), 0, System.nanoTime())) {
            sua = chayLuongKhac(() -> {
                dangNhapCaNhan(ten);
                batDau.countDown();
                if (doiMatKhau) {
                    caNhanService.doiMatKhau(ten, CaNhanTest.doi(CaNhanTest.CU, CaNhanTest.MOI, CaNhanTest.MOI));
                } else {
                    suaHoSo(ten, "Bình");
                }
                return null;
            });
            assertThat(batDau.await(3, TimeUnit.SECONDS)).isTrue();
            assertThatThrownBy(() -> sua.get(500, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
        }
        sua.get(5, TimeUnit.SECONDS);
        if (doiMatKhau) {
            String hash = jdbc.queryForObject("select mat_khau from tai_khoan where ten_dang_nhap=?", String.class, ten);
            assertThat(encoder.matches(CaNhanTest.MOI, hash)).isTrue();
        } else {
            assertThat(jdbc.queryForObject("select ho_ten from tai_khoan where ten_dang_nhap=?", String.class, ten))
                    .isEqualTo("Bình");
        }
    }

    private void dangNhapCaNhan(String ten) {
        SecurityContextHolder.setContext(new SecurityContextImpl(
                new UsernamePasswordAuthenticationToken(ten, "x", AuthorityUtils.createAuthorityList("perm:ho:r"))));
    }

    private void suaHoSo(String ten, String hoTen) {
        dangNhapCaNhan(ten);
        var form = new ThongTinCaNhanForm();
        form.setHoTen(hoTen);
        caNhanService.capNhatThongTin(ten, form);
    }
}
