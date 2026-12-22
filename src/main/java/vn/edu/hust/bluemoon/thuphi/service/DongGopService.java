package vn.edu.hust.bluemoon.thuphi.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.NhanDong;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.repo.HoRepository;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopDto;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.DongGop;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.HinhThucThanhToan;
import vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich;
import vn.edu.hust.bluemoon.thuphi.repo.DongGopRepository;
import vn.edu.hust.bluemoon.thuphi.repo.DotDongGopRepository;

/**
 * US-012: ghi khoản đóng góp tự nguyện theo hộ và đợt. Đóng góp không có "số phải thu",
 * nên không tạo nợ cho hộ không tham gia (AC2) và không có giới hạn trên như phí bắt buộc.
 * Chống ghi trùng bằng ràng buộc UNIQUE(ma_phien) ở CSDL thay vì khóa dòng dot_dong_gop,
 * giúp nhiều hộ đóng góp song song vào cùng một đợt mà không bị xếp hàng tuần tự.
 */
@Service
public class DongGopService {

    private final DongGopRepository dongGopRepo;
    private final DotDongGopRepository dotRepo;
    private final HoRepository hoRepo;
    private final DbGateway db;
    private final Clock clock;
    private final NhatKyKiemToanService nhatKyService;
    private final QuyTacGiaoDich quyTac;

    public DongGopService(DongGopRepository dongGopRepo, DotDongGopRepository dotRepo,
                          HoRepository hoRepo, DbGateway db,
                          NhatKyKiemToanService nhatKyService, QuyTacGiaoDich quyTac, Clock clock) {
        this.dongGopRepo = dongGopRepo;
        this.dotRepo = dotRepo;
        this.hoRepo = hoRepo;
        this.db = db;
        this.clock = clock;
        this.nhatKyService = nhatKyService;
        this.quyTac = quyTac;
    }

    @Transactional(readOnly = true)
    public DotDongGop layDot(Long dotId) {
        return db.doc(DotDongGop.class, () -> dotRepo.findById(dotId))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy đợt đóng góp"));
    }

    @Transactional(readOnly = true)
    public BigDecimal tongCuaDot(Long dotId) {
        return db.doc(DongGop.class, () -> dongGopRepo.tongCuaDot(dotId));
    }

    @Transactional(readOnly = true)
    public List<DongGopDto> dongGopDtoCuaHo(Long hoId) {
        return db.doc(DongGop.class, () -> dongGopRepo.cuaHoDto(hoId)).stream().map(quyTac::voiQuyen).toList();
    }

