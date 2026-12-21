package vn.edu.hust.bluemoon.thuphi.service;


import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.repo.HoRepository;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.dto.ThongBaoPhiDto;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.repo.DotDongGopRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KyThuRepository;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;

/** US-014: lọc hộ còn thiếu theo kỳ (tháng), phân loại quá hạn và xuất Phiếu thông báo phí gửi từng hộ. */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
@YeuCauQuyen(doc = {KhoanPhaiThu.class, KyThu.class})
public class CongNoService {

    private final KhoanPhaiThuRepository phaiThuRepo;
    private final KyThuRepository kyThuRepo;
    private final HoRepository hoRepo;
    private final DotDongGopRepository dotRepo;
    private final DbGateway db;
    private final Clock clock;

    public CongNoService(KhoanPhaiThuRepository phaiThuRepo, KyThuRepository kyThuRepo,
                         HoRepository hoRepo, DotDongGopRepository dotRepo,
                         DbGateway db, Clock clock) {
        this.phaiThuRepo = phaiThuRepo;
        this.kyThuRepo = kyThuRepo;
        this.hoRepo = hoRepo;
        this.dotRepo = dotRepo;
        this.db = db;
        this.clock = clock;
    }

    /**
     * AC1: hộ mới nộp một phần hiện với số còn thiếu = phải thu − đã thu.
     * AC2: hộ đã nộp đủ không hiện. AC3: không hộ nào thiếu thì danh sách rỗng.
     */
    public KetQuaCongNo locConThieu(int thang, int nam, Long khoanThuId) {
        return locConThieu(thang, nam, khoanThuId, false, null);
    }

    public KetQuaCongNo locConThieu(int thang, int nam, Long khoanThuId, Pageable pageable) {
        return locConThieu(thang, nam, khoanThuId, false, pageable);
    }

