package vn.edu.hust.bluemoon.cudan;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NghiepVuException;

/** US-001: danh mục căn hộ kèm diện tích. */
@Service
@Transactional
public class CanHoService {

    private final CanHoRepository canHoRepo;
    private final DbGateway db;

    public CanHoService(CanHoRepository canHoRepo, DbGateway db) {
        this.canHoRepo = canHoRepo;
        this.db = db;
    }

    @Transactional(readOnly = true)
    public List<CanHo> danhSach() {
        return db.doc(BangDb.CAN_HO, canHoRepo::findAllByOrderByMaCanHoAsc);
    }

    @Transactional(readOnly = true)
    public CanHo lay(Long id) {
        return db.doc(BangDb.CAN_HO, () -> canHoRepo.findById(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy căn hộ"));
    }

    @PreAuthorize("@quyen.choPhep('can_ho:w')")
    public CanHo tao(CanHoForm f) {
        String ma = KiemTra.chuanHoa(f.getMaCanHo());
        KiemTra kt = new KiemTra().batBuoc("maCanHo", ma, "mã căn hộ");
        if (!kt.coLoi("maCanHo")) kt.neu(db.doc(BangDb.CAN_HO, () -> canHoRepo.existsByMaCanHoIgnoreCase(ma)), "maCanHo", "Mã căn hộ đã tồn tại");
        kiemTraDienTich(kt, f.getDienTich());
        kt.nemNeuCoLoi();
        return db.ghi(BangDb.CAN_HO, () -> canHoRepo.save(new CanHo(ma.toUpperCase(), f.getTang(), f.getDienTich(), KiemTra.chuanHoa(f.getGhiChu()))));
    }

    /**
     * Mã căn hộ không sửa được vì hộ và các kỳ thu tham chiếu tới. Diện tích mới chỉ áp dụng cho các kỳ thu
     * lập sau: khi lập kỳ (Sprint 2, US-009) hệ thống chụp lại diện tích tại thời điểm đó.
     */
    @PreAuthorize("@quyen.choPhep('can_ho:w')")
    public CanHo capNhat(Long id, CanHoForm f) {
        CanHo c = db.ghi(BangDb.CAN_HO, () -> canHoRepo.khoaDeGhi(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy căn hộ"));
        if (f.getPhienBan() != null && !Objects.equals(c.getPhienBan(), f.getPhienBan())) {
            throw new NghiepVuException("chung", "Dữ liệu căn hộ đã được người khác cập nhật, hãy tải lại trang trước khi lưu");
        }
        KiemTra kt = new KiemTra();
        kiemTraDienTich(kt, f.getDienTich());
        kt.nemNeuCoLoi();
        c.capNhat(f.getTang(), f.getDienTich(), KiemTra.chuanHoa(f.getGhiChu()));
        return c;
    }

    private static void kiemTraDienTich(KiemTra kt, BigDecimal dienTich) {
        kt.batBuoc("dienTich", dienTich, "diện tích")
          .neu(dienTich != null && dienTich.signum() <= 0, "dienTich", "Diện tích phải lớn hơn 0");
    }
}