    private static BigDecimal tongHopLe(List<DongGopDto> ds) {
        return ds.stream().filter(d -> TrangThaiGiaoDich.HOP_LE.name().equals(d.trangThai()))
                .map(DongGopDto::soTien).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Cùng thứ tự với chi tiết đợt. Tổng lấy từ đúng các lô đã gửi trong một snapshot. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public <E extends Exception> BigDecimal duyetDot(Long dotId, NhanDong<DongGopDto, E> nhanDong) throws E {
        BigDecimal tong = BigDecimal.ZERO;
        DongGopDto sau = null;
        while (true) {
            var lo = loCuaDot(dotId, sau);
            for (var dong : lo) nhanDong.nhan(dong);
            tong = tong.add(tongHopLe(lo));
            if (lo.size() < PhanTrang.KICH_THUOC_LO) return tong;
            sau = lo.getLast();
        }
    }

    private List<DongGopDto> loCuaDot(Long dotId, DongGopDto sau) {
        return db.doc(DongGop.class, () -> dongGopRepo.loCuaDot(dotId,
                sau == null ? null : sau.thoiDiem(), sau == null ? null : sau.id(),
                PhanTrang.tao(0, PhanTrang.KICH_THUOC_LO)));
    }

    public record ChiTietDot(DotDongGop dot, BigDecimal tong, List<DongGopDto> ds) {}

    public ChiTietDot chiTietDot(Long dotId) {
        return db.docNguyenTu(() -> {
            DotDongGop dot = layDot(dotId);
            List<DongGopDto> ds = cuaDotDto(dotId);
            return new ChiTietDot(dot, tongHopLe(ds), ds);
        });
    }

    @Transactional(readOnly = true)
    public List<DongGopDto> cuaDotDto(Long dotId) {
        return db.doc(DongGop.class, () -> dongGopRepo.cuaDotDto(dotId)).stream().map(quyTac::voiQuyen).toList();
    }

    @Transactional(readOnly = true)
    public DongGopDto layDongGopDto(Long id) {
        return db.doc(DongGop.class, () -> dongGopRepo.layDto(id)).map(quyTac::voiQuyen)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần đóng góp"));
    }

    /** Các đợt đang nhận đóng góp hôm nay, để thủ quỹ chọn nhanh ở trang Nộp tiền. */
    @Transactional(readOnly = true)
    public List<DotDongGop> dotDangMo() {
        return db.doc(DotDongGop.class, () -> dotRepo.dangMo(LocalDate.now(clock)));
    }

    @YeuCauQuyen(doc = DotDongGop.class, ghi = DongGop.class)
    public KetQuaDongGop ghi(DongGopForm f, String nguoiThu) {
        KiemTra.tu(f).nemNeuCoLoi();
        String maPhien = KiemTra.chuanHoa(f.getMaPhien());
        try {
            return db.ghiNguyenTu(() -> ghiTrongGiaoDich(f, maPhien, nguoiThu));
        } catch (DataIntegrityViolationException ex) {
            KetQuaDongGop trung = db.docNguyenTu(() ->
                    db.doc(DongGop.class, () -> dongGopRepo.findByMaPhien(maPhien))
                            .map(cu -> kiemTraPhien(cu, f, nguoiThu))
                            .orElse(null));
            if (trung != null) return trung;
            throw ex;
        }
    }

    private KetQuaDongGop kiemTraPhien(DongGop cu, DongGopForm f, String nguoiThu) {
        if (cu.isDaHuy()) {
            throw new NghiepVuException("chung", "Phiên đóng góp này đã bị hủy trước đó, hãy mở form mới để ghi lại");
        }
        BigDecimal soTien = SoTien.doc(KiemTra.chuanHoa(f.getSoTien()));
        HinhThucThanhToan hinhThuc = QuyTacGiaoDich.hinhThuc(f.getHinhThuc());
        if (!cu.getDot().getId().equals(f.getDotId()) || !cu.getHo().getId().equals(f.getHoId())
                || soTien == null || cu.getSoTien().compareTo(soTien) != 0
                || !Objects.equals(cu.getNguoiDong(), KiemTra.chuanHoa(f.getNguoiDong()))
                || !Objects.equals(cu.getGhiChu(), KiemTra.chuanHoa(f.getGhiChu()))
                || !Objects.equals(cu.getNguoiThu(), nguoiThu)
                || cu.getHinhThuc() != hinhThuc) {
            throw new XungDotMaPhienException();
        }
        return new KetQuaDongGop(cu, true);
    }

    private KetQuaDongGop ghiTrongGiaoDich(DongGopForm f, String maPhien, String nguoiThu) {
        if (f.getDotId() == null) throw new KhongTimThayException("Không tìm thấy đợt đóng góp");
        DotDongGop dot = db.doc(DotDongGop.class, () -> dotRepo.findById(f.getDotId()))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy đợt đóng góp"));
        // fast-path: lưu lại cùng một form (bấm Lưu hai lần, bấm Back rồi Lưu) không ghi thêm
        Optional<DongGop> daLuu = db.doc(DongGop.class, () -> dongGopRepo.findByMaPhien(maPhien));
        if (daLuu.isPresent()) return kiemTraPhien(daLuu.get(), f, nguoiThu);

        LocalDate homNay = LocalDate.now(clock);
        String soTienNhap = KiemTra.chuanHoa(f.getSoTien());
        BigDecimal soTien = SoTien.doc(soTienNhap);
        String nguoiDong = KiemTra.chuanHoa(f.getNguoiDong());
        String ghiChu = KiemTra.chuanHoa(f.getGhiChu());
        HinhThucThanhToan hinhThuc = QuyTacGiaoDich.hinhThuc(f.getHinhThuc());
        Ho ho = f.getHoId() == null ? null : db.doc(Ho.class, () -> hoRepo.findById(f.getHoId())).orElse(null);

        KiemTra kt = new KiemTra()
                // AC4: đợt đã kết thúc (hoặc chưa bắt đầu) thì không nhận
                .neu(homNay.isAfter(dot.getNgayKetThuc()), "soTien",
                        "Đợt đã kết thúc ngày " + dot.getNgayKetThuc().format(NgayThang.HIEN_THI) + ", không nhận đóng góp")
                .neu(homNay.isBefore(dot.getNgayBatDau()), "soTien",
                        "Đợt bắt đầu nhận đóng góp từ ngày " + dot.getNgayBatDau().format(NgayThang.HIEN_THI))
                .phaiChon("hoId", f.getHoId(), "hộ");
        if (!kt.coLoi("hoId")) kt.neu(ho == null, "hoId", "Hộ không có trong danh sách")
                .neu(ho != null && ho.getNgayDong() != null, "hoId", "Hộ này đã đóng, không nhận đóng góp mới");
        QuyTacGiaoDich.kiemTraTien(kt, "soTien", soTienNhap, soTien);
        kt.nemNeuCoLoi();

        // AC1: lưu theo hộ và đợt; ràng buộc UNIQUE(ma_phien) đảm bảo idempotency khi chạy song song
        String tenNguoiThu = quyTac.tenNguoiThu(nguoiThu);
        DongGop d = db.ghi(DongGop.class, () -> dongGopRepo.saveAndFlush(new DongGop(maPhien, dot, ho, soTien, nguoiDong, nguoiThu,
                LocalDateTime.now(clock), ghiChu, tenNguoiThu, hinhThuc)));
        return new KetQuaDongGop(d, false);
    }

    /** Hủy phiếu đóng góp ghi nhầm: không xóa cứng, bắt buộc lý do, tự động loại khỏi tổng thu đợt & thống kê. */
    @YeuCauQuyen(ghi = DongGop.class)
    public DongGopDto huy(Long dongGopId, HuyGiaoDichForm f, String nguoiHuy) {
        HuyGiaoDichForm form = f == null ? new HuyGiaoDichForm() : f;
        String lyDo = KiemTra.chuanHoa(form.getLyDo());
        KiemTra.tu(form).batBuoc("lyDo", lyDo, "lý do hủy").nemNeuCoLoi();

        return db.ghiNguyenTu(() -> {
            DongGop d = db.khoaDeGhi(DongGop.class, dongGopId)
                    .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần đóng góp"));
            quyTac.kiemTraSuaHuy(false, d.isDaHuy(), d.getNguoiThu(), d.getThoiDiem(), nguoiHuy);
            d.huy(lyDo, nguoiHuy, LocalDateTime.now(clock));
            nhatKyService.ghi("HUY_DONG_GOP", d.getMaGiaoDich(),
                    "Hủy " + SoTien.hienThi(d.getSoTien()) + " đ — Lý do: " + lyDo);
            return layDongGopDto(dongGopId);
        });
    }

    /** Ghi nhận một lần in giấy xác nhận đóng góp để đánh dấu "BẢN SAO" từ lần in thứ 2 trở đi. */
    @YeuCauQuyen(ghi = DongGop.class)
    public int danhDauDaIn(Long dongGopId) {
        return db.ghiNguyenTu(() -> {
            DongGop d = db.khoaDeGhi(DongGop.class, dongGopId)
                    .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần đóng góp"));
            return d.tangSoLanIn();
        });
    }
}
