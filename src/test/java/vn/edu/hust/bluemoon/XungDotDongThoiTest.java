package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.concurrent.DelegatingSecurityContextCallable;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.CanHoForm;
import vn.edu.hust.bluemoon.cudan.dto.ChuyenDiForm;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.dto.NhanKhauForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.GioiTinh;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiBienDong;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.repo.BienDongRepository;
import vn.edu.hust.bluemoon.cudan.repo.TamTruTamVangRepository;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.cudan.service.TamTruService;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaDongGop;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaLapKy;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.repo.DongGopRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KyThuRepository;
import vn.edu.hust.bluemoon.thuphi.service.DongGopService;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;

/**
 * Kiểm thử xung đột đồng thời trên giao dịch CSDL thật (không bọc @Transactional trên lớp test):
 * - Tạm trú/tạm vắng trùng ngày đồng thời (US-006)
 * - Chuyển đi đồng thời trên cùng nhân khẩu (US-005)
 * - Ghi đóng góp tự nguyện cùng mã phiên đồng thời (US-012)
 * - Lập kỳ thu cùng tháng đồng thời (US-009)
 * - Chống ghi đè mất cập nhật (Lost Update) bằng @Version trên căn hộ và hộ (US-001, US-003)
 */
@SpringBootTest
@VoiQuyenQuanTri
class XungDotDongThoiTest {

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired TamTruService tamTruService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired DongGopService dongGopService;
    @Autowired TamTruTamVangRepository tamTruRepo;
    @Autowired BienDongRepository bienDongRepo;
    @Autowired DongGopRepository dongGopRepo;
    @Autowired KyThuRepository kyThuRepo;
    @Autowired KhoanPhaiThuRepository phaiThuRepo;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager giaoDich;

    @AfterEach
    void donDep() {
        for (String bang : new String[]{"dong_gop", "lan_nop", "khoan_phai_thu", "ky_thu", "dot_dong_gop",
                "khoan_thu", "tam_tru_tam_vang", "bien_dong", "nhan_khau", "ho", "can_ho"}) {
            jdbc.update("delete from " + bang);
        }
    }

    @Test
    void US006_haiDotTamTruTrungNgayCungLucChiGhiMotLan() throws Exception {
        CanHo c = canHoService.tao(CuDanTest.canHo("B101", "70"));
        Ho ho = hoService.tao(CuDanTest.ho("HB01", c.getId(), "Nguyễn Văn An"));
        NhanKhau nk = nhanKhauService.them(ho.getId(), nhanKhau("NK01"), "canbo");

        TamTruForm f1 = tamTru(nk.getId(), "2026-05-01", "2026-05-15");
        TamTruForm f2 = tamTru(nk.getId(), "2026-05-10", "2026-05-20");

        List<Object> kq = GiaoDichNopTienTest.chayCungLucBatLoi(2, () -> {
            TamTruForm f = Thread.currentThread().threadId() % 2 == 0 ? f1 : f2;
            return tamTruService.ghi(ho.getId(), f, "canbo");
        });
        assertThat(kq).filteredOn(o -> o instanceof TamTruTamVang).hasSize(1);
        assertThat(kq).filteredOn(o -> o instanceof NghiepVuException).hasSize(1);
        assertThat(jdbc.queryForObject("select count(*) from tam_tru_tam_vang", Long.class)).isEqualTo(1);
    }

    @Test
    void US005_haiLenhChuyenDiCungLucChiGhiMotBienDong() throws Exception {
        CanHo c = canHoService.tao(CuDanTest.canHo("B102", "70"));
        Ho ho = hoService.tao(CuDanTest.ho("HB02", c.getId(), "Trần Thị Bình"));
        NhanKhau nk = nhanKhauService.them(ho.getId(), nhanKhau("NK02"), "canbo");

        ChuyenDiForm f = new ChuyenDiForm();
        f.setNgayChuyenDi(LocalDate.now().toString());
        f.setNoiChuyenDen("Quận Cầu Giấy");

        List<Object> kq = GiaoDichNopTienTest.chayCungLucBatLoi(3,
                () -> nhanKhauService.chuyenDi(ho.getId(), nk.getId(), f, "canbo"));
        assertThat(kq).filteredOn(o -> o instanceof NhanKhau).hasSize(1);
        assertThat(kq).filteredOn(o -> o instanceof NghiepVuException).hasSize(2);
        long soChuyenDi = hoService.chiTiet(ho.getId()).lichSu().stream()
                .filter(b -> b.getLoai() == LoaiBienDong.CHUYEN_DI).count();
        assertThat(soChuyenDi).isEqualTo(1);
    }

    @Test
    void US012_bonLanGhiDongGopCungMaPhienCungLucKhongLoiVaChiGhiMotLan() throws Exception {
        CanHo c = canHoService.tao(CuDanTest.canHo("B103", "70"));
        Ho ho = hoService.tao(CuDanTest.ho("HB03", c.getId(), "Lê Văn Cường"));
        KhoanThu k = khoanThuService.tao(ThuPhiTest.khoanThu("QKH", LoaiKhoanThu.TU_NGUYEN, null, null), "canbothu");
        DotDongGopForm df = new DotDongGopForm();
        df.setTenDot("Đợt khuyến học");
        df.setNgayBatDau(LocalDate.now().minusDays(1).toString());
        df.setNgayKetThuc(LocalDate.now().plusDays(10).toString());
        DotDongGop dot = khoanThuService.moDot(k.getId(), df, "canbothu");

        DongGopForm f = new DongGopForm();
        f.setDotId(dot.getId());
        f.setHoId(ho.getId());
        f.setMaPhien(UUID.randomUUID().toString());
        f.setSoTien("200.000");

        List<KetQuaDongGop> kq = GiaoDichNopTienTest.chayCungLuc(4, () -> dongGopService.ghi(f, "thuquy"));
        assertThat(kq).filteredOn(r -> !r.ghiTrung()).hasSize(1);
        assertThat(kq).filteredOn(KetQuaDongGop::ghiTrung).hasSize(3);
        assertThat(jdbc.queryForObject("select count(*) from dong_gop", Long.class)).isEqualTo(1);
    }