    public KetQuaCongNo locConThieu(int thang, int nam, Long khoanThuId, boolean chiQuaHan, Pageable pageable) {
        new KiemTra()
                .neu(thang < 1 || thang > 12, "thang", "Tháng phải từ 1 đến 12")
                .neu(nam < 2000 || nam > 2100, "nam", "Năm không hợp lệ")
                .nemNeuCoLoi();
        LocalDate homNay = LocalDate.now(clock);
        LocalDate hanTruoc = chiQuaHan ? homNay : null;
        List<PhaiThuDto> ds;
        BigDecimal tong;
        long soHo;
        boolean coTrangSau = false;
        if (pageable == null) {
            ds = db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.conThieuDto(nam, thang, khoanThuId, hanTruoc));
            tong = ds.stream().map(PhaiThuDto::soConThieu).reduce(BigDecimal.ZERO, BigDecimal::add);
            soHo = ds.stream().map(PhaiThuDto::hoId).distinct().count();
        } else {
            Slice<PhaiThuDto> slice = db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.conThieuDto(nam, thang, khoanThuId, hanTruoc, pageable));
            ds = slice.getContent();
            coTrangSau = slice.hasNext();
            if (pageable.getPageNumber() == 0 && !coTrangSau) {
                tong = ds.stream().map(PhaiThuDto::soConThieu).reduce(BigDecimal.ZERO, BigDecimal::add);
                soHo = ds.stream().map(PhaiThuDto::hoId).distinct().count();
            } else {
                var tongHop = db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.tongHopConThieu(nam, thang, khoanThuId, hanTruoc));
                soHo = tongHop.soHo();
                tong = tongHop.tongConThieu() == null ? BigDecimal.ZERO : tongHop.tongConThieu();
            }
        }
        var tongHopQuaHan = db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.tongHopConThieu(nam, thang, khoanThuId, homNay));
        long soHoQuaHan = tongHopQuaHan.soHo();
        BigDecimal tongQuaHan = tongHopQuaHan.tongConThieu() == null ? BigDecimal.ZERO : tongHopQuaHan.tongConThieu();
        boolean coKy = db.doc(KyThu.class, () -> kyThuRepo.coKy(nam, thang, khoanThuId));
        long chuaLap = db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.demChuaLapDuoc(nam, thang, khoanThuId));
        return new KetQuaCongNo(thang, nam, ds, tong, soHo, coKy, chuaLap, coTrangSau, soHoQuaHan, tongQuaHan);
    }

    /** Phiếu thông báo phí theo kỳ gửi từng hộ (trước khi nộp): gồm các khoản bắt buộc và tách riêng đợt tự nguyện. */
    @YeuCauQuyen(doc = {Ho.class, KhoanPhaiThu.class, KyThu.class, DotDongGop.class})
    public ThongBaoPhiDto thongBaoPhi(Long hoId, int thang, int nam) {
        new KiemTra()
                .neu(thang < 1 || thang > 12, "thang", "Tháng phải từ 1 đến 12")
                .neu(nam < 2000 || nam > 2100, "nam", "Năm không hợp lệ")
                .nemNeuCoLoi();
        Ho ho = db.doc(Ho.class, () -> hoRepo.findById(hoId))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy hộ"));
        LocalDate homNay = LocalDate.now(clock);
        List<KhoanPhaiThu> ds = db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.cuaHoTrongKy(hoId, nam, thang));
        List<ThongBaoPhiDto.KhoanTrongThongBao> khoanBatBuoc = ds.stream()
                .map(k -> new ThongBaoPhiDto.KhoanTrongThongBao(
                        k.getId(),
                        k.getKyThu().getKhoanThu().getMaKhoanThu(),
                        k.getKyThu().getKhoanThu().getTenKhoanThu(),
                        k.getKyThu().getCachTinh(),
                        k.getKyThu().getDonGia(),
                        k.getDienTich(),
                        k.getKyThu().getHanNop(),
                        k.getSoPhaiThu(),
                        k.getSoDaThu(),
                        k.getTrangThai(),
                        k.getLyDo(),
                        homNay))
                .toList();
        BigDecimal tongPhaiThu = khoanBatBuoc.stream()
                .map(ThongBaoPhiDto.KhoanTrongThongBao::soPhaiThu)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tongDaThu = khoanBatBuoc.stream()
                .map(ThongBaoPhiDto.KhoanTrongThongBao::soDaThu)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tongConThieu = khoanBatBuoc.stream()
                .map(ThongBaoPhiDto.KhoanTrongThongBao::soConThieu)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<ThongBaoPhiDto.DotTuNguyenTrongThongBao> dotTuNguyen = db.doc(DotDongGop.class, () -> dotRepo.dangMo(homNay))
                .stream()
                .map(d -> new ThongBaoPhiDto.DotTuNguyenTrongThongBao(
                        d.getId(), d.getKhoanThu().getMaKhoanThu(), d.getKhoanThu().getTenKhoanThu(),
                        d.getTenDot(), d.getNgayBatDau(), d.getNgayKetThuc()))
                .toList();
        return new ThongBaoPhiDto(
                ho.getId(), ho.getMaHo(), ho.getCanHo().getMaCanHo(), ho.getCanHo().getDienTich(),
                ho.getNguoiDaiDien(), ho.getSoDienThoai(), thang, nam, homNay,
                khoanBatBuoc, tongPhaiThu, tongDaThu, tongConThieu,
                tongConThieu.signum() > 0 ? SoTien.bangChuTrenPhieu(tongConThieu) : "Không đồng",
                dotTuNguyen);
    }

    /** coKy = false: tháng này chưa lập kỳ thu nào (khác với "đã lập và mọi hộ đã nộp đủ"). */
    public record KetQuaCongNo(int thang, int nam, List<PhaiThuDto> ds, BigDecimal tongConThieu,
                               long soHo, boolean coKy, long soChuaLapDuoc, boolean coTrangSau,
                               long soHoQuaHan, BigDecimal tongQuaHan) {
    }
}
