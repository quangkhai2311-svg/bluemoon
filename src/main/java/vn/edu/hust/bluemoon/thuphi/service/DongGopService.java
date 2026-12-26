package vn.edu.hust.bluemoon.thuphi.service;

import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canDua;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DaLay;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DieuTietTheo;
import vn.edu.hust.bluemoon.cauhinh.db.TheoLuat;
import vn.edu.hust.bluemoon.cauhinh.db.UuTien;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.NhanTungDong;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopDto;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.DongGop;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.HinhThucThanhToan;
import vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.DongGopCuaDot;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.DongGopCuaHo;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.DongGopTheoMaPhien;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.DotDangMo;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.LoDongGopCuaDot;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.ThongTinDongGop;

/**
 * US-012: ghi khoản đóng góp tự nguyện theo hộ và đợt. Đóng góp không có "số phải thu",
 * nên không tạo nợ cho hộ không tham gia (AC2) và không có giới hạn trên như phí bắt buộc.
 * Chống ghi trùng bằng ràng buộc UNIQUE(ma_phien) ở CSDL thay vì khóa dòng dot_dong_gop,
 * giúp nhiều hộ đóng góp song song vào cùng một đợt mà không bị xếp hàng tuần tự.
 */
@Service
@Transactional
public class DongGopService {

    private final DbGateway db;
    private final QuyenSuaPhieu quyenSua;
    private final NhatKyKiemToanService nhatKy;
    private final Clock clock;

    DongGopService(DbGateway db, QuyenSuaPhieu quyenSua, NhatKyKiemToanService nhatKy, Clock clock) {
        this.db = db;
        this.quyenSua = quyenSua;
        this.nhatKy = nhatKy;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DotDongGop layDot(Long dotId) {
        return db.tim(DotDongGop.class, dotId);
    }

    @Transactional(readOnly = true)
    public List<DongGopDto> dongGopDtoCuaHo(Long hoId) {
        return db.hoi(new DongGopCuaHo(hoId)).stream().map(quyenSua::voiQuyen).toList();
    }

    private static BigDecimal tongHopLe(List<DongGopDto> ds) {
        return ds.stream().filter(d -> TrangThaiGiaoDich.HOP_LE.name().equals(d.trangThai()))
                .map(DongGopDto::soTien).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Cùng thứ tự với chi tiết đợt. Tổng lấy từ đúng các lô đã gửi trong một snapshot. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public <E extends Exception> BigDecimal duyetDot(Long dotId, NhanTungDong<DongGopDto, E> nhanTungDong) throws E {
        BigDecimal tong = BigDecimal.ZERO;
        DongGopDto sau = null;
        while (true) {
            var motLo = loCuaDot(dotId, sau);
            for (var dongDuLieu : motLo) nhanTungDong.nhan(dongDuLieu);
            tong = tong.add(tongHopLe(motLo));
            if (motLo.size() < PhanTrang.KICH_THUOC_LO) return tong;
            sau = motLo.getLast();
        }
    }

    private List<DongGopDto> loCuaDot(Long dotId, DongGopDto sau) {
        return db.hoi(new LoDongGopCuaDot(dotId,
                sau == null ? null : sau.thoiDiem(), sau == null ? null : sau.id(),
                PhanTrang.tao(0, PhanTrang.KICH_THUOC_LO)));
    }

    public record ChiTietDot(DotDongGop dot, BigDecimal tong, List<DongGopDto> ds) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChiTietDot chiTietDot(Long dotId) {
        List<DongGopDto> ds = cuaDotDto(dotId);
        return new ChiTietDot(layDot(dotId), tongHopLe(ds), ds);
    }

    @Transactional(readOnly = true)
    public List<DongGopDto> cuaDotDto(Long dotId) {
        return db.hoi(new DongGopCuaDot(dotId)).stream().map(quyenSua::voiQuyen).toList();
    }

    @Transactional(readOnly = true)
    public DongGopDto layDongGopDto(Long id) {
        return db.hoi(new ThongTinDongGop(id)).map(quyenSua::voiQuyen)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần đóng góp"));
    }

    /** Các đợt đang nhận đóng góp hôm nay, để thủ quỹ chọn nhanh ở trang Nộp tiền. */
    @Transactional(readOnly = true)
    public List<DotDongGop> dotDangMo() {
        return db.hoi(new DotDangMo(LocalDate.now(clock)));
    }

    @UuTien(10)
    @YeuCauQuyen(doc = {DotDongGop.class, Ho.class}, ghi = DongGop.class)
    @DieuTietTheo(value = Ho.class, getter = "getHoId")
    public KetQuaDongGop ghi(@Valid DongGopForm f, String nguoiThu) {
        // Giữ hộ để hộ không bị đóng trong lúc đang nhận tiền.
        DaLay d = db.lay(canDua(DotDongGop.class, f.getDotId()), canDua(Ho.class, f.getHoId()));
        DotDongGop dot = d.mot(DotDongGop.class, f.getDotId());
        Ho ho = d.mot(Ho.class, f.getHoId());
        DongGop moi = new DongGop(f.getMaPhien(), dot, ho, SoTien.doc(f.getSoTien()), f.getNguoiDong(), nguoiThu,
                LocalDateTime.now(clock), f.getGhiChu(), quyenSua.tenNguoiThu(nguoiThu), HinhThucThanhToan.tuChuoi(f.getHinhThuc()));
        // Lưu lại cùng một form (bấm Lưu hai lần, bấm Back rồi Lưu) không ghi thêm.
        Optional<DongGop> daLuu = db.hoi(new DongGopTheoMaPhien(f.getMaPhien()));
        if (daLuu.isPresent()) return new KetQuaDongGop(daLuu.get().guiLai(moi), true);
        return new KetQuaDongGop(db.them(dot.nhanDongGopMoi(moi, moi.getThoiDiem().toLocalDate())), false);
    }

    /** Hủy phiếu đóng góp ghi nhầm: không xóa cứng, bắt buộc lý do, tự động loại khỏi tổng thu đợt & thống kê. */
    @YeuCauQuyen(ghi = DongGop.class)
    @TheoLuat(LuatThuPhi.HuyDongGop.class)
    @DieuTietTheo(DongGop.class)
    public DongGopDto huy(Long dongGopId, @Valid HuyGiaoDichForm f, String nguoiSua) {
        DongGop d = db.layDeSua(DongGop.class, dongGopId);
        d.huy(f.getLyDo(), nguoiSua, LocalDateTime.now(clock));
        nhatKy.ghi("HUY_DONG_GOP", d.getMaGiaoDich(), "Hủy " + SoTien.hienThi(d.getSoTien()) + " — Lý do: " + f.getLyDo());
        return layDongGopDto(dongGopId);
    }

    /** Ghi nhận một lần in giấy xác nhận đóng góp để đánh dấu "BẢN SAO" từ lần in thứ 2 trở đi. */
    @YeuCauQuyen(ghi = DongGop.class)
    @DieuTietTheo(DongGop.class)
    public DongGopDto danhDauDaIn(Long dongGopId) {
        db.layDeSua(DongGop.class, dongGopId).tangSoLanIn();
        // Cùng giao dịch giữ khóa phiếu, không ghép lượt in mới với trạng thái cũ.
        return layDongGopDto(dongGopId);
    }
}
