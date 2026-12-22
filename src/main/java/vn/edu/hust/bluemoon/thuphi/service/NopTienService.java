package vn.edu.hust.bluemoon.thuphi.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopDto;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaGhiNop;
import vn.edu.hust.bluemoon.thuphi.dto.LanNopDto;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.entity.HinhThucThanhToan;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuRepository;
import vn.edu.hust.bluemoon.thuphi.repo.LanNopRepository;

/**
 * US-010: ghi từng lần hộ nộp tiền. US-011: lưu lại cùng một lần nộp không ghi thêm.
 * Ghi lần nộp và cộng số đã thu nằm trong cùng một giao dịch CSDL: lỗi giữa chừng thì không có gì được ghi (AC4).
 */
@Service
@Transactional
public class NopTienService {

    private final KhoanPhaiThuRepository phaiThuRepo;
    private final LanNopRepository lanNopRepo;
    private final DongGopService dongGopService;
    private final DbGateway db;
    private final Clock clock;
    private final NhatKyKiemToanService nhatKyService;
    private final QuyTacGiaoDich quyTac;

    public NopTienService(KhoanPhaiThuRepository phaiThuRepo, LanNopRepository lanNopRepo,
                          DongGopService dongGopService, DbGateway db,
                          NhatKyKiemToanService nhatKyService, QuyTacGiaoDich quyTac, Clock clock) {
        this.phaiThuRepo = phaiThuRepo;
        this.lanNopRepo = lanNopRepo;
        this.dongGopService = dongGopService;
        this.db = db;
        this.clock = clock;
        this.nhatKyService = nhatKyService;
        this.quyTac = quyTac;
    }

    public record ThuPhiCuaHo(List<PhaiThuDto> phaiThu, List<LanNopDto> lanNop, List<DongGopDto> dongGop) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ThuPhiCuaHo thuPhiCuaHo(Long hoId, boolean chiPhaiThu) {
        List<PhaiThuDto> phaiThu = phaiThuDtoCuaHo(hoId);
        if (chiPhaiThu) {
            return new ThuPhiCuaHo(phaiThu, List.of(), List.of());
        }
        return new ThuPhiCuaHo(phaiThu, lanNopDtoCuaHo(hoId), dongGopService.dongGopDtoCuaHo(hoId));
    }

    @Transactional(readOnly = true)
    public List<LanNopDto> lichSuDto(Pageable pageable) {
        return db.doc(LanNop.class, () -> lanNopRepo.lichSuDto(pageable)).stream().map(quyTac::voiQuyen).toList();
    }

