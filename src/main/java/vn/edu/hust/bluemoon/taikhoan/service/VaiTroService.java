package vn.edu.hust.bluemoon.taikhoan.service;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import vn.edu.hust.bluemoon.cauhinh.baomat.QuyenChuoi;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.rangbuoc.TaoMoi;
import vn.edu.hust.bluemoon.taikhoan.dto.VaiTroRequest;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.MoiVaiTro;

/** Quản lý vai trò RBAC động lưu trong CSDL (thêm mới, sửa chuỗi quyền r/w/e). */
@Service
@Transactional
public class VaiTroService {

    private final DbGateway db;
    private final NhatKyKiemToanService nhatKy;

    VaiTroService(DbGateway db, NhatKyKiemToanService nhatKy) {
        this.db = db;
        this.nhatKy = nhatKy;
    }

    @Transactional(readOnly = true)
    public List<VaiTroEntity> danhSach() {
        return db.hoi(new MoiVaiTro());
    }

    @YeuCauQuyen(ghi = VaiTroEntity.class)
    @Validated(TaoMoi.class)
    public VaiTroEntity tao(@Valid VaiTroRequest f) {
        VaiTroEntity moi = db.them(new VaiTroEntity(f.maVaiTro(), f.tenVaiTro(), QuyenChuoi.chuanHoaVaKiemTra(f.quyenChuoi()), false));
        nhatKy.ghi("TAO_VAI_TRO", moi.getMaVaiTro(), moi.getQuyenChuoi());
        return moi;
    }

    @YeuCauQuyen(ghi = VaiTroEntity.class)
    public VaiTroEntity capNhat(Long id, @Valid VaiTroRequest f) {
        VaiTroEntity vt = db.layDeSua(VaiTroEntity.class, id, f.phienBan());
        vt.capNhat(f.tenVaiTro(), QuyenChuoi.chuanHoaVaKiemTra(f.quyenChuoi()));
        nhatKy.ghi("SUA_VAI_TRO", vt.getMaVaiTro(), vt.getQuyenChuoi());
        return vt;
    }
}
