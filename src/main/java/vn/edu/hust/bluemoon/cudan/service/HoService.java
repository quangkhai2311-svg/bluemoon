package vn.edu.hust.bluemoon.cudan.service;

import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canDua;

import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DieuTietTheo;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.NhanDong;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.chung.rangbuoc.TaoMoi;
import vn.edu.hust.bluemoon.cudan.dto.HoDto;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.dto.HoXuatDto;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.DanhSachHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.HoChua;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.HoDauMa;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.HoDungMa;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.HoKhopTuKhoa;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.HoSoNhanKhauCuaHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.LichSuBienDong;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.LoHoDeXuat;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.MoiHo;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;

/** US-002: thêm hộ gắn với căn hộ và người đại diện. US-003: tìm, sửa hộ. */
@Service
@Transactional
public class HoService {

    private final DbGateway db;
    private final NhatKyKiemToanService nhatKyService;
    private final Clock clock;

    public HoService(DbGateway db, NhatKyKiemToanService nhatKyService, Clock clock) {
        this.db = db;
        this.nhatKyService = nhatKyService;
        this.clock = clock;
    }

    public record ChiTietHo(Ho ho, List<NhanKhau> dangO, List<BienDong> lichSu) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChiTietHo chiTiet(Long id) {
        return new ChiTietHo(lay(id), db.hoi(new HoSoNhanKhauCuaHo(id, TrangThaiCuTru.DANG_O)), db.hoi(new LichSuBienDong(id)));
    }

    public enum KieuTim { CHUA, DUNG_MA, DAU_MA }

    @Transactional(readOnly = true)
    public List<HoDto> dsDto(KieuTim kieu, String q, Pageable pageable) {
        if (Chuoi.chuanHoa(q) == null) return db.hoi(new DanhSachHo(pageable));
        return db.hoi(switch (kieu) {
            case DUNG_MA -> new HoDungMa(q, pageable);
            case DAU_MA -> new HoDauMa(q, pageable);
            case CHUA -> new HoChua(q, pageable);
        });
    }

    /** US-007: duyệt hết theo lô trong một snapshot, cùng điều kiện lọc với {@link #dsDto}. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    @YeuCauQuyen(doc = Ho.class, xuat = NhanKhau.class)
    public <E extends Exception> void duyetXuat(KieuTim kieu, String q, NhanDong<HoXuatDto, E> nhanDong) throws E {
        KieuTim loc = Chuoi.chuanHoa(q) == null ? KieuTim.CHUA : kieu;
        var trang = PhanTrang.tao(0, PhanTrang.KICH_THUOC_LO);
        long sauId = 0;
        while (true) {
            var lo = db.hoi(switch (loc) {
                case DUNG_MA -> LoHoDeXuat.dungMa(sauId, q, trang);
                case DAU_MA -> LoHoDeXuat.dauMa(sauId, q, trang);
                case CHUA -> LoHoDeXuat.chua(sauId, q, trang);
            });
            for (var h : lo) nhanDong.nhan(h);
            if (lo.size() < PhanTrang.KICH_THUOC_LO) return;
            sauId = lo.getLast().id();
        }
    }

    @Transactional(readOnly = true)
    public List<Ho> danhSach() {
        return db.hoi(new MoiHo());
    }

    /** US-003 AC1, AC2: chuỗi rỗng thì trả về tất cả; danh sách rỗng nghĩa là không tìm thấy. */
    @Transactional(readOnly = true)
    public List<Ho> timKiem(String tuKhoa) {
        return Chuoi.chuanHoa(tuKhoa) == null ? danhSach() : db.hoi(new HoKhopTuKhoa(tuKhoa));
    }

    @Transactional(readOnly = true)
    public Ho lay(Long id) {
        return db.tim(Ho.class, id);
    }

    @YeuCauQuyen(ghi = Ho.class)
    @Validated(TaoMoi.class)
    public Ho tao(@Valid HoForm f) {
        CanHo canHo = db.lay(canDua(CanHo.class, f.getCanHoId())).mot(CanHo.class, f.getCanHoId());
        return db.them(new Ho(f.getMaHo(), canHo, f.getNguoiDaiDien(), f.getSoDienThoai(), LocalDate.now(clock)));
    }

    /** US-003 AC3, AC4: bị từ chối thì dữ liệu cũ giữ nguyên. */
    @YeuCauQuyen(ghi = Ho.class)
    @DieuTietTheo(Ho.class)
    public Ho capNhat(Long id, @Valid HoForm f) {
        Ho ho = db.layDeSua(Ho.class, id, f.getPhienBan());
        String cu = ho.getNguoiDaiDien();
        ho.capNhat(f.getNguoiDaiDien(), f.getSoDienThoai());
        if (!cu.equals(ho.getNguoiDaiDien())) {
            nhatKyService.ghi("DOI_CHU_HO", ho.getMaHo(), "Đổi chủ hộ: " + cu + " -> " + ho.getNguoiDaiDien());
        }
        return ho;
    }
}
