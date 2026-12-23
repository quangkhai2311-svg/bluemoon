package vn.edu.hust.bluemoon.cudan.service;

import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canDua;
import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canSua;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DaLay;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DieuTietTheo;
import vn.edu.hust.bluemoon.cauhinh.db.TheoLuat;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.cudan.dto.DoiChuHoForm;
import vn.edu.hust.bluemoon.cudan.dto.DongHoForm;
import vn.edu.hust.bluemoon.cudan.dto.QuanHeForm;
import vn.edu.hust.bluemoon.cudan.dto.TachHoForm;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiBienDong;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.DungTamTru;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.NhanKhauCuaHo;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;

/**
 * Biến động cấp hộ: đổi chủ hộ, tách hộ, đóng hộ.
 * Thao tác nào cũng lấy hộ cùng mọi người đang ở để sửa. Giữ hộ thì không ai thêm bớt người hay lập kỳ thu xen vào được;
 * giữ từng người thì chờ được các lần ghi tạm trú đang dở, vì thao tác đó chỉ lấy nhân khẩu.
 */
@Service
@Transactional
public class BienDongHoService {

    private final DbGateway db;
    private final SoBienDong soBienDong;
    private final NhatKyKiemToanService nhatKyService;

    BienDongHoService(DbGateway db, SoBienDong soBienDong, NhatKyKiemToanService nhatKyService) {
        this.db = db;
        this.soBienDong = soBienDong;
        this.nhatKyService = nhatKyService;
    }

    @YeuCauQuyen(ghi = {Ho.class, NhanKhau.class})
    @TheoLuat(LuatCuDan.DoiChuHo.class)
    @DieuTietTheo(Ho.class)
    public Ho doiChuHo(Long hoId, @Valid DoiChuHoForm f) {
        DaLay d = db.lay(canSua(Ho.class, hoId).phienBan(f.getPhienBan()), canSua(NhanKhau.class, NhanKhauCuaHo.dangO(hoId)));
        Ho ho = d.mot(Ho.class, hoId);
        List<NhanKhau> dangO = d.het(NhanKhau.class);
        String cu = ho.getNguoiDaiDien();
        Map<Long, String> quanHe = QuanHeForm.theoNguoi(f.getThanhVien());
        dangO.forEach(n -> n.datQuanHeChuHo(quanHe.get(n.getId())));
        NhanKhau moi = d.mot(NhanKhau.class, f.getNhanKhauId());
        moi.datQuanHeChuHo(NhanKhau.CHU_HO);
        ho.doiChuHo(moi);
        nhatKyService.ghi("DOI_CHU_HO", ho.getMaHo(),
                "Đổi chủ hộ: " + cu + " -> " + moi.getHoTen() + " (" + moi.getMaNhanKhau() + ")");
        return ho;
    }

    /** Hộ mới ở căn hộ khác vì phí tính theo căn. */
    @YeuCauQuyen(ghi = {Ho.class, NhanKhau.class, BienDong.class, TamTruTamVang.class})
    @TheoLuat(LuatCuDan.TachHo.class)
    @DieuTietTheo(Ho.class)
    public Ho tachHo(Long hoId, @Valid TachHoForm f, String nguoiGhi) {
        DaLay d = db.lay(canDua(CanHo.class, f.getCanHoId()), canSua(Ho.class, hoId).phienBan(f.getPhienBan()),
                canSua(NhanKhau.class, NhanKhauCuaHo.dangO(hoId)));
        Ho cu = d.mot(Ho.class, hoId);
        LocalDate ngay = NgayThang.doc(f.getNgayTach());
        Map<Long, String> quanHe = QuanHeForm.theoNguoi(f.getThanhVien());
        NhanKhau chuHoMoi = d.mot(NhanKhau.class, f.getChuHoId());
        quanHe.put(chuHoMoi.getId(), NhanKhau.CHU_HO);
        Ho moi = db.them(new Ho(f.getMaHo(), d.mot(CanHo.class, f.getCanHoId()), chuHoMoi.getHoTen(), f.getSoDienThoai(), ngay));
        for (NhanKhau n : d.het(NhanKhau.class)) {
            if (quanHe.containsKey(n.getId())) {
                soBienDong.chuyenHo(n, moi, quanHe.get(n.getId()), ngay,
                        "Tách sang hộ " + moi.getMaHo(), "Tách từ hộ " + cu.getMaHo(), nguoiGhi);
            }
        }
        moi.doiChuHo(chuHoMoi);
        nhatKyService.ghi("TACH_HO", cu.getMaHo(), "Tách " + quanHe.size() + " người sang hộ " + moi.getMaHo()
                + ", chủ hộ " + chuHoMoi.getHoTen());
        db.chay(new DungTamTru(quanHe.keySet(), hoId, ngay));
        return moi;
    }

    /** Giữ lại hộ và lịch sử để tra cứu, trả căn hộ cho hộ sau. Còn nợ thì chưa cho đóng. */
    @YeuCauQuyen(ghi = {Ho.class, NhanKhau.class, BienDong.class, TamTruTamVang.class})
    @TheoLuat(LuatCuDan.DongHo.class)
    @DieuTietTheo(Ho.class)
    public Ho dongHo(Long hoId, @Valid DongHoForm f, String nguoiGhi) {
        DaLay d = db.lay(canSua(Ho.class, hoId).phienBan(f.getPhienBan()), canSua(NhanKhau.class, NhanKhauCuaHo.dangO(hoId)));
        Ho ho = d.mot(Ho.class, hoId);
        List<NhanKhau> conO = d.het(NhanKhau.class);
        LocalDate ngay = NgayThang.doc(f.getNgayDong());
        for (NhanKhau n : conO) {
            n.chuyenDi();
            soBienDong.ghi(n, ho, LoaiBienDong.CHUYEN_DI, ngay, f.getNoiChuyenDen(), nguoiGhi);
        }
        ho.dong(ngay);
        nhatKyService.ghi("DONG_HO", ho.getMaHo(), "Đóng hộ từ " + ngay.format(NgayThang.HIEN_THI)
                + ", " + conO.size() + " người chuyển đi, trả căn " + ho.getCanHo().getMaCanHo());
        db.chay(new DungTamTru(conO.stream().map(NhanKhau::getId).toList(), hoId, ngay));
        return ho;
    }
}
