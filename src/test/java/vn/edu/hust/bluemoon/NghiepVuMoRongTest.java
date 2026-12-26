package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.cudan.service.TamTruService;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.KyThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.CongNoService;
import vn.edu.hust.bluemoon.thuphi.service.DongGopService;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;
import vn.edu.hust.bluemoon.thuphi.service.ThongKeService;

/** Kiểm thử các nghiệp vụ mở rộng: hủy phiếu có lý do, tiền mặt/CK, đếm in bản sao, thông báo phí, quá hạn, đổi chủ hộ, tạm trú sắp hết hạn. */
@SpringBootTest
@Transactional(isolation = Isolation.REPEATABLE_READ)
@VoiQuyenQuanTri
class NghiepVuMoRongTest {

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired TamTruService tamTruService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired NopTienService nopTienService;
    @Autowired DongGopService dongGopService;
    @Autowired CongNoService congNoService;
    @Autowired ThongKeService thongKeService;
    @Autowired NhatKyKiemToanService nhatKyService;
    @Autowired DbGateway db;

    private static KyThuForm kyForm(int thang, int nam, String hanNop) {
        KyThuForm f = new KyThuForm();
        f.setThang(thang);
        f.setNam(nam);
        f.setHanNop(hanNop);
        return f;
    }

    @Test
    void huyPhieuThuHoanCongNoLoaiKhoiThongKeVaGhiAuditLog() {
        var ch = canHoService.tao(CuDanTest.canHo("MR101", "80"));
        Ho ho = hoService.tao(CuDanTest.ho("HMR1", ch.getId(), "Nguyễn Văn Mở Rộng"));
        KhoanThu kt = khoanThuService.tao(ThuPhiTest.khoanThu("MR_DV", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "500.000"), "admin");
        KyThu ky = kyThuService.lapKy(kt.getId(), kyForm(5, 2026, "2026-05-15"), "admin").kyThu();
        KhoanPhaiThu pt = kyThuService.dsPhaiThu(ky.getId()).stream()
                .filter(p -> p.getHo().getId().equals(ho.getId())).findFirst().orElseThrow();

        NopTienForm f = new NopTienForm();
        f.setKhoanPhaiThuId(pt.getId());
        f.setMaPhien(UUID.randomUUID().toString());
        f.setSoTien("300.000");
        f.setHinhThuc("CHUYEN_KHOAN");
        var lan = nopTienService.ghi(f, "admin").lanNop();

        assertThat(layPhaiThu(pt.getId()).getSoDaThu()).isEqualByComparingTo("300000");

        // Hủy thiếu lý do bị từ chối
        assertThatThrownBy(() -> nopTienService.huy(lan.getId(), new HuyGiaoDichForm("   "), "admin"))
                .isInstanceOf(NghiepVuException.class);

        // Hủy có lý do: chuyển trạng thái DA_HUY, trừ lại số đã thu, ghi audit log
        var sauHuy = nopTienService.huy(lan.getId(), new HuyGiaoDichForm("Gõ nhầm số tiền"), "admin");
        assertThat(sauHuy.trangThai()).isEqualTo("DA_HUY");
        assertThat(sauHuy.lyDoHuy()).isEqualTo("Gõ nhầm số tiền");
        assertThat(layPhaiThu(pt.getId()).getSoDaThu()).isEqualByComparingTo("0");

        // Hủy lần 2 bị từ chối
        assertThatThrownBy(() -> nopTienService.huy(lan.getId(), new HuyGiaoDichForm("Hủy lại"), "admin"))
                .isInstanceOf(NghiepVuException.class);

        // Gửi lại đúng mã phiên của phiếu đã hủy phải bị từ chối (không được báo thành công giả)
        assertThatThrownBy(() -> nopTienService.ghi(f, "admin"))
                .isInstanceOf(NghiepVuException.class);

        // Nếu truSoDaThu làm số đã thu bị âm phải fail-fast IllegalStateException
        assertThatThrownBy(() -> layPhaiThu(pt.getId()).truSoDaThu(new java.math.BigDecimal("1000")))
                .isInstanceOf(IllegalStateException.class);

        // Thống kê không cộng phiếu đã hủy
        String homNay = LocalDate.now().toString();
        var tk = thongKeService.thongKe(homNay, homNay);
        assertThat(tk.tongBatBuoc()).isEqualByComparingTo("0");

        // Có bản ghi HUY_LAN_NOP trong nhật ký kiểm toán
        assertThat(nhatKyService.dsDto(PageRequest.of(0, 20)))
                .anyMatch(n -> "HUY_LAN_NOP".equals(n.hanhDong()) && n.chiTiet().contains("Gõ nhầm số tiền"));
    }

