package vn.edu.hust.bluemoon.thuphi.service;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DieuTietTheo;
import vn.edu.hust.bluemoon.cauhinh.db.TheoLuat;
import vn.edu.hust.bluemoon.cauhinh.db.UuTien;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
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
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.LanNopCuaHo;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.LanNopTheoMaPhien;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.LichSuNop;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.PhaiThuCuaHo;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.ThongTinLanNop;

/**
 * US-010: ghi từng lần hộ nộp tiền. US-011: lưu lại cùng một lần nộp không ghi thêm.
 * Ghi lần nộp và cộng số đã thu nằm trong cùng một giao dịch CSDL: lỗi giữa chừng thì không có gì được ghi (AC4).
 */
@Service
@Transactional
public class NopTienService {

    private final DbGateway db;
    private final DongGopService dongGopService;
    private final QuyenSuaPhieu quyenSua;
    private final NhatKyKiemToanService nhatKy;
    private final Clock clock;

    NopTienService(DbGateway db, DongGopService dongGopService, QuyenSuaPhieu quyenSua, NhatKyKiemToanService nhatKy, Clock clock) {
        this.db = db;
        this.dongGopService = dongGopService;
        this.quyenSua = quyenSua;
        this.nhatKy = nhatKy;
        this.clock = clock;
    }

    public record ThuPhiCuaHo(List<PhaiThuDto> phaiThu, List<LanNopDto> lanNop, List<DongGopDto> dongGop) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ThuPhiCuaHo thuPhiCuaHo(Long hoId, boolean chiPhaiThu) {
        List<PhaiThuDto> phaiThu = db.hoi(new PhaiThuCuaHo(hoId));
        if (chiPhaiThu) {
            return new ThuPhiCuaHo(phaiThu, List.of(), List.of());
        }
        return new ThuPhiCuaHo(phaiThu, lanNopDtoCuaHo(hoId), dongGopService.dongGopDtoCuaHo(hoId));
    }

    @Transactional(readOnly = true)
    public List<LanNopDto> lichSuDto(Pageable pageable) {
        return db.hoi(new LichSuNop(pageable.getPageSize(), pageable.getOffset())).stream().map(quyenSua::voiQuyen).toList();
    }

    @Transactional(readOnly = true)
    public List<LanNopDto> lanNopDtoCuaHo(Long hoId) {
        return db.hoi(new LanNopCuaHo(hoId)).stream().map(quyenSua::voiQuyen).toList();
    }

    @Transactional(readOnly = true)
    public LanNopDto layLanNopDto(Long id) {
        return db.hoi(new ThongTinLanNop(id)).map(quyenSua::voiQuyen)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần nộp"));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    @YeuCauQuyen(ghi = {KhoanPhaiThu.class, LanNop.class})
    @TheoLuat(LuatThuPhi.NopTien.class)
    @UuTien(10)
    @DieuTietTheo(value = KhoanPhaiThu.class, getter = "getKhoanPhaiThuId")
    public KetQuaGhiNop ghi(@Valid NopTienForm f, String nguoiThu) {
        KhoanPhaiThu p = db.layDeSua(KhoanPhaiThu.class, f.getKhoanPhaiThuId());
        LanNop moi = new LanNop(f.getMaPhien(), p, SoTien.doc(f.getSoTien()), f.getNguoiNop(), nguoiThu, LocalDateTime.now(clock),
                f.getGhiChu(), quyenSua.tenNguoiThu(nguoiThu), HinhThucThanhToan.tuChuoi(f.getHinhThuc()));
        // US-011 AC1: xét gửi lại trước số còn thiếu, để bấm lưu lại sau khi đã nộp đủ vẫn báo "đã lưu" chứ không báo lỗi
        Optional<LanNop> daLuu = db.hoi(new LanNopTheoMaPhien(f.getMaPhien()));
        if (daLuu.isPresent()) return new KetQuaGhiNop(daLuu.get().guiLai(moi), true);
        p.nopThem(moi.getSoTien());
        return new KetQuaGhiNop(db.them(moi), false);
    }

    /** Hủy phiếu thu ghi nhầm: không xóa cứng, bắt buộc lý do. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    @YeuCauQuyen(ghi = {KhoanPhaiThu.class, LanNop.class})
    @TheoLuat(LuatThuPhi.HuyPhieuThu.class)
    @DieuTietTheo(LanNop.class)
    public LanNopDto huy(Long lanNopId, @Valid HuyGiaoDichForm f, String nguoiSua) {
        LanNop lan = db.layDeSua(LanNop.class, lanNopId);
        lan.getKhoanPhaiThu().truSoDaThu(lan.getSoTien());
        lan.huy(f.getLyDo(), nguoiSua, LocalDateTime.now(clock));
        nhatKy.ghi("HUY_LAN_NOP", lan.getMaGiaoDich(), "Hủy " + SoTien.hienThi(lan.getSoTien()) + " — Lý do: " + f.getLyDo());
        return layLanNopDto(lanNopId);
    }

    /**
     * Điều chỉnh số tiền phiếu thu đã ghi (nguyên tử trong 1 giao dịch):
     * hủy mềm phiếu cũ + sinh phiếu mới với số tiền đúng, giữ ngày thu và người thu gốc, không cho thu vượt.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    @YeuCauQuyen(ghi = {KhoanPhaiThu.class, LanNop.class})
    @TheoLuat(LuatThuPhi.DieuChinhPhieuThu.class)
    @DieuTietTheo(LanNop.class)
    public LanNopDto dieuChinh(Long lanNopId, @Valid DieuChinhGiaoDichForm f, String nguoiSua) {
        LanNop cu = db.layDeSua(LanNop.class, lanNopId);
        BigDecimal soTienMoi = SoTien.doc(f.getSoTienMoi());
        KhoanPhaiThu p = cu.getKhoanPhaiThu();
        cu.huy(f.lyDoHuyPhieuCu(), nguoiSua, LocalDateTime.now(clock));
        p.truSoDaThu(cu.getSoTien());
        p.congSoDaThu(soTienMoi);
        LanNop moi = db.them(cu.thayThe(UUID.randomUUID().toString(), soTienMoi, f.hinhThucMoi(cu.getHinhThuc()),
                f.ghiChuPhieuMoi(cu.getMaGiaoDich())));
        nhatKy.ghi("DIEU_CHINH_LAN_NOP", cu.getMaGiaoDich() + "->" + moi.getMaGiaoDich(),
                SoTien.hienThi(cu.getSoTien()) + " -> " + SoTien.hienThi(soTienMoi) + " — Lý do: " + f.getLyDo());
        return layLanNopDto(moi.getId());
    }

    /** Ghi nhận một lần in giấy xác nhận để đánh dấu "BẢN SAO" từ lần in thứ 2 trở đi. */
    @YeuCauQuyen(ghi = LanNop.class)
    @DieuTietTheo(LanNop.class)
    public LanNopDto danhDauDaIn(Long lanNopId) {
        db.layDeSua(LanNop.class, lanNopId).tangSoLanIn();
        // Cùng giao dịch giữ khóa phiếu, không ghép lượt in mới với trạng thái cũ.
        return layLanNopDto(lanNopId);
    }
}
