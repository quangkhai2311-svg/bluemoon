package vn.edu.hust.bluemoon.cudan.service;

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
import vn.edu.hust.bluemoon.cauhinh.db.TheoLuat;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.cudan.dto.NhapHoForm;
import vn.edu.hust.bluemoon.cudan.dto.QuanHeForm;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.DungTamTru;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.NhanKhauCuaHo;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;

/** Nhập hộ A vào hộ B: mọi người đang ở A chuyển sang B, rồi A đóng lại. */
@Service
@Transactional
public class NhapHoService {

    private final DbGateway db;
    private final SoBienDong soBienDong;
    private final NhatKyKiemToanService nhatKyService;

    NhapHoService(DbGateway db, SoBienDong soBienDong, NhatKyKiemToanService nhatKyService) {
        this.db = db;
        this.soBienDong = soBienDong;
        this.nhatKyService = nhatKyService;
    }

    /** Trả về hộ B. */
    @YeuCauQuyen(ghi = {Ho.class, NhanKhau.class, BienDong.class, TamTruTamVang.class})
    @TheoLuat(LuatCuDan.NhapHo.class)
    public Ho nhap(Long hoId, @Valid NhapHoForm f, String nguoiGhi) {
        DaLay d = db.lay(canSua(Ho.class, hoId).phienBan(f.getPhienBan()), canSua(Ho.class, f.getHoDichId()),
                canSua(NhanKhau.class, NhanKhauCuaHo.dangO(hoId)));
        Ho cu = d.mot(Ho.class, hoId);
        Ho moi = d.mot(Ho.class, f.getHoDichId());
        List<NhanKhau> nguoi = d.het(NhanKhau.class);
        LocalDate ngay = NgayThang.doc(f.getNgayNhap());
        Map<Long, String> quanHe = QuanHeForm.theoNguoi(f.getThanhVien());
        for (NhanKhau n : nguoi) {
            soBienDong.chuyenHo(n, moi, quanHe.get(n.getId()), ngay, "Hộ " + moi.getMaHo(), "Hộ " + cu.getMaHo(), nguoiGhi);
        }
        cu.dong(ngay);
        nhatKyService.ghi("NHAP_HO", cu.getMaHo(), "Nhập vào hộ " + moi.getMaHo() + ", " + nguoi.size()
                + " người, từ ngày " + ngay.format(NgayThang.HIEN_THI));
        db.chay(new DungTamTru(quanHe.keySet(), hoId, ngay));
        return moi;
    }
}