    @Test
    void thongKeTachTienMatChuyenKhoanVaDemSoLanInBanSao() {
        var ch = canHoService.tao(CuDanTest.canHo("MR102", "50"));
        Ho ho = hoService.tao(CuDanTest.ho("HMR2", ch.getId(), "Trần Thị Minh"));
        KhoanThu kt = khoanThuService.tao(ThuPhiTest.khoanThu("MR_VS", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "300.000"), "admin");
        KyThu ky = kyThuService.lapKy(kt.getId(), kyForm(6, 2026, "2026-06-20"), "admin").kyThu();
        KhoanPhaiThu pt = kyThuService.dsPhaiThu(ky.getId()).stream()
                .filter(p -> p.getHo().getId().equals(ho.getId())).findFirst().orElseThrow();

        NopTienForm f1 = new NopTienForm();
        f1.setKhoanPhaiThuId(pt.getId());
        f1.setMaPhien(UUID.randomUUID().toString());
        f1.setSoTien("100.000");
        f1.setHinhThuc("TIEN_MAT");
        var lan1 = nopTienService.ghi(f1, "admin").lanNop();

        NopTienForm f2 = new NopTienForm();
        f2.setKhoanPhaiThuId(pt.getId());
        f2.setMaPhien(UUID.randomUUID().toString());
        f2.setSoTien("200.000");
        f2.setHinhThuc("CHUYEN_KHOAN");
        nopTienService.ghi(f2, "admin");

        // Đếm số lần in: lần 1 là bản gốc, lần 2 trở đi là bản sao
        assertThat(nopTienService.danhDauDaIn(lan1.getId()).soLanIn()).isEqualTo(1);
        assertThat(nopTienService.danhDauDaIn(lan1.getId()).soLanIn()).isEqualTo(2);
        assertThat(nopTienService.layLanNopDto(lan1.getId()).soLanIn()).isEqualTo(2);

        String homNay = LocalDate.now().toString();
        var tk = thongKeService.thongKe(homNay, homNay);
        assertThat(tk.tongTienMat()).isEqualByComparingTo("100000");
        assertThat(tk.tongChuyenKhoan()).isEqualByComparingTo("200000");
        assertThat(tk.soGiaoDichTienMat()).isEqualTo(1);
        assertThat(tk.soGiaoDichChuyenKhoan()).isEqualTo(1);
    }

