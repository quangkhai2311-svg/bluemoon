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
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.gateway.HoGateway;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.dto.ThangNam;
import vn.edu.hust.bluemoon.thuphi.dto.ThongBaoPhiDto;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.gateway.DotDongGopGateway;
import vn.edu.hust.bluemoon.thuphi.gateway.KhoanPhaiThuGateway;
import vn.edu.hust.bluemoon.thuphi.gateway.KyThuGateway;

/** US-014: lọc hộ còn thiếu theo kỳ (tháng), phân loại quá hạn và xuất Phiếu thông báo phí gửi từng hộ. */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
@YeuCauQuyen(doc = {KhoanPhaiThu.class, KyThu.class})
public class CongNoService {

    private final KhoanPhaiThuGateway phaiThuGateway;
    private final KyThuGateway kyThuGateway;
    private final HoGateway hoGateway;
    private final DotDongGopGateway dotGateway;
    private final Clock clock;

    public CongNoService(KhoanPhaiThuGateway phaiThuGateway, KyThuGateway kyThuGateway,
                         HoGateway hoGateway, DotDongGopGateway dotGateway,
                         Clock clock) {
        this.phaiThuGateway = phaiThuGateway;
        this.kyThuGateway = kyThuGateway;
        this.hoGateway = hoGateway;
        this.dotGateway = dotGateway;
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
        ThangNam.kiemTra(new KiemTra(), thang, nam).nemNeuCoLoi();
        LocalDate homNay = LocalDate.now(clock);
        LocalDate hanTruoc = chiQuaHan ? homNay : null;
        List<PhaiThuDto> ds;
        BigDecimal tong;
        long soHo;
        boolean coTrangSau = false;
        if (pageable == null) {
            ds = phaiThuGateway.conThieuDto(nam, thang, khoanThuId, hanTruoc);
            tong = ds.stream().map(PhaiThuDto::soConThieu).reduce(BigDecimal.ZERO, BigDecimal::add);
            soHo = ds.stream().map(PhaiThuDto::hoId).distinct().count();
        } else {
            Slice<PhaiThuDto> slice = phaiThuGateway.conThieuDto(nam, thang, khoanThuId, hanTruoc, pageable);
            ds = slice.getContent();
            coTrangSau = slice.hasNext();
            if (pageable.getPageNumber() == 0 && !coTrangSau) {
                tong = ds.stream().map(PhaiThuDto::soConThieu).reduce(BigDecimal.ZERO, BigDecimal::add);
                soHo = ds.stream().map(PhaiThuDto::hoId).distinct().count();
            } else {
                var tongHop = phaiThuGateway.tongHopConThieu(nam, thang, khoanThuId, hanTruoc);
                soHo = tongHop.soHo();
                tong = tongHop.tongConThieu() == null ? BigDecimal.ZERO : tongHop.tongConThieu();
            }
        }
        var tongHopQuaHan = phaiThuGateway.tongHopConThieu(nam, thang, khoanThuId, homNay);
        long soHoQuaHan = tongHopQuaHan.soHo();
        BigDecimal tongQuaHan = tongHopQuaHan.tongConThieu() == null ? BigDecimal.ZERO : tongHopQuaHan.tongConThieu();
        boolean coKy = kyThuGateway.coKy(nam, thang, khoanThuId);
        long chuaLap = phaiThuGateway.demChuaLapDuoc(nam, thang, khoanThuId);
        return new KetQuaCongNo(thang, nam, ds, tong, soHo, coKy, chuaLap, coTrangSau, soHoQuaHan, tongQuaHan);
    }

    @FunctionalInterface
    public interface NhanDong<E extends Exception> {
        void nhan(PhaiThuDto dong, boolean quaHan) throws E;
    }

    /** Duyệt một snapshot, mỗi hộ có tối đa một dòng cho từng khoản trong kỳ. */
    public <E extends Exception> BigDecimal duyetCongNo(ThangNam ky, Long khoanThuId, boolean chiQuaHan,
                                                      NhanDong<E> nhanDong) throws E {
        LocalDate nay = LocalDate.now(clock);
        BigDecimal tong = BigDecimal.ZERO;
        PhaiThuDto sau = null;
        while (true) {
            var lo = phaiThuGateway.loConThieu(ky.nam(), ky.thang(), khoanThuId, chiQuaHan ? nay : null, sau);
            for (var d : lo) {
                nhanDong.nhan(d, KhoanPhaiThu.quaHan(d.hanNop(), nay, d.soConThieu()));
                tong = tong.add(d.soConThieu());
            }
            if (lo.size() < PhanTrang.KICH_THUOC_LO) return tong;
            sau = lo.getLast();
        }
    }

    /** Phiếu thông báo phí theo kỳ gửi từng hộ (trước khi nộp): gồm các khoản bắt buộc và tách riêng đợt tự nguyện. */
    @YeuCauQuyen(doc = {Ho.class, KhoanPhaiThu.class, KyThu.class, DotDongGop.class})
    public ThongBaoPhiDto thongBaoPhi(Long hoId, int thang, int nam) {
        ThangNam.kiemTra(new KiemTra(), thang, nam).nemNeuCoLoi();
        Ho ho = hoGateway.findById(hoId)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy hộ"));
        LocalDate homNay = LocalDate.now(clock);
        List<KhoanPhaiThu> ds = phaiThuGateway.cuaHoTrongKy(hoId, nam, thang);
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
        List<ThongBaoPhiDto.DotTuNguyenTrongThongBao> dotTuNguyen = dotGateway.dangMo(homNay)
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