    @Test
    void US009_bonLanLapKyCungThangCungLucKhongLoiVaKhongTrungKy() throws Exception {
        CanHo c = canHoService.tao(CuDanTest.canHo("B104", "80"));
        hoService.tao(CuDanTest.ho("HB04", c.getId(), "Phạm Văn Dũng"));
        KhoanThu k = khoanThuService.tao(ThuPhiTest.khoanThu("PDV", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7.000"), "canbothu");

        List<KetQuaLapKy> kq = GiaoDichNopTienTest.chayCungLuc(4,
                () -> kyThuService.lapKy(k.getId(), ThuPhiTest.thang(12, 2026), "canbothu"));
        assertThat(kq).filteredOn(KetQuaLapKy::kyMoi).hasSize(1);
        assertThat(jdbc.queryForObject("select count(*) from ky_thu", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from khoan_phai_thu", Long.class)).isEqualTo(1);
    }

    /** Người lập đã thấy kỳ cũ, chờ giữ nó thì người kia xóa xong: phải lập kỳ mới, không được lỗi. */
    @Test
    void US009_lapKyDungLucKyCuVuaBiHuyThiLapKyMoi() throws Exception {
        CanHo c = canHoService.tao(CuDanTest.canHo("B106", "80"));
        hoService.tao(CuDanTest.ho("HB06", c.getId(), "Đỗ Thị Hoa"));
        KhoanThu k = khoanThuService.tao(ThuPhiTest.khoanThu("PDV", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7.000"), "canbothu");
        kyThuService.lapKy(k.getId(), ThuPhiTest.thang(12, 2026), "canbothu");
        long kyCu = jdbc.queryForObject("select id from ky_thu", Long.class);

        CompletableFuture<KetQuaLapKy> lapLai = new TransactionTemplate(giaoDich).execute(t -> {
            jdbc.update("delete from khoan_phai_thu");
            jdbc.update("delete from ky_thu");
            var viec = new DelegatingSecurityContextCallable<>(() -> kyThuService.lapKy(k.getId(), ThuPhiTest.thang(12, 2026), "canbothu"));
            var kq = CompletableFuture.supplyAsync(() -> {
                try {
                    return viec.call();
                } catch (Exception e) {
                    throw new CompletionException(e);
                }
            });
            assertThatThrownBy(() -> kq.get(700, TimeUnit.MILLISECONDS)).as("đang chờ kỳ cũ").isInstanceOf(TimeoutException.class);
            return kq;
        });
        assertThat(lapLai.get(20, TimeUnit.SECONDS).kyMoi()).isTrue();
        assertThat(jdbc.queryForList("select id from ky_thu", Long.class)).hasSize(1).doesNotContain(kyCu);
        assertThat(jdbc.queryForObject("select count(*) from khoan_phai_thu", Long.class)).isEqualTo(1);
    }

    @Test
    void US001_US003_chongGhiDeMatCapNhatBangPhienBan() {
        CanHo c = canHoService.tao(CuDanTest.canHo("B105", "65"));
        CanHoForm f1 = CanHoForm.tu(c);
        CanHoForm f2 = CanHoForm.tu(c);

        f1.setDienTich(new BigDecimal("70"));
        canHoService.capNhat(c.getId(), f1);

        f2.setGhiChu("Ghi chú cũ đè lên");
        assertThatThrownBy(() -> canHoService.capNhat(c.getId(), f2))
                .isInstanceOf(NghiepVuException.class);
        assertThat(canHoService.lay(c.getId()).getDienTich()).isEqualByComparingTo("70");

        Ho ho = hoService.tao(CuDanTest.ho("HB05", c.getId(), "Vũ Thị Em"));
        HoForm hf1 = new HoForm();
        hf1.setNguoiDaiDien("Vũ Thị Em (mới)");
        hf1.setPhienBan(ho.getPhienBan());
        HoForm hf2 = new HoForm();
        hf2.setNguoiDaiDien("Người cũ ghi đè");
        hf2.setPhienBan(ho.getPhienBan());

        hoService.capNhat(ho.getId(), hf1);
        assertThatThrownBy(() -> hoService.capNhat(ho.getId(), hf2))
                .isInstanceOf(NghiepVuException.class);
        assertThat(hoService.lay(ho.getId()).getNguoiDaiDien()).isEqualTo("Vũ Thị Em (mới)");
    }

    private static NhanKhauForm nhanKhau(String ma) {
        NhanKhauForm f = new NhanKhauForm();
        f.setMaNhanKhau(ma);
        f.setHoTen("Thành viên " + ma);
        f.setNgaySinh("1995-01-01");
        f.setGioiTinh(GioiTinh.NAM);
        f.setQuanHeChuHo("Chủ hộ");
        return f;
    }

    private static TamTruForm tamTru(Long nkId, String tu, String den) {
        TamTruForm f = new TamTruForm();
        f.setNhanKhauId(nkId);
        f.setLoai(LoaiTamTru.TAM_VANG);
        f.setTuNgay(tu);
        f.setDenNgay(den);
        return f;
    }
}