    @Test
    void thongBaoPhiQuaHanVaHuyDongGop() {
        var ch = canHoService.tao(CuDanTest.canHo("MR103", "60"));
        Ho ho = hoService.tao(CuDanTest.ho("HMR3", ch.getId(), "Lê Văn Đức"));
        KhoanThu kt = khoanThuService.tao(ThuPhiTest.khoanThu("MR_QL", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "10.000"), "admin");
        LocalDate quaHan = LocalDate.now().minusDays(5);
        kyThuService.lapKy(kt.getId(), kyForm(quaHan.getMonthValue(), quaHan.getYear(), quaHan.toString()), "admin");

        KhoanThu ktTn = khoanThuService.tao(ThuPhiTest.khoanThu("MR_TN", LoaiKhoanThu.TU_NGUYEN, null, null), "admin");
        DotDongGopForm df = new DotDongGopForm();
        df.setTenDot("Đợt hè");
        df.setNgayBatDau(LocalDate.now().minusDays(1).toString());
        df.setNgayKetThuc(LocalDate.now().plusDays(10).toString());
        DotDongGop dot = khoanThuService.moDot(ktTn.getId(), df, "admin");

        // Lọc công nợ quá hạn
        var cnQuaHan = congNoService.locConThieu(quaHan.getMonthValue(), quaHan.getYear(), kt.getId(), true, null);
        assertThat(cnQuaHan.soHoQuaHan()).isEqualTo(1);
        assertThat(cnQuaHan.tongQuaHan()).isEqualByComparingTo("600000");

        // Thông báo phí tách rõ khoản bắt buộc (quá hạn) và đợt tự nguyện
        var tb = congNoService.thongBaoPhi(ho.getId(), quaHan.getMonthValue(), quaHan.getYear());
        assertThat(tb.tongConThieu()).isEqualByComparingTo("600000");
        assertThat(tb.khoanBatBuoc()).hasSize(1);
        assertThat(tb.khoanBatBuoc().getFirst().quaHan()).isTrue();
        assertThat(tb.dotTuNguyen()).extracting(d -> d.dotId()).contains(dot.getId());

        // Ghi đóng góp rồi hủy -> tổng thu đợt về 0
        DongGopForm dg = new DongGopForm();
        dg.setDotId(dot.getId());
        dg.setHoId(ho.getId());
        dg.setMaPhien(UUID.randomUUID().toString());
        dg.setSoTien("150.000");
        dg.setHinhThuc("CHUYEN_KHOAN");
        var kqDg = dongGopService.ghi(dg, "admin").dongGop();
        assertThat(dongGopService.chiTietDot(dot.getId()).tong()).isEqualByComparingTo("150000");

        dongGopService.huy(kqDg.getId(), new HuyGiaoDichForm("Nhập nhầm hộ"), "admin");
        assertThat(dongGopService.chiTietDot(dot.getId()).tong()).isEqualByComparingTo("0");
        var daHuy = dongGopService.danhDauDaIn(kqDg.getId());
        assertThat(daHuy.trangThai()).isEqualTo("DA_HUY");
        assertThat(daHuy.lyDoHuy()).isEqualTo("Nhập nhầm hộ");
        assertThat(daHuy.soLanIn()).isEqualTo(1);
    }

    @Test
    void doiChuHoGhiAuditLogVaTamTruSapHetHan() {
        var ch = canHoService.tao(CuDanTest.canHo("MR104", "70"));
        Ho ho = hoService.tao(CuDanTest.ho("HMR4", ch.getId(), "Chủ Hộ Cũ"));

        HoForm sua = CuDanTest.ho("HMR4", ch.getId(), "Chủ Hộ Mới");
        hoService.capNhat(ho.getId(), sua);
        assertThat(nhatKyService.dsDto(PageRequest.of(0, 20)))
                .anyMatch(n -> "DOI_CHU_HO".equals(n.hanhDong()) && n.chiTiet().contains("Chủ Hộ Cũ -> Chủ Hộ Mới"));

        NhanKhau nk = nhanKhauService.them(ho.getId(), CuDanTest.nhanKhau("NKMR1", "Nguyễn Tạm Trú", "1995-05-05"), "admin");
        TamTruForm tt = new TamTruForm();
        tt.setNhanKhauId(nk.getId());
        tt.setLoai(LoaiTamTru.TAM_TRU);
        tt.setTuNgay(LocalDate.now().minusDays(2).toString());
        tt.setDenNgay(LocalDate.now().plusDays(3).toString());
        tt.setDiaDiem("Hà Nội");
        tamTruService.ghi(ho.getId(), tt, "admin");

        assertThat(tamTruService.sapHetHan(7))
                .extracting(t -> t.getNhanKhau().getMaNhanKhau())
                .contains("NKMR1");
    }

