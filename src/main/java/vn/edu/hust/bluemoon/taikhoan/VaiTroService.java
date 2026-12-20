package vn.edu.hust.bluemoon.taikhoan;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.QuyenChuoi;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;

/** Quản lý vai trò RBAC động lưu trong CSDL (thêm mới, sửa chuỗi quyền r/w/e). */
@Service
@Transactional
public class VaiTroService {

    private final VaiTroRepository vaiTroRepo;
    private final DbGateway db;

    public VaiTroService(VaiTroRepository vaiTroRepo, DbGateway db) {
        this.vaiTroRepo = vaiTroRepo;
        this.db = db;
    }

    @Transactional(readOnly = true)
    public List<VaiTroEntity> danhSach() {
        return db.doc(BangDb.VAI_TRO, vaiTroRepo::findByOrderByMaVaiTroAsc);
    }

    @PreAuthorize("@quyen.choPhep('vai_tro:w')")
    public VaiTroEntity tao(String maVaiTro, String tenVaiTro, String quyenChuoi) {
        String ma = KiemTra.chuanHoa(maVaiTro);
        String ten = KiemTra.chuanHoa(tenVaiTro);
        KiemTra kt = new KiemTra()
                .batBuoc("maVaiTro", ma, "mã vai trò")
                .batBuoc("tenVaiTro", ten, "tên vai trò");
        if (!kt.coLoi("maVaiTro")) {
            kt.neu(!ma.matches("[A-Za-z0-9_]{2,40}"), "maVaiTro", "Mã vai trò 2–40 ký tự (chữ không dấu, số, _)")
              .neu(db.doc(BangDb.VAI_TRO, () -> vaiTroRepo.existsByMaVaiTroIgnoreCase(ma)), "maVaiTro", "Mã vai trò đã tồn tại");
        }
        kt.nemNeuCoLoi();
        String quyenChuan = QuyenChuoi.chuanHoaVaKiemTra(quyenChuoi);
        return db.ghi(BangDb.VAI_TRO, () -> vaiTroRepo.save(new VaiTroEntity(ma.toUpperCase(), ten, quyenChuan, false)));
    }

    @PreAuthorize("@quyen.choPhep('vai_tro:w')")
    public VaiTroEntity capNhat(Long id, String tenVaiTro, String quyenChuoi) {
        VaiTroEntity vt = db.ghi(BangDb.VAI_TRO, () -> vaiTroRepo.khoaDeGhi(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy vai trò"));
        String ten = KiemTra.chuanHoa(tenVaiTro);
        new KiemTra().batBuoc("tenVaiTro", ten, "tên vai trò").nemNeuCoLoi();
        String quyenChuan = QuyenChuoi.chuanHoaVaKiemTra(quyenChuoi);
        if (VaiTro.QUAN_TRI.name().equalsIgnoreCase(vt.getMaVaiTro()) && !QuyenChuoi.TOAN_QUYEN.equals(quyenChuan)) {
            throw new vn.edu.hust.bluemoon.chung.NghiepVuException("quyenChuoi",
                    "Vai trò quản trị tối cao (QUAN_TRI) luôn giữ toàn quyền *:rwe");
        }
        vt.capNhat(ten, quyenChuan);
        return vt;
    }
}
