package vn.edu.hust.bluemoon.thuphi.service;

import jakarta.validation.Valid;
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
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.chung.rangbuoc.NamHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ThangHopLe;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.dto.ThangNam;
import vn.edu.hust.bluemoon.thuphi.dto.ThongBaoPhiDto;
import vn.edu.hust.bluemoon.thuphi.dto.TinhHinhKy;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.CoKyTrongThang;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.ConThieu;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.DotDangMo;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.KhoanCuaHoTrongKy;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.LoConThieu;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.NoTruocKy;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.SoHoChuaLapDuoc;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.TinhHinhThu;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.TongConThieu;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.TrangConThieu;

/** US-014: lọc hộ còn thiếu theo kỳ (tháng), phân loại quá hạn và xuất Phiếu thông báo phí gửi từng hộ. */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
@YeuCauQuyen(doc = {KhoanPhaiThu.class, KyThu.class})
public class CongNoService {

    private final DbGateway db;
    private final Clock clock;

    CongNoService(DbGateway db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    /**
     * AC1: hộ mới nộp một phần hiện với số còn thiếu = phải thu − đã thu.
     * AC2: hộ đã nộp đủ không hiện. AC3: không hộ nào thiếu thì danh sách rỗng.
     */
    public KetQuaCongNo locConThieu(@ThangHopLe int thang, @NamHopLe int nam, Long khoanThuId) {
        return locConThieu(thang, nam, khoanThuId, false, null);
    }

    public KetQuaCongNo locConThieu(@ThangHopLe int thang, @NamHopLe int nam, Long khoanThuId, Pageable pageable) {
        return locConThieu(thang, nam, khoanThuId, false, pageable);
    }

    public KetQuaCongNo locConThieu(@ThangHopLe int thang, @NamHopLe int nam, Long khoanThuId, boolean chiQuaHan, Pageable pageable) {
        LocalDate homNay = LocalDate.now(clock);
        LocalDate hanTruoc = chiQuaHan ? homNay : null;
        List<PhaiThuDto> ds;
        BigDecimal tong;
        long soHo;
        boolean coTrangSau = false;
        if (pageable == null) {
            ds = db.hoi(new ConThieu(nam, thang, khoanThuId, hanTruoc));
            tong = ds.stream().map(PhaiThuDto::soConThieu).reduce(BigDecimal.ZERO, BigDecimal::add);
            soHo = ds.stream().map(PhaiThuDto::hoId).distinct().count();
        } else {
            Slice<PhaiThuDto> slice = db.hoi(new TrangConThieu(nam, thang, khoanThuId, hanTruoc, pageable));
            ds = slice.getContent();
            coTrangSau = slice.hasNext();
            if (pageable.getPageNumber() == 0 && !coTrangSau) {
                tong = ds.stream().map(PhaiThuDto::soConThieu).reduce(BigDecimal.ZERO, BigDecimal::add);
                soHo = ds.stream().map(PhaiThuDto::hoId).distinct().count();
            } else {
                var tongHop = db.hoi(new TongConThieu(nam, thang, khoanThuId, hanTruoc));
                soHo = tongHop.soHo();
                tong = tongHop.tongConThieu() == null ? BigDecimal.ZERO : tongHop.tongConThieu();
            }
        }
        var tongHopQuaHan = db.hoi(new TongConThieu(nam, thang, khoanThuId, homNay));
        long soHoQuaHan = tongHopQuaHan.soHo();
        BigDecimal tongQuaHan = tongHopQuaHan.tongConThieu() == null ? BigDecimal.ZERO : tongHopQuaHan.tongConThieu();
        boolean coKy = db.hoi(new CoKyTrongThang(nam, thang, khoanThuId));
        long chuaLap = db.hoi(new SoHoChuaLapDuoc(nam, thang, khoanThuId));
        return new KetQuaCongNo(thang, nam, ds, tong, soHo, coKy, chuaLap, coTrangSau, soHoQuaHan, tongQuaHan, homNay);
    }

    @FunctionalInterface
    public interface NhanTungDong<E extends Exception> {
        void nhan(PhaiThuDto dongDuLieu, boolean quaHan) throws E;
    }

    /** Duyệt một snapshot, mỗi hộ có tối đa một dòng cho từng khoản trong kỳ. */
    public <E extends Exception> BigDecimal duyetCongNo(@Valid ThangNam ky, Long khoanThuId, boolean chiQuaHan,
                                                      NhanTungDong<E> nhanTungDong) throws E {
        LocalDate homNay = LocalDate.now(clock);
        BigDecimal tong = BigDecimal.ZERO;
        PhaiThuDto sau = null;
        while (true) {
            var motLo = loConThieu(ky, khoanThuId, chiQuaHan ? homNay : null, sau);
            for (var d : motLo) {
                nhanTungDong.nhan(d, KhoanPhaiThu.quaHan(d.hanNop(), homNay, d.soConThieu()));
                tong = tong.add(d.soConThieu());
            }
            if (motLo.size() < PhanTrang.KICH_THUOC_LO) return tong;
            sau = motLo.getLast();
        }
    }

    /** Phiếu thông báo phí theo kỳ gửi từng hộ (trước khi nộp): gồm các khoản bắt buộc và tách riêng đợt tự nguyện. */
    @YeuCauQuyen(doc = {Ho.class, KhoanPhaiThu.class, KyThu.class, DotDongGop.class})
    public ThongBaoPhiDto thongBaoPhi(Long hoId, @ThangHopLe int thang, @NamHopLe int nam) {
        Ho ho = db.tim(Ho.class, hoId);
        LocalDate homNay = LocalDate.now(clock);
        List<KhoanPhaiThu> ds = db.hoi(new KhoanCuaHoTrongKy(hoId, nam, thang));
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
                        k.getLyDoChuaLap(),
                        k.getSoTinhBanDau(),
                        k.getLyDoDieuChinh(),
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
        List<ThongBaoPhiDto.DotTuNguyenTrongThongBao> dotTuNguyen = db.hoi(new DotDangMo(homNay))
                .stream()
                .map(d -> new ThongBaoPhiDto.DotTuNguyenTrongThongBao(
                        d.getId(), d.getKhoanThu().getMaKhoanThu(), d.getKhoanThu().getTenKhoanThu(),
                        d.getTenDot(), d.getNgayBatDau(), d.getNgayKetThuc()))
                .toList();
        List<ThongBaoPhiDto.NoKyTruoc> noKyTruoc = db.hoi(new NoTruocKy(hoId, nam, thang)).stream()
                .map(k -> new ThongBaoPhiDto.NoKyTruoc(k.getId(), k.getKyThu().getThang(), k.getKyThu().getNam(),
                        k.getKyThu().getKhoanThu().getMaKhoanThu(), k.getKyThu().getKhoanThu().getTenKhoanThu(), k.getKyThu().getHanNop(), k.getSoConThieu()))
                .toList();
        BigDecimal tongNoKyTruoc = noKyTruoc.stream().map(ThongBaoPhiDto.NoKyTruoc::soConThieu)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tongCanNop = tongConThieu.add(tongNoKyTruoc);
        return new ThongBaoPhiDto(
                ho.getId(), ho.getMaHo(), ho.getCanHo().getMaCanHo(), ho.getCanHo().getDienTich(),
                ho.getNguoiDaiDien(), ho.getSoDienThoai(), thang, nam, homNay,
                khoanBatBuoc, tongPhaiThu, tongDaThu, tongConThieu,
                SoTien.bangChuTong(tongConThieu),
                dotTuNguyen, noKyTruoc, tongNoKyTruoc, tongCanNop, SoTien.bangChuTong(tongCanNop));
    }

    /** US-015: phải thu, đã thu, còn thiếu từng kỳ trong năm. Chưa lập kỳ nào thì danh sách rỗng. */
    public List<TinhHinhKy> tinhHinh(@NamHopLe int nam) {
        return db.hoi(new TinhHinhThu(nam, null, null));
    }

    /**
     * coKy = false: tháng này chưa lập kỳ thu nào (khác với "đã lập và mọi hộ đã nộp đủ").
     * homNay: ngày của máy chủ, để màn hình đánh dấu quá hạn khớp với số hộ quá hạn.
     */
    public record KetQuaCongNo(int thang, int nam, List<PhaiThuDto> ds, BigDecimal tongConThieu,
                               long soHo, boolean coKy, long soChuaLapDuoc, boolean coTrangSau,
                               long soHoQuaHan, BigDecimal tongQuaHan, LocalDate homNay) {
    }

    private List<PhaiThuDto> loConThieu(ThangNam ky, Long khoanThuId, LocalDate hanTruoc, PhaiThuDto sau) {
        return db.hoi(new LoConThieu(ky.nam(), ky.thang(), khoanThuId, hanTruoc,
                sau == null ? null : sau.maHo(), sau == null ? null : sau.maKhoanThu(),
                PhanTrang.tao(0, PhanTrang.KICH_THUOC_LO)));
    }
}