    @Test
    void dieuChinhPhieuThuVaChotSoKyThuKhoaMoiThaoTac() {
        var ch = canHoService.tao(CuDanTest.canHo("MR105", "60"));
        Ho ho = hoService.tao(CuDanTest.ho("HMR5", ch.getId(), "Phạm Văn Kế Toán"));
        KhoanThu kt = khoanThuService.tao(ThuPhiTest.khoanThu("MR_KT", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "400.000"), "admin");
        KyThu ky = kyThuService.lapKy(kt.getId(), kyForm(7, 2026, "2026-07-20"), "admin").kyThu();
        KhoanPhaiThu pt = kyThuService.dsPhaiThu(ky.getId()).stream()
                .filter(p -> p.getHo().getId().equals(ho.getId())).findFirst().orElseThrow();

        NopTienForm f = new NopTienForm();
        f.setKhoanPhaiThuId(pt.getId());
        f.setMaPhien(UUID.randomUUID().toString());
        f.setSoTien("150.000");
        f.setHinhThuc("TIEN_MAT");
        var phieuCu = nopTienService.ghi(f, "admin").lanNop();

        // Điều chỉnh vượt phải thu -> bị từ chối
        assertThatThrownBy(() -> nopTienService.dieuChinh(phieuCu.getId(), new DieuChinhGiaoDichForm("500.000", "Vượt"), "admin"))
                .isInstanceOf(NghiepVuException.class);

        // Lý do điều chỉnh quá dài sau khi ghép tiền tố -> bị từ chối, không cắt cụt âm thầm
        assertThatThrownBy(() -> nopTienService.dieuChinh(phieuCu.getId(), new DieuChinhGiaoDichForm("250.000", "a".repeat(240)), "admin"))
                .isInstanceOf(NghiepVuException.class);

        // Điều chỉnh hợp lệ 150k -> 250k (hủy mềm phiếu cũ + sinh phiếu mới + cập nhật soDaThu = 250k)
        var dc = new DieuChinhGiaoDichForm("250.000", "Sửa theo biên lai giấy");
        dc.setHinhThuc("CHUYEN_KHOAN");
        var phieuMoi = nopTienService.dieuChinh(phieuCu.getId(), dc, "admin");
        assertThat(phieuMoi.soTien()).isEqualByComparingTo("250000");
        assertThat(phieuMoi.hinhThuc()).isEqualTo("CHUYEN_KHOAN");
        assertThat(nopTienService.layLanNopDto(phieuCu.getId()).trangThai()).isEqualTo("DA_HUY");
        assertThat(layPhaiThu(pt.getId()).getSoDaThu()).isEqualByComparingTo("250000");

        // Chốt sổ kỳ thu -> chặn lập lại, ghi thêm, điều chỉnh và hủy phiếu
        var kyDaChot = kyThuService.chotKy(ky.getId(), "admin");
        assertThat(kyDaChot.isDaChot()).isTrue();

        assertThatThrownBy(() -> kyThuService.lapLai(ky.getId())).isInstanceOf(NghiepVuException.class);
        assertThatThrownBy(() -> nopTienService.huy(phieuMoi.id(), new HuyGiaoDichForm("Thử hủy"), "admin"))
                .isInstanceOf(NghiepVuException.class);
        assertThatThrownBy(() -> nopTienService.dieuChinh(phieuMoi.id(), new DieuChinhGiaoDichForm("300.000", "Thử sửa"), "admin"))
                .isInstanceOf(NghiepVuException.class);

        NopTienForm f2 = new NopTienForm();
        f2.setKhoanPhaiThuId(pt.getId());
        f2.setMaPhien(UUID.randomUUID().toString());
        f2.setSoTien("100.000");
        assertThatThrownBy(() -> nopTienService.ghi(f2, "admin")).isInstanceOf(NghiepVuException.class);

        // Quản trị viên mở chốt sổ -> ghi thêm lại hoạt động bình thường
        kyThuService.moChotKy(ky.getId(), "admin");
        assertThat(nopTienService.ghi(f2, "admin").lanNop().getSoTien()).isEqualByComparingTo("100000");
        assertThat(layPhaiThu(pt.getId()).getSoDaThu()).isEqualByComparingTo("350000");
    }

    private KhoanPhaiThu layPhaiThu(Long id) {
        return db.tim(KhoanPhaiThu.class, id);
    }
}
