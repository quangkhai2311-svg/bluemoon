package vn.edu.hust.bluemoon.taikhoan.service;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen;
import vn.edu.hust.bluemoon.cauhinh.baomat.QuyenChuoi;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DocHeThong;
import vn.edu.hust.bluemoon.chung.rangbuoc.TaoMoi;
import vn.edu.hust.bluemoon.taikhoan.dto.VaiTroRequest;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.MoiVaiTro;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.VaiTroTheoMa;

/** Quản lý vai trò RBAC động lưu trong CSDL (thêm mới, sửa chuỗi quyền r/w/e). */
@Service
@Transactional
public class VaiTroService {

    private final DbGateway db;
    private final NhatKyKiemToanService nhatKy;
    private final BoKiemTraQuyen quyen;

    VaiTroService(DbGateway db, NhatKyKiemToanService nhatKy, BoKiemTraQuyen quyen) {
        this.db = db;
        this.nhatKy = nhatKy;
        this.quyen = quyen;
    }

    @Transactional(readOnly = true)
    public List<VaiTroEntity> danhSach() {
        return db.hoi(new MoiVaiTro());
    }

    /**
     * Để so quyền trước khi động tới tài khoản của người khác; người quản lý tài khoản không nhất thiết được xem bảng vai trò.
     * Không thấy vai trò thì coi như toàn quyền để bị chặn.
     */
    @DocHeThong
    @Transactional(readOnly = true)
    String quyenCua(String maVaiTro) {
        return db.hoiHeThong(new VaiTroTheoMa(maVaiTro)).map(VaiTroEntity::getQuyenChuoi).orElse(QuyenChuoi.TOAN_QUYEN);
    }

    @YeuCauQuyen(ghi = VaiTroEntity.class)
    @Validated(TaoMoi.class)
    public VaiTroEntity tao(@Valid VaiTroRequest f) {
        String quyenChuan = QuyenChuoi.chuanHoaVaKiemTra(f.quyenChuoi());
        if (!quyen.baoTrum(quyenChuan)) {
            throw new AccessDeniedException("Không thể tạo vai trò với quyền vượt quá quyền hạn hiện tại");
        }
        VaiTroEntity moi = db.them(new VaiTroEntity(f.maVaiTro(), f.tenVaiTro(), quyenChuan, false));
        nhatKy.ghi("TAO_VAI_TRO", moi.getMaVaiTro(), moi.getQuyenChuoi());
        return moi;
    }

    @YeuCauQuyen(ghi = VaiTroEntity.class)
    public VaiTroEntity capNhat(Long id, @Valid VaiTroRequest f) {
        VaiTroEntity vaiTro = db.layDeSua(VaiTroEntity.class, id, f.phienBan());
        String quyenChuan = QuyenChuoi.chuanHoaVaKiemTra(f.quyenChuoi());
        if (!quyen.baoTrum(vaiTro.getQuyenChuoi()) || !quyen.baoTrum(quyenChuan)) {
            throw new AccessDeniedException("Không thể sửa vai trò vượt quá quyền hạn hiện tại");
        }
        vaiTro.capNhat(f.tenVaiTro(), quyenChuan);
        nhatKy.ghi("SUA_VAI_TRO", vaiTro.getMaVaiTro(), vaiTro.getQuyenChuoi());
        return vaiTro;
    }
}