    @Transactional(readOnly = true)
    public List<PhaiThuDto> phaiThuDtoCuaHo(Long hoId) {
        return db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.dsDtoCuaHo(hoId));
    }

    @Transactional(readOnly = true)
    public List<LanNopDto> lanNopDtoCuaHo(Long hoId) {
        return db.doc(LanNop.class, () -> lanNopRepo.cuaHoDto(hoId)).stream().map(quyTac::voiQuyen).toList();
    }

    @Transactional(readOnly = true)
    public LanNopDto layLanNopDto(Long id) {
        return db.doc(LanNop.class, () -> lanNopRepo.layDto(id)).map(quyTac::voiQuyen)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần nộp"));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    @YeuCauQuyen(ghi = {KhoanPhaiThu.class, LanNop.class})
    public KetQuaGhiNop ghi(NopTienForm f, String nguoiThu) {
        KiemTra.tu(f).nemNeuCoLoi();
        String maPhien = KiemTra.chuanHoa(f.getMaPhien());
        if (f.getKhoanPhaiThuId() == null) throw new NghiepVuException("khoanPhaiThuId", "Chưa chọn khoản phải thu");
        var daKhoa = khoaPhaiThu(f.getKhoanPhaiThuId());
        KhoanPhaiThu p = daKhoa.dong();

        // US-011 AC1: kiểm tra trước mọi quy tắc khác, để bấm lưu lại sau khi đã nộp đủ vẫn báo "đã lưu" chứ không báo lỗi
        Optional<LanNop> daLuu = db.doc(LanNop.class, () -> lanNopRepo.findByMaPhien(maPhien));
        if (f.getHoId() != null && !f.getHoId().equals(p.getHo().getId())) {
            throw new NghiepVuException("hoId", "Khoản phải thu không thuộc hộ đang chọn");
        }

        String soTienNhap = KiemTra.chuanHoa(f.getSoTien());
        BigDecimal soTien = SoTien.doc(soTienNhap);
        String nguoiNop = KiemTra.chuanHoa(f.getNguoiNop());
        String ghiChu = KiemTra.chuanHoa(f.getGhiChu());
        HinhThucThanhToan hinhThuc = QuyTacGiaoDich.hinhThuc(f.getHinhThuc());
        if (daLuu.isPresent()) {
            LanNop cu = daLuu.get();
            kiemTraGuiLai(cu, p, soTien, nguoiNop, ghiChu, nguoiThu, hinhThuc);
            return new KetQuaGhiNop(cu, true);
        }

        BigDecimal conThieu = p.getSoConThieu();
        String lyDoChan = KhoanPhaiThu.lyDoChanNop(daKhoa.kem(), p.getTrangThai(), conThieu);
        KiemTra kt = new KiemTra().neu(lyDoChan != null, "soTien", lyDoChan);
        QuyTacGiaoDich.kiemTraTien(kt, "soTien", soTienNhap, soTien);
        if (!kt.coLoi("soTien")) {
            kt.neu(soTien.compareTo(conThieu) > 0, "soTien", "Số tiền vượt số còn thiếu (" + SoTien.hienThi(conThieu) + ")");
        }
        kt.nemNeuCoLoi();

        p.ghiNhan(soTien);
        String tenNguoiThu = quyTac.tenNguoiThu(nguoiThu);
        LanNop lan = db.ghi(LanNop.class, () -> lanNopRepo.saveAndFlush(
                new LanNop(maPhien, p, soTien, nguoiNop, nguoiThu, LocalDateTime.now(clock), ghiChu, tenNguoiThu, hinhThuc)));
        return new KetQuaGhiNop(lan, false);
    }

    /** US-011: chỉ coi là gửi lại khi mọi thông tin khớp phiếu đã lưu và phiếu đó chưa bị hủy. */
    private static void kiemTraGuiLai(LanNop cu, KhoanPhaiThu p, BigDecimal soTien, String nguoiNop, String ghiChu,
                                      String nguoiThu, HinhThucThanhToan hinhThuc) {
        if (cu.isDaHuy()) {
            throw new NghiepVuException("chung", "Phiên giao dịch này đã bị hủy trước đó, hãy mở form mới để thu lại");
        }
        if (!cu.getKhoanPhaiThu().getId().equals(p.getId())
                || soTien == null || cu.getSoTien().compareTo(soTien) != 0
                || !Objects.equals(cu.getNguoiNop(), nguoiNop)
                || !Objects.equals(cu.getGhiChu(), ghiChu)
                || !Objects.equals(cu.getNguoiThu(), nguoiThu)
                || cu.getHinhThuc() != hinhThuc) {
            throw new XungDotMaPhienException();
        }
    }

    /** Khóa khoản kèm cờ "kỳ đã chốt". Chốt sổ cũng khóa các dòng này, nên từ lúc có khóa tới lúc commit, kỳ không thể bị chốt xen vào giữa. */
    private DbGateway.DaKhoa<KhoanPhaiThu, Boolean> khoaPhaiThu(Long id) {
        return db.khoaDeGhiKem(KhoanPhaiThu.class, id,
                        () -> phaiThuRepo.khoaDocTrangThaiKy(id), () -> phaiThuRepo.kyDaChot(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy khoản phải thu"));
    }

    /**
     * Khóa phiếu rồi khóa khoản phải thu, đã qua mọi điều kiện chung để hủy hoặc điều chỉnh.
     * Giao dịch ngoài có thể có snapshot cũ, nên luôn lấy trạng thái kỳ qua DbGateway.
     */
    private LanNop khoaPhieuDeSua(Long lanNopId, String nguoiSua) {
        LanNop lan = db.khoaDeGhi(LanNop.class, lanNopId)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần nộp"));
        var daKhoa = khoaPhaiThu(lan.getKhoanPhaiThu().getId());
        quyTac.kiemTraSuaHuy(daKhoa.kem(), lan.isDaHuy(), lan.getNguoiThu(), lan.getThoiDiem(), nguoiSua);
        return lan;
    }

    /** Hủy phiếu thu ghi nhầm: không xóa cứng, bắt buộc lý do. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    @YeuCauQuyen(ghi = {KhoanPhaiThu.class, LanNop.class})
    public LanNopDto huy(Long lanNopId, HuyGiaoDichForm f, String nguoiHuy) {
        HuyGiaoDichForm form = f == null ? new HuyGiaoDichForm() : f;
        String lyDo = KiemTra.chuanHoa(form.getLyDo());
        KiemTra.tu(form).batBuoc("lyDo", lyDo, "lý do hủy").nemNeuCoLoi();

        LanNop lan = khoaPhieuDeSua(lanNopId, nguoiHuy);
        lan.getKhoanPhaiThu().huyGhiNhan(lan.getSoTien());
        lan.huy(lyDo, nguoiHuy, LocalDateTime.now(clock));
        nhatKyService.ghi("HUY_LAN_NOP", lan.getMaGiaoDich(),
                "Hủy " + SoTien.hienThi(lan.getSoTien()) + " đ — Lý do: " + lyDo);
        return layLanNopDto(lanNopId);
    }

    /**
     * Điều chỉnh số tiền phiếu thu đã ghi (nguyên tử trong 1 giao dịch):
     * hủy mềm phiếu cũ + sinh phiếu mới với số tiền đúng, giữ ngày thu và người thu gốc, không cho thu vượt.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    @YeuCauQuyen(ghi = {KhoanPhaiThu.class, LanNop.class})
    public LanNopDto dieuChinh(Long lanNopId, DieuChinhGiaoDichForm f, String nguoiSua) {
        DieuChinhGiaoDichForm form = f == null ? new DieuChinhGiaoDichForm() : f;
        String lyDo = KiemTra.chuanHoa(form.getLyDo());
        String soTienNhap = KiemTra.chuanHoa(form.getSoTienMoi());
        BigDecimal soTienMoi = SoTien.doc(soTienNhap);
        HinhThucThanhToan hinhThucMoi = form.getHinhThuc() == null || form.getHinhThuc().isBlank()
                ? null : QuyTacGiaoDich.hinhThuc(form.getHinhThuc());

        KiemTra kt = KiemTra.tu(form)
                .batBuoc("lyDo", lyDo, "lý do điều chỉnh");
        QuyTacGiaoDich.kiemTraTien(kt, "soTienMoi", soTienNhap, soTienMoi);
        kt.nemNeuCoLoi();

        LanNop cu = khoaPhieuDeSua(lanNopId, nguoiSua);
        KhoanPhaiThu p = cu.getKhoanPhaiThu();
        HinhThucThanhToan ht = hinhThucMoi != null ? hinhThucMoi : cu.getHinhThuc();
        if (cu.getSoTien().compareTo(soTienMoi) == 0 && cu.getHinhThuc() == ht) {
            throw new NghiepVuException("soTienMoi", "Số tiền mới và hình thức thanh toán giống hệt phiếu cũ");
        }

        // Kiểm tra độ dài sau khi ghép tiền tố theo SSOT BangEntity (tuyệt đối không cắt cụt âm thầm)
        String tienToLyDo = "Điều chỉnh sang " + SoTien.hienThi(soTienMoi) + " đ: ";
        String tienToGhiChu = "Điều chỉnh từ " + cu.getMaGiaoDich() + ": ";
        int maxLyDo = Math.min(
                BangEntity.doDaiCot(LanNop.class, "lyDoHuy") - tienToLyDo.length(),
                BangEntity.doDaiCot(LanNop.class, "ghiChu") - tienToGhiChu.length());
        if (lyDo.length() > maxLyDo) {
            throw new NghiepVuException("lyDo", "Lý do điều chỉnh tối đa " + maxLyDo + " ký tự");
        }

        BigDecimal sauDieuChinh = p.getSoDaThu().subtract(cu.getSoTien()).add(soTienMoi);
        if (sauDieuChinh.compareTo(p.getSoPhaiThu()) > 0) {
            BigDecimal toiDa = p.getSoPhaiThu().subtract(p.getSoDaThu().subtract(cu.getSoTien()));
            throw new NghiepVuException("soTienMoi", "Số tiền sau điều chỉnh vượt phải thu (tối đa " + SoTien.hienThi(toiDa) + ")");
        }

        cu.huy(tienToLyDo + lyDo, nguoiSua, LocalDateTime.now(clock));
        p.huyGhiNhan(cu.getSoTien());
        p.ghiNhan(soTienMoi);

        LanNop moi = db.ghi(LanNop.class, () -> lanNopRepo.saveAndFlush(
                cu.thayThe(UUID.randomUUID().toString(), soTienMoi, ht, tienToGhiChu + lyDo)));
        nhatKyService.ghi("DIEU_CHINH_LAN_NOP", cu.getMaGiaoDich() + "->" + moi.getMaGiaoDich(),
                SoTien.hienThi(cu.getSoTien()) + " -> " + SoTien.hienThi(soTienMoi) + " đ — Lý do: " + lyDo);
        return layLanNopDto(moi.getId());
    }

    /** Ghi nhận một lần in giấy xác nhận để đánh dấu "BẢN SAO" từ lần in thứ 2 trở đi. */
    @YeuCauQuyen(ghi = LanNop.class)
    public int danhDauDaIn(Long lanNopId) {
        LanNop lan = db.khoaDeGhi(LanNop.class, lanNopId)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần nộp"));
        return lan.tangSoLanIn();
    }
}
