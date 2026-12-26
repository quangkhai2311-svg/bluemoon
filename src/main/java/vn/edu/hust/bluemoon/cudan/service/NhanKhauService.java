package vn.edu.hust.bluemoon.cudan.service;

import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canDua;
import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canSua;

import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.CanDong;
import vn.edu.hust.bluemoon.cauhinh.db.DaLay;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DieuTietTheo;
import vn.edu.hust.bluemoon.cauhinh.db.TheoLuat;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.cudan.dto.ChuyenDiForm;
import vn.edu.hust.bluemoon.cudan.dto.NhanKhauForm;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiBienDong;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.NgungTamTru;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.HoSoNhanKhauCuaHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.LaChuHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.NhanKhauTheoMa;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;

/** US-004: thêm nhân khẩu; US-005: ghi chuyển đến, chuyển đi và giữ lịch sử biến động. */
@Service
@Transactional
public class NhanKhauService {

    private final DbGateway db;
    private final SoBienDong soBienDong;
    private final NhatKyKiemToanService nhatKy;
    private final Clock clock;

    NhanKhauService(DbGateway db, SoBienDong soBienDong, NhatKyKiemToanService nhatKy, Clock clock) {
        this.db = db;
        this.soBienDong = soBienDong;
        this.nhatKy = nhatKy;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<NhanKhau> dangO(Long hoId) {
        return db.hoi(new HoSoNhanKhauCuaHo(hoId, TrangThaiCuTru.DANG_O));
    }

    @YeuCauQuyen(ghi = {Ho.class, NhanKhau.class, BienDong.class})
    @TheoLuat(LuatNhanKhau.ThemNguoi.class)
    @Validated(NhanKhauForm.ThemMoi.class)
    @DieuTietTheo(Ho.class)
    public NhanKhau them(Long hoId, @Valid NhanKhauForm f, String nguoiGhi) {
        Ho ho = db.lay(giuHo(hoId, f)).mot(Ho.class, hoId);
        NhanKhau nhanKhau = db.them(moi(f, ho));
        nhanLamChuHo(ho, nhanKhau);
        soBienDong.ghi(nhanKhau, LoaiBienDong.THEM_MOI, LocalDate.now(clock), null, nguoiGhi);
        return nhanKhau;
    }

    /** Sửa hồ sơ nhập sai. Người đứng chủ hộ đổi tên thì tên trên hộ đổi theo, nên lấy cả hộ để sửa. */
    @YeuCauQuyen(ghi = {Ho.class, NhanKhau.class})
    @TheoLuat(LuatNhanKhau.SuaNguoi.class)
    @DieuTietTheo(Ho.class)
    public NhanKhau sua(Long hoId, Long nhanKhauId, @Valid NhanKhauForm f) {
        DaLay d = db.lay(canSua(Ho.class, hoId), canSua(NhanKhau.class, nhanKhauId).phienBan(f.getPhienBan()));
        Ho ho = d.mot(Ho.class, hoId);
        NhanKhau nhanKhau = d.mot(NhanKhau.class, nhanKhauId);
        boolean laChuHo = nhanKhauId.equals(ho.getChuHoId());
        List<String> truongDaDoi = nhanKhau.capNhat(f.getHoTen(), NgayThang.doc(f.getNgaySinh()), f.getGioiTinh(), f.getSoCccd(),
                laChuHo ? NhanKhau.CHU_HO : f.getQuanHeChuHo());
        if (laChuHo) ho.doiChuHo(nhanKhau);
        else nhanLamChuHo(ho, nhanKhau);
        if (truongDaDoi.isEmpty()) return nhanKhau;
        nhatKy.ghi("SUA_NHAN_KHAU", nhanKhau.getMaNhanKhau(), "Sửa " + String.join(", ", truongDaDoi));
        return nhanKhau;
    }

    /**
     * Người chưa có trong hệ thống thì tạo mới; người đã chuyển đi khỏi một hộ khác (cùng mã nhân khẩu)
     * thì chuyển sang hộ này. Người đang ở một hộ phải ghi chuyển đi trước.
     */
    @YeuCauQuyen(ghi = {Ho.class, NhanKhau.class, BienDong.class})
    @TheoLuat(LuatNhanKhau.ChuyenDen.class)
    @Validated(NhanKhauForm.ChuyenDen.class)
    @DieuTietTheo(Ho.class)
    public NhanKhau chuyenDen(Long hoId, @Valid NhanKhauForm f, String nguoiGhi) {
        DaLay d = db.lay(giuHo(hoId, f), canSua(NhanKhau.class, new NhanKhauTheoMa(f.getMaNhanKhau())));
        Ho ho = d.mot(Ho.class, hoId);
        LocalDate ngay = NgayThang.doc(f.getNgayChuyenDen());
        NhanKhau nhanKhau;
        if (d.het(NhanKhau.class).isEmpty()) {
            nhanKhau = db.them(moi(f, ho));
        } else {
            nhanKhau = d.het(NhanKhau.class).getFirst();
            nhanKhau.chuyenDen(ho, f.getQuanHeChuHo());
        }
        nhanLamChuHo(ho, nhanKhau);
        soBienDong.ghi(nhanKhau, LoaiBienDong.CHUYEN_DEN, ngay, f.getNoiChuyenTu(), nguoiGhi);
        return nhanKhau;
    }

    @YeuCauQuyen(ghi = {Ho.class, NhanKhau.class, BienDong.class, TamTruTamVang.class})
    @TheoLuat(LuatNhanKhau.ChuyenDi.class)
    @DieuTietTheo(Ho.class)
    public NhanKhau chuyenDi(Long hoId, Long nhanKhauId, @Valid ChuyenDiForm f, String nguoiGhi) {
        // Người thường đi thì chỉ dựa vào hộ; chủ hộ đi thì hộ cũng bị sửa, phải nói ngay từ đầu.
        boolean laChuHo = db.hoi(new LaChuHo(hoId, nhanKhauId));
        DaLay d = db.lay(laChuHo ? canSua(Ho.class, hoId) : canDua(Ho.class, hoId), canSua(NhanKhau.class, nhanKhauId));
        Ho ho = d.mot(Ho.class, hoId);
        NhanKhau nhanKhau = d.mot(NhanKhau.class, nhanKhauId);
        LocalDate ngay = NgayThang.doc(f.getNgayChuyenDi());
        if (nhanKhauId.equals(ho.getChuHoId())) ho.boChuHo();
        nhanKhau.chuyenDi();
        soBienDong.ghi(nhanKhau, LoaiBienDong.CHUYEN_DI, ngay, f.getNoiChuyenDen(), nguoiGhi);
        db.chay(new NgungTamTru(List.of(nhanKhauId), hoId, ngay));
        return nhanKhau;
    }

    /** Người khai "Chủ hộ" có thể làm hộ đổi theo, phải nói ngay từ đầu. */
    private static CanDong<Ho> giuHo(Long hoId, NhanKhauForm f) {
        return NhanKhau.laChuHo(f.getQuanHeChuHo()) ? canSua(Ho.class, hoId) : canDua(Ho.class, hoId);
    }

    /** Hộ chưa có chủ hộ mà có người khai "Chủ hộ" thì đó là chủ hộ. Hộ đã có chủ hộ thì luật đã chặn trước đó. */
    private void nhanLamChuHo(Ho ho, NhanKhau nhanKhau) {
        if (ho.getChuHoId() != null || !NhanKhau.laChuHo(nhanKhau.getQuanHeChuHo())) return;
        String cu = ho.getNguoiDaiDien();
        nhanKhau.datQuanHeChuHo(NhanKhau.CHU_HO);
        ho.doiChuHo(nhanKhau);
        nhatKy.ghi("DOI_CHU_HO", ho.getMaHo(), "Đổi chủ hộ: " + cu + " -> " + nhanKhau.getHoTen() + " (" + nhanKhau.getMaNhanKhau() + ")");
    }

    private static NhanKhau moi(NhanKhauForm f, Ho ho) {
        return new NhanKhau(f.getMaNhanKhau(), f.getHoTen(), NgayThang.doc(f.getNgaySinh()), f.getGioiTinh(),
                f.getSoCccd(), f.getQuanHeChuHo(), ho);
    }
}
