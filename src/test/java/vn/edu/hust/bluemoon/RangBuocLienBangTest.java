package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.NgungHoatDongHoForm;
import vn.edu.hust.bluemoon.cudan.service.BienDongHoService;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhPhaiThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaGhiNop;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;

/**
 * Quyết định dựa vào bảng khác: còn nợ (khoan_phai_thu) thì không đóng được hộ (ho). Ba thao tác làm hộ nợ lại đều không đụng tới bảng
 * hộ, nên trước đây hộ đã đóng vẫn còn nợ, cả khi làm lần lượt lẫn cùng lúc.
 */
@SpringBootTest
@VoiQuyenQuanTri
class RangBuocLienBangTest {

    private static final String THU_NGAN = "thungan";

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired BienDongHoService bienDongHoService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired NopTienService nopTienService;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean NhatKyKiemToanService nhatKy;

    private final ExecutorService luong = Executors.newFixedThreadPool(4);
    private Long ho;
    private Long phi;
    private Long khoan;
    private Long phieu;

    enum LamNoLai {
        HUY("HUY_LAN_NOP"), GIAM_PHIEU("DIEU_CHINH_LAN_NOP"), TANG_PHAI_THU("DIEU_CHINH_PHAI_THU");

        final String nhatKy;

        LamNoLai(String nhatKy) {
            this.nhatKy = nhatKy;
        }
    }

    @BeforeEach
    void chuanBi() {
        don();
        ho = hoService.tao(CuDanTest.ho("LB1", canHoService.tao(CuDanTest.canHo("LB1", "70")).getId(), "Chủ")).getId();
        phi = khoanThuService.tao(ThuPhiTest.khoanThu("LB_VS", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "30.000"), "admin").getId();
        khoan = lapKy(9);
        nop(khoan, "30.000");
        phieu = jdbc.queryForObject("select max(id) from lan_nop", Long.class);
    }

