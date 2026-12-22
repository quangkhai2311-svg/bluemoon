package vn.edu.hust.bluemoon.khoitao;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.baomat.QuyenChuoi;
import vn.edu.hust.bluemoon.cauhinh.db.DocHeThong;
import vn.edu.hust.bluemoon.cudan.dto.CanHoForm;
import vn.edu.hust.bluemoon.cudan.dto.ChuyenDiForm;
import vn.edu.hust.bluemoon.cudan.dto.DoiChuHoForm;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.dto.NhanKhauForm;
import vn.edu.hust.bluemoon.cudan.dto.QuanHeForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.GioiTinh;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.repo.CanHoRepository;
import vn.edu.hust.bluemoon.cudan.service.BienDongHoService;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.cudan.service.TamTruService;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanForm;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTro;
import vn.edu.hust.bluemoon.taikhoan.repo.TaiKhoanRepository;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanService;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.KhoanThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.KyThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.DongGopService;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;

/**
 * Dữ liệu giả lập cho buổi demo (profile "demo"). Chỉ nạp khi CSDL chưa có căn hộ nào.
 * Tên người, số điện thoại đều là giả; thay bằng danh mục thật của BQT khi có.
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "bluemoon.du-lieu-mau", havingValue = "true")
public class DuLieuMau implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DuLieuMau.class);
    static final String MAT_KHAU_DEMO = "matkhau123";

    private final CanHoRepository canHoRepo;
    private final DbGateway db;
    private final CanHoService canHoService;
    private final HoService hoService;
    private final NhanKhauService nhanKhauService;
    private final BienDongHoService bienDongHoService;
    private final TaiKhoanService taiKhoanService;
    private final TaiKhoanRepository taiKhoanRepo;
    private final KhoanThuService khoanThuService;
    private final KyThuService kyThuService;
    private final NopTienService nopTienService;
    private final TamTruService tamTruService;
    private final DongGopService dongGopService;

    public DuLieuMau(CanHoRepository canHoRepo, CanHoService canHoService, HoService hoService,
                     NhanKhauService nhanKhauService, BienDongHoService bienDongHoService, TaiKhoanService taiKhoanService, TaiKhoanRepository taiKhoanRepo, DbGateway db,
                     KhoanThuService khoanThuService, KyThuService kyThuService, NopTienService nopTienService,
                     TamTruService tamTruService, DongGopService dongGopService) {
        this.canHoRepo = canHoRepo;
        this.db = db;
        this.canHoService = canHoService;
        this.hoService = hoService;
        this.nhanKhauService = nhanKhauService;
        this.bienDongHoService = bienDongHoService;
        this.taiKhoanService = taiKhoanService;
        this.taiKhoanRepo = taiKhoanRepo;
        this.khoanThuService = khoanThuService;
        this.kyThuService = kyThuService;
        this.nopTienService = nopTienService;
        this.tamTruService = tamTruService;
        this.dongGopService = dongGopService;
    }

    @Override
    @DocHeThong
    @Transactional
    public void run(ApplicationArguments args) {
        if (db.docHeThong(CanHo.class, () -> canHoRepo.count()) > 0) return;
        var prev = SecurityContextHolder.getContext();
        try {
            var ctx = SecurityContextHolder.createEmptyContext();
            var auth = new UsernamePasswordAuthenticationToken("he-thong", null,
                    QuyenChuoi.moRongAuthorities(QuyenChuoi.TOAN_QUYEN).stream().map(SimpleGrantedAuthority::new).toList());
            ctx.setAuthentication(auth);
            SecurityContextHolder.setContext(ctx);
            napToanBo();
        } finally {
            SecurityContextHolder.setContext(prev);
        }
    }

    private void napToanBo() {

        taiKhoan("canbo", "Lê Thị Cúc", VaiTro.CAN_BO_CU_DAN);
        taiKhoan("xem", "Phạm Văn Dũng", VaiTro.CHI_XEM);
        taiKhoan("thuquy", "Hoàng Thị Em", VaiTro.THU_QUY);
        taiKhoan("canbothu", "Đặng Văn Giang", VaiTro.CAN_BO_THU_PHI);

        // tầng 2–4, mỗi tầng 4 căn; căn 01 và 04 ở góc nên rộng hơn
        String[] dienTich = {"92.5", "68.0", "68.0", "85.3"};
        for (int tang = 2; tang <= 4; tang++) {
            for (int so = 1; so <= 4; so++) {
                CanHoForm f = new CanHoForm();
                f.setMaCanHo("A%d%02d".formatted(tang, so));
                f.setTang(tang);
                f.setDienTich(new BigDecimal(dienTich[so - 1]));
                canHoService.tao(f);
            }
        }

        record NguoiMau(String ma, String hoTen, String ngaySinh, GioiTinh gt, String quanHe) {}
        record HoMau(String ma, String canHo, String sdt, List<NguoiMau> nguoi) {}
        List<HoMau> dsHo = List.of(
            new HoMau("H001", "A201", "0912 000 001", List.of(
                new NguoiMau("NK001", "Nguyễn Văn An", "1978-03-12", GioiTinh.NAM, "Chủ hộ"),
                new NguoiMau("NK002", "Trần Thị Bình", "1981-07-25", GioiTinh.NU, "Vợ"),
                new NguoiMau("NK003", "Nguyễn Minh Châu", "2008-11-02", GioiTinh.NU, "Con"))),
            new HoMau("H002", "A202", "0912 000 002", List.of(
                new NguoiMau("NK004", "Đỗ Quang Huy", "1990-01-30", GioiTinh.NAM, "Chủ hộ"),
                new NguoiMau("NK005", "Vũ Thị Lan", "1992-05-18", GioiTinh.NU, "Vợ"))),
            new HoMau("H003", "A204", "0912 000 003", List.of(
                new NguoiMau("NK006", "Bùi Thị Hạnh", "1965-09-09", GioiTinh.NU, "Chủ hộ"),
                new NguoiMau("NK007", "Ngô Văn Khoa", "1993-12-21", GioiTinh.NAM, "Con"),
                new NguoiMau("NK008", "Ngô Gia Bảo", "2019-04-14", GioiTinh.NAM, "Cháu"))),
            new HoMau("H004", "A301", "0912 000 004", List.of(
                new NguoiMau("NK009", "Phan Đức Long", "1985-06-06", GioiTinh.NAM, "Chủ hộ"))),
            new HoMau("H005", "A303", "0912 000 005", List.of(
                new NguoiMau("NK010", "Lý Thu Trang", "1988-08-08", GioiTinh.NU, "Chủ hộ"),
                new NguoiMau("NK011", "Đinh Văn Tuấn", "1986-02-17", GioiTinh.NAM, "Chồng"))),
            new HoMau("H006", "A402", "0912 000 006", List.of(
                new NguoiMau("NK012", "Trịnh Văn Phúc", "1972-10-01", GioiTinh.NAM, "Chủ hộ"),
                new NguoiMau("NK013", "Cao Thị Mai", "1975-03-03", GioiTinh.NU, "Vợ"))));

        Long idCanHo;
        for (HoMau h : dsHo) {
            idCanHo = canHoService.danhSach().stream()
                    .filter(c -> c.getMaCanHo().equalsIgnoreCase(h.canHo()))
                    .findFirst().orElseThrow().getId();
            HoForm hf = new HoForm();
            hf.setMaHo(h.ma());
            hf.setCanHoId(idCanHo);
            hf.setNguoiDaiDien(h.nguoi().getFirst().hoTen());
            hf.setSoDienThoai(h.sdt());
            Ho ho = hoService.tao(hf);
            List<QuanHeForm> thanhVien = new ArrayList<>();
            Long chuHoId = null;
            for (NguoiMau n : h.nguoi()) {
                NhanKhauForm nf = new NhanKhauForm();
                nf.setMaNhanKhau(n.ma());
                nf.setHoTen(n.hoTen());
                nf.setNgaySinh(n.ngaySinh());
                nf.setGioiTinh(n.gt());
                nf.setQuanHeChuHo(n.quanHe());
                Long id = nhanKhauService.them(ho.getId(), nf, "admin").getId();
                if (chuHoId == null) {
                    chuHoId = id;
                    continue;
                }
                QuanHeForm q = new QuanHeForm();
                q.setNhanKhauId(id);
                q.setQuanHe(n.quanHe());
                thanhVien.add(q);
            }
            DoiChuHoForm chuHo = new DoiChuHoForm();
            chuHo.setNhanKhauId(chuHoId);
            chuHo.setThanhVien(thanhVien);
            bienDongHoService.doiChuHo(ho.getId(), chuHo);
        }

        // vài biến động để trang lịch sử có dữ liệu: con hộ H003 chuyển đi, một người chuyển đến hộ H004.
        // Nhân khẩu vừa thêm mang ngày hôm nay nên biến động cũng phải từ hôm nay trở đi.
        String homNay = java.time.LocalDate.now().toString();
        Ho h3 = hoService.danhSach().stream().filter(h -> h.getMaHo().equals("H003")).findFirst().orElseThrow();
        NhanKhau khoa = nhanKhauService.dangO(h3.getId()).stream().filter(n -> n.getMaNhanKhau().equals("NK007")).findFirst().orElseThrow();
        ChuyenDiForm di = new ChuyenDiForm();
        di.setNgayChuyenDi(homNay);
        di.setNoiChuyenDen("Phường Dịch Vọng, Cầu Giấy");
        nhanKhauService.chuyenDi(h3.getId(), khoa.getId(), di, "canbo");

        Ho h4 = hoService.danhSach().stream().filter(h -> h.getMaHo().equals("H004")).findFirst().orElseThrow();
        NhanKhauForm den = new NhanKhauForm();
        den.setMaNhanKhau("NK014");
        den.setHoTen("Phan Thị Ngọc");
        den.setNgaySinh("1987-12-12");
        den.setGioiTinh(GioiTinh.NU);
        den.setQuanHeChuHo("Vợ");
        den.setNgayChuyenDen(homNay);
        den.setNoiChuyenTu("TP Hải Phòng");
        nhanKhauService.chuyenDen(h4.getId(), den, "canbo");

        // tạm vắng: con hộ H001 đi học xa trong học kỳ này (vẫn thuộc hộ H001)
        java.time.LocalDate homNayD = java.time.LocalDate.parse(homNay);
        Ho h1 = timHo("H001");
        NhanKhau chau = nhanKhauService.dangO(h1.getId()).stream().filter(n -> n.getMaNhanKhau().equals("NK003")).findFirst().orElseThrow();
        TamTruForm tv = new TamTruForm();
        tv.setNhanKhauId(chau.getId());
        tv.setLoai(LoaiTamTru.TAM_VANG);
        tv.setTuNgay(homNayD.minusDays(10).toString());
        tv.setDenNgay(homNayD.plusMonths(3).toString());
        tv.setDiaDiem("Ký túc xá, TP Hồ Chí Minh");
        tv.setLyDo("Đi học");
        tamTruService.ghi(h1.getId(), tv, "canbo");

        napThuPhi(homNayD);

        log.info("Đã nạp dữ liệu mẫu: {} căn hộ, {} hộ, tài khoản demo canbo / xem / thuquy / canbothu (mật khẩu {}).",
                db.docHeThong(CanHo.class, () -> canHoRepo.count()), dsHo.size(), MAT_KHAU_DEMO);
    }

    /** Đơn giá là số giả lập; thay bằng đơn giá BQT chốt (rủi ro R-01). */
    private void napThuPhi(java.time.LocalDate homNay) {
        KhoanThu pdv = khoanThu("PDV", "Phí dịch vụ", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7.000");
        KhoanThu pvs = khoanThu("PVS", "Phí vệ sinh", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "30.000");
        KhoanThu qkh = khoanThu("QKH", "Quỹ khuyến học", LoaiKhoanThu.TU_NGUYEN, null, null);

        DotDongGopForm dot = new DotDongGopForm();
        dot.setTenDot("Khuyến học năm học " + homNay.getYear() + "–" + (homNay.getYear() + 1));
        dot.setNgayBatDau(homNay.minusDays(5).toString());
        dot.setNgayKetThuc(homNay.plusDays(25).toString());
        DotDongGop dotKh = khoanThuService.moDot(qkh.getId(), dot, "canbothu");

        KyThuForm ky = new KyThuForm();
        ky.setThang(homNay.getMonthValue());
        ky.setNam(homNay.getYear());
        ky.setHanNop(homNay.withDayOfMonth(homNay.lengthOfMonth()).toString());
        KyThu kyDv = kyThuService.lapKy(pdv.getId(), ky, "canbothu").kyThu();
        KyThu kyVs = kyThuService.lapKy(pvs.getId(), ky, "canbothu").kyThu();

        // H001 nộp đủ phí dịch vụ, H002 nộp một phần, H003 nộp phí vệ sinh
        nop(kyDv, "H001", null, "Tiền mặt");
        nop(kyDv, "H002", "300.000", "Chuyển khoản, nộp trước một phần");
        nop(kyVs, "H003", null, "Tiền mặt");

        // đóng góp tự nguyện (US-012): H001 và H004 tham gia; các hộ khác không bị tính nợ
        dongGop(dotKh, "H001", "200.000");
        dongGop(dotKh, "H004", "100.000");
    }

    private void dongGop(DotDongGop dot, String maHo, String soTien) {
        Ho ho = timHo(maHo);
        DongGopForm f = new DongGopForm();
        f.setDotId(dot.getId());
        f.setHoId(ho.getId());
        f.setMaPhien(java.util.UUID.randomUUID().toString());
        f.setSoTien(soTien);
        f.setNguoiDong(ho.getNguoiDaiDien());
        f.setGhiChu("Tiền mặt");
        dongGopService.ghi(f, "thuquy");
    }

    private KhoanThu khoanThu(String ma, String ten, LoaiKhoanThu loai, CachTinh cachTinh, String donGia) {
        KhoanThuForm f = new KhoanThuForm();
        f.setMaKhoanThu(ma);
        f.setTenKhoanThu(ten);
        f.setLoai(loai);
        f.setCachTinh(cachTinh);
        f.setDonGia(donGia);
        return khoanThuService.tao(f, "canbothu");
    }

    private void nop(KyThu ky, String maHo, String soTien, String ghiChu) {
        KhoanPhaiThu p = kyThuService.dsPhaiThu(ky.getId()).stream()
                .filter(x -> x.getHo().getMaHo().equals(maHo)).findFirst().orElseThrow();
        NopTienForm f = new NopTienForm();
        f.setKhoanPhaiThuId(p.getId());
        f.setMaPhien(java.util.UUID.randomUUID().toString());
        f.setSoTien(soTien == null ? p.getSoConThieu().toPlainString() : soTien);
        f.setNguoiNop(p.getHo().getNguoiDaiDien());
        f.setGhiChu(ghiChu);
        nopTienService.ghi(f, "thuquy");
    }

    private Ho timHo(String ma) {
        return hoService.danhSach().stream().filter(h -> h.getMaHo().equals(ma)).findFirst().orElseThrow();
    }

    private void taiKhoan(String ten, String hoTen, VaiTro vaiTro) {
        if (db.doc(TaiKhoan.class, () -> taiKhoanRepo.existsByTenDangNhapIgnoreCase(ten))) return;
        TaiKhoanForm f = new TaiKhoanForm();
        f.setTenDangNhap(ten);
        f.setHoTen(hoTen);
        f.setMatKhau(MAT_KHAU_DEMO);
        f.setVaiTro(vaiTro);
        taiKhoanService.dangKy(f);
    }
}
