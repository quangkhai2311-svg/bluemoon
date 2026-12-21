package vn.edu.hust.bluemoon.thuphi.service;


import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService;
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

    /** Hủy phiếu thu ghi nhầm: không xóa cứng, bắt buộc lý do, tự trừ lại số đã thu và ghi nhật ký kiểm toán. */
    @YeuCauQuyen(ghi = {KhoanPhaiThu.class, LanNop.class})
    public LanNopDto huy(Long lanNopId, HuyGiaoDichForm f, String nguoiHuy) {
        HuyGiaoDichForm form = f == null ? new HuyGiaoDichForm() : f;
        String lyDo = KiemTra.chuanHoa(form.getLyDo());
        KiemTra.tu(form).batBuoc("lyDo", lyDo, "lý do hủy").nemNeuCoLoi();

        LanNop lan = db.khoaDeGhi(LanNop.class, lanNopId)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần nộp"));
        if (lan.isDaHuy()) {
            throw new NghiepVuException("chung", "Phiếu thu này đã được hủy trước đó");
        }
        KhoanPhaiThu p = db.khoaDeGhi(KhoanPhaiThu.class, lan.getKhoanPhaiThu().getId())
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy khoản phải thu"));
        p.huyGhiNhan(lan.getSoTien());
        lan.huy(lyDo, nguoiHuy, LocalDateTime.now(clock));
        nhatKyService.ghi("HUY_LAN_NOP", lan.getMaGiaoDich(),
                "Hủy " + SoTien.hienThi(lan.getSoTien()) + " đ — Lý do: " + lyDo);
        return layLanNopDto(lanNopId);
    }

    /** Ghi nhận một lần in giấy xác nhận để đánh dấu "BẢN SAO" từ lần in thứ 2 trở đi. */
    @YeuCauQuyen(ghi = LanNop.class)
    public int danhDauDaIn(Long lanNopId) {
        LanNop lan = db.khoaDeGhi(LanNop.class, lanNopId)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần nộp"));
        return lan.tangSoLanIn();
    }
}