    @AfterEach
    void ketThuc() throws Exception {
        luong.shutdownNow();
        assertThat(luong.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        don();
    }

    private void don() {
        for (String bang : List.of("lan_nop", "khoan_phai_thu", "ky_thu", "don_gia_khoan_thu", "khoan_thu", "bien_dong", "nhan_khau",
                "ho", "can_ho", "nhat_ky_kiem_toan")) {
            jdbc.update("delete from " + bang);
        }
    }

    private Long lapKy(int thang) {
        Long ky = kyThuService.lapKy(phi, ThuPhiTest.thang(thang, 2026), "admin").kyThu().getId();
        return jdbc.queryForObject("select id from khoan_phai_thu where ky_thu_id = ?", Long.class, ky);
    }

    private KetQuaGhiNop nop(Long khoanId, String so) {
        var f = new NopTienForm();
        f.setKhoanPhaiThuId(khoanId);
        f.setMaPhien(UUID.randomUUID().toString());
        f.setSoTien(so);
        return nopTienService.ghi(f, THU_NGAN);
    }

    private void lam(LamNoLai viec) {
        switch (viec) {
            case HUY -> nopTienService.huy(phieu, new HuyGiaoDichForm("Nhầm"), THU_NGAN);
            case GIAM_PHIEU -> nopTienService.dieuChinh(phieu, new DieuChinhGiaoDichForm("20.000", "Nhầm"), THU_NGAN);
            case TANG_PHAI_THU -> kyThuService.dieuChinhPhaiThu(khoan, new DieuChinhPhaiThuForm("40.000", "Tính thiếu", null));
        }
    }

    private Object dongHo() {
        var f = new NgungHoatDongHoForm();
        f.setNgayDong(LocalDate.now().toString());
        return bienDongHoService.ngungHoatDongHo(ho, f, "admin");
    }

    private boolean daDong() {
        return hoService.lay(ho).daNgungHoatDong();
    }

    private BigDecimal no() {
        return jdbc.queryForObject("select sum(so_phai_thu - so_da_thu) from khoan_phai_thu where ho_id = ?", BigDecimal.class, ho);
    }

    /** Luồng khác luôn là quản trị viên. */
    private <T> Future<T> chayLuongKhac(Callable<T> viec) {
        var admin = SecurityContextHolder.getContext();
        return luong.submit(() -> {
            SecurityContextHolder.setContext(admin);
            try {
                return viec.call();
            } finally {
                SecurityContextHolder.clearContext();
            }
        });
    }

    /** Đủ quyền thu phí nhưng không phải quản trị viên. */
    private static void laThuNgan() {
        SecurityContextHolder.setContext(new SecurityContextImpl(new UsernamePasswordAuthenticationToken(THU_NGAN, "x",
                AuthorityUtils.createAuthorityList("perm:ho:r", "perm:can_ho:r", "perm:khoan_thu:r", "perm:ky_thu:r", "perm:ky_thu:w",
                        "perm:khoan_phai_thu:r", "perm:khoan_phai_thu:w", "perm:lan_nop:r", "perm:lan_nop:w"))));
    }

    // ----- Lần lượt -----

    @ParameterizedTest
    @EnumSource
    void hoDaDongThiChiQuanTriVienSuaDuocSoTien(LamNoLai viec) {
        dongHo();
        var admin = SecurityContextHolder.getContext();
        laThuNgan();
        assertThatThrownBy(() -> lam(viec)).isInstanceOf(NghiepVuException.class).hasMessageContaining("đã đóng");
        assertThat(nopTienService.layLanNopDto(phieu).coTheSuaHuy()).as("nút trên màn hình cũng tắt").isFalse();
        assertThat(no()).isZero();

        SecurityContextHolder.setContext(admin);
        lam(viec);
        assertThat(no()).as("nợ hiện lại để thu tiếp").isPositive();
        Long khoanNo = khoan;
        laThuNgan();
        nop(khoanNo, no().toBigInteger().toString());
        assertThat(no()).isZero();
    }

    // ----- Cùng lúc -----

    /** Có người đóng hộ khi phiếu đang sửa dở: ai xong trước cũng được, miễn bên kia bị từ chối và hộ đã đóng không còn nợ. */
    @ParameterizedTest
    @EnumSource
    void hoBiDongKhiDangSuaDoThiKhongDeLaiNo(LamNoLai viec) throws Exception {
        var admin = SecurityContextHolder.getContext();
        var dong = new AtomicReference<Future<Object>>();
        doAnswer(goi -> {
            if (dong.get() == null) {
                dong.set(luong.submit(() -> {
                    SecurityContextHolder.setContext(admin);
                    return dongHo();
                }));
                try {
                    dong.get().get(500, TimeUnit.MILLISECONDS);
                } catch (TimeoutException e) {
                    // Phiếu đã qua bước xác nhận nên bên đóng hộ phải chờ.
                }
            }
            return goi.callRealMethod();
        }).when(nhatKy).ghi(eq(viec.nhatKy), any(), any());

        laThuNgan();
        Throwable suaLoi = catchThrowable(() -> lam(viec));
        Throwable dongLoi = catchThrowable(() -> dong.get().get(10, TimeUnit.SECONDS));

        SecurityContextHolder.setContext(admin);
        assertThat(suaLoi == null).as("sửa: %s, đóng: %s", suaLoi, dongLoi).isNotEqualTo(dongLoi == null);
        if (suaLoi != null) assertThat(suaLoi).isInstanceOf(NghiepVuException.class).hasMessageContaining("đã đóng");
        else assertThat(dongLoi).hasMessageContaining("chưa nộp đủ");
        assertThat(daDong()).isEqualTo(dongLoi == null);
        assertThat(no().signum() > 0).isEqualTo(suaLoi == null);
    }

    /** Đang đóng hộ dở: bên sửa phiếu không commit được trước, và hai bên không chờ vòng. */
    @ParameterizedTest
    @EnumSource
    void dangDongHoThiBenSuaPhieuPhaiNhuong(LamNoLai viec) throws Exception {
        var dangDong = new CountDownLatch(1);
        doAnswer(goi -> {
            dangDong.countDown();
            Thread.sleep(400);
            return goi.callRealMethod();
        }).when(nhatKy).ghi(eq("DONG_HO"), any(), any());
        var dong = chayLuongKhac(this::dongHo);
        assertThat(dangDong.await(5, TimeUnit.SECONDS)).isTrue();

        laThuNgan();
        assertThatThrownBy(() -> lam(viec)).isInstanceOf(NghiepVuException.class).hasMessageContaining("đã đóng");
        dong.get(5, TimeUnit.SECONDS);
        assertThat(no()).isZero();
    }

    @ParameterizedTest
    @EnumSource
    void suaPhieuXongTruocThiKhongDongDuocHo(LamNoLai viec) {
        lam(viec);
        assertThatThrownBy(this::dongHo).hasMessageContaining("chưa nộp đủ");
        assertThat(daDong()).isFalse();
    }

    /** Hai bên lao vào nhau thật nhiều lần, không sắp đặt trước. */
    @Test
    void laoVaoNhauNhieuLanKhongBaoGioVuaDongVuaNo() throws Exception {
        int dongDuoc = 0, suaDuoc = 0;
        for (int i = 0; i < 40; i++) {
            chuanBi();
            var admin = SecurityContextHolder.getContext();
            var so = new AtomicInteger();
            GiaoDichNopTienTest.chayCungLucBatLoi(2, () -> {
                if (so.getAndIncrement() == 0) return dongHo();
                laThuNgan();
                lam(LamNoLai.HUY);
                return null;
            });
            SecurityContextHolder.setContext(admin);
            boolean no = no().signum() > 0;
            assertThat(daDong() && no).as("lần %d: hộ đã đóng mà còn nợ", i).isFalse();
            if (daDong()) dongDuoc++;
            if (no) suaDuoc++;
        }
        assertThat(dongDuoc + suaDuoc).as("lần nào cũng có đúng một bên làm được").isEqualTo(40);
    }

    /** Hai người thu hai khoản của cùng một hộ: cùng đọc hộ và cùng ghi một bảng mà không làm hỏng việc của nhau. */
    @Test
    void haiNguoiThuCungMotHoDeuXong() throws Exception {
        for (int thang = 10; thang <= 12; thang++) {
            List<Long> hai = List.of(lapKy(thang), lapKy(thang - 9));
            var so = new AtomicInteger();
            assertThat(GiaoDichNopTienTest.chayCungLucBatLoi(2, () -> nop(hai.get(so.getAndIncrement()), "30.000")))
                    .allMatch(KetQuaGhiNop.class::isInstance);
        }
        assertThat(no()).isZero();
    }

    // ----- Số CCCD -----

    @Test
    void haiNguoiThemCungSoCccdThiMotNguoiDuocBaoDungO() throws Exception {
        for (int i = 0; i < 15; i++) {
            String cccd = "0010900%05d".formatted(i);
            var so = new AtomicInteger(i * 2);
            var kq = GiaoDichNopTienTest.chayCungLucBatLoi(2, () -> {
                var f = CuDanTest.nhanKhau("LBC" + so.getAndIncrement(), "Người", "1990-01-01");
                f.setSoCccd(cccd);
                return nhanKhauService.them(ho, f, "admin");
            });
            assertThat(kq).filteredOn(NghiepVuException.class::isInstance).singleElement()
                    .satisfies(e -> assertThat(((NghiepVuException) e).getLoi()).containsKey("soCccd"));
        }
        assertThat(jdbc.queryForObject("select count(*) - count(distinct so_cccd) from nhan_khau", Long.class)).isZero();
    }
}
