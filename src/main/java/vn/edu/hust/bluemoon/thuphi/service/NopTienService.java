package vn.edu.hust.bluemoon.thuphi.service;


import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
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
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService;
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
    private final TaiKhoanCacheService taiKhoanCache;
    private final NhatKyKiemToanService nhatKyService;

    public NopTienService(KhoanPhaiThuRepository phaiThuRepo, LanNopRepository lanNopRepo,
                          DongGopService dongGopService, DbGateway db,
                          TaiKhoanCacheService taiKhoanCache, NhatKyKiemToanService nhatKyService, Clock clock) {
        this.phaiThuRepo = phaiThuRepo;
        this.lanNopRepo = lanNopRepo;
        this.dongGopService = dongGopService;
        this.db = db;
        this.clock = clock;
        this.taiKhoanCache = taiKhoanCache;
        this.nhatKyService = nhatKyService;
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
        return db.doc(LanNop.class, () -> lanNopRepo.lichSuDto(pageable));
    }

    @Transactional(readOnly = true)
    public List<PhaiThuDto> phaiThuDtoCuaHo(Long hoId) {
        return db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.dsDtoCuaHo(hoId));
    }

    @Transactional(readOnly = true)
    public List<LanNopDto> lanNopDtoCuaHo(Long hoId) {
        return db.doc(LanNop.class, () -> lanNopRepo.cuaHoDto(hoId));
    }

    @Transactional(readOnly = true)
    public LanNopDto layLanNopDto(Long id) {
        return db.doc(LanNop.class, () -> lanNopRepo.layDto(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần nộp"));
    }

    @YeuCauQuyen(ghi = {KhoanPhaiThu.class, LanNop.class})
    public KetQuaGhiNop ghi(NopTienForm f, String nguoiThu) {
        String maPhien = KiemTra.chuanHoa(f.getMaPhien());
        if (f.getKhoanPhaiThuId() == null) throw new NghiepVuException("khoanPhaiThuId", "Chưa chọn khoản phải thu");
        if (maPhien == null || maPhien.length() > 36) {
            throw new NghiepVuException("soTien", "Phiên ghi nộp không hợp lệ, hãy mở lại form ghi nộp");
        }
        KhoanPhaiThu p = db.khoaDeGhi(KhoanPhaiThu.class, f.getKhoanPhaiThuId())
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy khoản phải thu"));

        // US-011 AC1: kiểm tra trước mọi quy tắc khác, để bấm lưu lại sau khi đã nộp đủ vẫn báo "đã lưu" chứ không báo lỗi
        Optional<LanNop> daLuu = db.doc(LanNop.class, () -> lanNopRepo.findByMaPhien(maPhien));
        if (f.getHoId() != null && !f.getHoId().equals(p.getHo().getId())) {
            throw new NghiepVuException("hoId", "Khoản phải thu không thuộc hộ đang chọn");
        }

        String soTienNhap = KiemTra.chuanHoa(f.getSoTien());
        BigDecimal soTien = SoTien.doc(soTienNhap);
        String nguoiNop = KiemTra.chuanHoa(f.getNguoiNop());
        String ghiChu = KiemTra.chuanHoa(f.getGhiChu());
        HinhThucThanhToan hinhThuc = HinhThucThanhToan.tuChuoi(f.getHinhThuc());
        if (daLuu.isPresent()) {
            LanNop cu = daLuu.get();
            if (cu.isDaHuy()) {
                throw new NghiepVuException("chung", "Phiên giao dịch này đã bị hủy trước đó, hãy mở form mới để thu lại");
            }
            if (!cu.getKhoanPhaiThu().getId().equals(p.getId())
                    || soTien == null || cu.getSoTien().compareTo(soTien) != 0
                    || !Objects.equals(cu.getNguoiNop(), nguoiNop)
                    || !Objects.equals(cu.getGhiChu(), ghiChu)
                    || !Objects.equals(cu.getNguoiThu(), nguoiThu)
                    || (hinhThuc != null && cu.getHinhThuc() != hinhThuc)) {
                throw new XungDotMaPhienException();
            }
            return new KetQuaGhiNop(cu, true);
        }

        KiemTra kt = KiemTra.tu(f)
                .neu(p.getKyThu().isDaChot(), "soTien", "Kỳ thu này đã chốt sổ, không thể ghi thêm giao dịch")
                .neu(!p.isDaLap(), "soTien", "Kỳ này chưa lập được số phải thu cho hộ, chưa ghi nộp được")
                .neu(hinhThuc == null, "hinhThuc", "Hình thức thanh toán không hợp lệ")
                .batBuoc("soTien", soTienNhap, "số tiền");
        if (!kt.coLoi("soTien")) {
            // AC2: số tiền ≤ 0 hoặc không phải số
            kt.neu(SoTien.laSoAm(soTienNhap), "soTien", "Số tiền phải lớn hơn 0")
              .neu(soTien == null, "soTien", "Số tiền phải là số nguyên (đồng), VD: 500.000")
              .neu(soTien != null && soTien.signum() == 0, "soTien", "Số tiền phải lớn hơn 0")
              .neu(soTien != null && soTien.compareTo(SoTien.TOI_DA) > 0, "soTien", "Số tiền vượt giới hạn một lần nộp");
        }
        if (!kt.coLoi("soTien")) {
            BigDecimal conThieu = p.getSoConThieu();
            kt.neu(conThieu.signum() <= 0, "soTien", "Hộ đã nộp đủ khoản này")
              // AC5: không nhận vượt số còn thiếu
              .neu(soTien.compareTo(conThieu) > 0, "soTien", "Số tiền vượt số còn thiếu (" + SoTien.hienThi(conThieu) + ")");
        }
        kt.nemNeuCoLoi();

        p.ghiNhan(soTien);
        String tenNguoiThu = taiKhoanCache.lay(nguoiThu)
                .map(TaiKhoanCacheService.ThongTinXacThuc::hoTen).orElse(nguoiThu);
        LanNop lan = db.ghi(LanNop.class, () -> lanNopRepo.saveAndFlush(
                new LanNop(maPhien, p, soTien, nguoiNop, nguoiThu, LocalDateTime.now(clock), ghiChu, tenNguoiThu, hinhThuc)));
        return new KetQuaGhiNop(lan, false);
    }

    /** Hủy phiếu thu ghi nhầm: không xóa cứng, bắt buộc lý do, khóa cha (KhoanPhaiThu) trước con (LanNop) chống deadlock. */
    @YeuCauQuyen(ghi = {KhoanPhaiThu.class, LanNop.class})
    public LanNopDto huy(Long lanNopId, HuyGiaoDichForm f, String nguoiHuy) {
        HuyGiaoDichForm form = f == null ? new HuyGiaoDichForm() : f;
        String lyDo = KiemTra.chuanHoa(form.getLyDo());
        KiemTra.tu(form).batBuoc("lyDo", lyDo, "lý do hủy").nemNeuCoLoi();

        LanNopDto thongTin = layLanNopDto(lanNopId);
        KhoanPhaiThu p = db.khoaDeGhi(KhoanPhaiThu.class, thongTin.khoanPhaiThuId())
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy khoản phải thu"));
        if (p.getKyThu().isDaChot()) {
            throw new NghiepVuException("chung", "Kỳ thu này đã chốt sổ, không thể hủy phiếu thu");
        }
        LanNop lan = db.khoaDeGhi(LanNop.class, lanNopId)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần nộp"));
        if (lan.isDaHuy()) {
            throw new NghiepVuException("chung", "Phiếu thu này đã được hủy trước đó");
        }
        kiemTraQuyenSuaHuyPhieu(lan.getNguoiThu(), lan.getThoiDiem(), nguoiHuy);
        p.huyGhiNhan(lan.getSoTien());
        lan.huy(lyDo, nguoiHuy, LocalDateTime.now(clock));
        nhatKyService.ghi("HUY_LAN_NOP", lan.getMaGiaoDich(),
                "Hủy " + SoTien.hienThi(lan.getSoTien()) + " đ — Lý do: " + lyDo);
        return layLanNopDto(lanNopId);
    }

    /**
     * Điều chỉnh số tiền phiếu thu đã ghi (nguyên tử trong 1 giao dịch):
     * hủy mềm phiếu cũ + sinh phiếu mới với số tiền đúng, giữ nguyên dấu vết kiểm toán, không cho thu vượt.
     */
    @YeuCauQuyen(ghi = {KhoanPhaiThu.class, LanNop.class})
    public LanNopDto dieuChinh(Long lanNopId, DieuChinhGiaoDichForm f, String nguoiSua) {
        DieuChinhGiaoDichForm form = f == null ? new DieuChinhGiaoDichForm() : f;
        String lyDo = KiemTra.chuanHoa(form.getLyDo());
        String soTienNhap = KiemTra.chuanHoa(form.getSoTienMoi());
        BigDecimal soTienMoi = SoTien.doc(soTienNhap);
        HinhThucThanhToan hinhThucMoi = form.getHinhThuc() == null || form.getHinhThuc().isBlank()
                ? null : HinhThucThanhToan.tuChuoi(form.getHinhThuc());

        KiemTra kt = KiemTra.tu(form)
                .batBuoc("lyDo", lyDo, "lý do điều chỉnh")
                .batBuoc("soTienMoi", soTienNhap, "số tiền mới")
                .neu(form.getHinhThuc() != null && !form.getHinhThuc().isBlank() && hinhThucMoi == null,
                        "hinhThuc", "Hình thức thanh toán không hợp lệ");
        if (!kt.coLoi("soTienMoi")) {
            kt.neu(SoTien.laSoAm(soTienNhap), "soTienMoi", "Số tiền phải lớn hơn 0")
              .neu(soTienMoi == null, "soTienMoi", "Số tiền phải là số nguyên (đồng), VD: 500.000")
              .neu(soTienMoi != null && soTienMoi.signum() == 0, "soTienMoi", "Số tiền phải lớn hơn 0")
              .neu(soTienMoi != null && soTienMoi.compareTo(SoTien.TOI_DA) > 0, "soTienMoi", "Số tiền vượt giới hạn một lần nộp");
        }
        kt.nemNeuCoLoi();

        LanNopDto thongTin = layLanNopDto(lanNopId);
        KhoanPhaiThu p = db.khoaDeGhi(KhoanPhaiThu.class, thongTin.khoanPhaiThuId())
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy khoản phải thu"));
        if (p.getKyThu().isDaChot()) {
            throw new NghiepVuException("chung", "Kỳ thu này đã chốt sổ, không thể điều chỉnh phiếu thu");
        }
        LanNop cu = db.khoaDeGhi(LanNop.class, lanNopId)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần nộp"));
        if (cu.isDaHuy()) {
            throw new NghiepVuException("chung", "Phiếu thu đã hủy không thể điều chỉnh");
        }
        kiemTraQuyenSuaHuyPhieu(cu.getNguoiThu(), cu.getThoiDiem(), nguoiSua);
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

        LocalDateTime luc = LocalDateTime.now(clock);
        cu.huy(tienToLyDo + lyDo, nguoiSua, luc);
        p.huyGhiNhan(cu.getSoTien());
        p.ghiNhan(soTienMoi);

        String tenNguoiThu = taiKhoanCache.lay(nguoiSua)
                .map(TaiKhoanCacheService.ThongTinXacThuc::hoTen).orElse(nguoiSua);
        String ghiChuMoi = tienToGhiChu + lyDo;
        LanNop moi = db.ghi(LanNop.class, () -> lanNopRepo.saveAndFlush(
                new LanNop(UUID.randomUUID().toString(), p, soTienMoi, cu.getNguoiNop(), nguoiSua, luc, ghiChuMoi, tenNguoiThu, ht)));
        nhatKyService.ghi("DIEU_CHINH_LAN_NOP", cu.getMaGiaoDich() + "->" + moi.getMaGiaoDich(),
                SoTien.hienThi(cu.getSoTien()) + " -> " + SoTien.hienThi(soTienMoi) + " đ — Lý do: " + lyDo);
        return layLanNopDto(moi.getId());
    }

    /** Thủ quỹ thường chỉ được hủy/điều chỉnh phiếu do chính mình lập trong cùng ngày; Quản trị viên được xử lý ngoại lệ. */
    private void kiemTraQuyenSuaHuyPhieu(String nguoiLapPhieu, LocalDateTime thoiDiemLap, String nguoiThucHien) {
        if (laQuanTri()) return;
        if (!Objects.equals(nguoiLapPhieu, nguoiThucHien)) {
            throw new NghiepVuException("chung", "Chỉ người lập phiếu hoặc Quản trị viên mới được hủy/điều chỉnh phiếu này");
        }
        if (thoiDiemLap != null && !thoiDiemLap.toLocalDate().equals(LocalDate.now(clock))) {
            throw new NghiepVuException("chung", "Chỉ được hủy/điều chỉnh phiếu trong ngày lập; phiếu cũ cần Quản trị viên xử lý");
        }
    }

    private static boolean laQuanTri() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "perm:*:w".equals(a.getAuthority()));
    }

    /** Ghi nhận một lần in giấy xác nhận để đánh dấu "BẢN SAO" từ lần in thứ 2 trở đi. */
    @YeuCauQuyen(ghi = LanNop.class)
    public int danhDauDaIn(Long lanNopId) {
        LanNop lan = db.khoaDeGhi(LanNop.class, lanNopId)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần nộp"));
        return lan.tangSoLanIn();
    }
}
