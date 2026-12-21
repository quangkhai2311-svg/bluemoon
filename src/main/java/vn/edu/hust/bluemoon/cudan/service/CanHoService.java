package vn.edu.hust.bluemoon.cudan.service;


import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.CanHoDto;
import vn.edu.hust.bluemoon.cudan.dto.CanHoForm;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.repo.CanHoRepository;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;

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
    public List<CanHoDto> dsDto(Pageable pageable) {
        return db.doc(CanHo.class, () -> canHoRepo.dsDto(pageable));
    }

    @Transactional(readOnly = true)
    public CanHoDto layDto(Long id) {
        return db.doc(CanHo.class, () -> canHoRepo.layDto(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy căn hộ"));
    }

    @Transactional(readOnly = true)
    public List<CanHo> danhSach() {
        return db.doc(CanHo.class, canHoRepo::findAllByOrderByMaCanHoAsc);
    }

    @Transactional(readOnly = true)
    public CanHo lay(Long id) {
        return db.doc(CanHo.class, () -> canHoRepo.findById(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy căn hộ"));
    }

    @YeuCauQuyen(ghi = CanHo.class)
    public CanHo tao(CanHoForm f) {
        String ma = KiemTra.chuanHoa(f.getMaCanHo());
        KiemTra kt = KiemTra.tu(f, KiemTra.TaoMoi.class);
        if (!kt.coLoi("maCanHo")) kt.neu(db.doc(CanHo.class, () -> canHoRepo.existsByMaCanHoIgnoreCase(ma)), "maCanHo", "Mã căn hộ đã tồn tại");
        kt.nemNeuCoLoi();
        return db.ghi(CanHo.class, () -> canHoRepo.save(new CanHo(ma.toUpperCase(), f.getTang(), f.getDienTich(), KiemTra.chuanHoa(f.getGhiChu()))));
    }

    /**
     * Mã căn hộ không sửa được vì hộ và các kỳ thu tham chiếu tới. Diện tích mới chỉ áp dụng cho các kỳ thu
     * lập sau: khi lập kỳ (Sprint 2, US-009) hệ thống chụp lại diện tích tại thời điểm đó.
     */
    @YeuCauQuyen(ghi = CanHo.class)
    public CanHo capNhat(Long id, CanHoForm f) {
        CanHo c = db.ghi(CanHo.class, () -> canHoRepo.khoaDeGhi(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy căn hộ"));
        if (f.getPhienBan() != null && !Objects.equals(c.getPhienBan(), f.getPhienBan())) {
            throw new NghiepVuException("chung", "Dữ liệu căn hộ đã được người khác cập nhật, hãy tải lại trang trước khi lưu");
        }
        KiemTra.tu(f).nemNeuCoLoi();
        c.capNhat(f.getTang(), f.getDienTich(), KiemTra.chuanHoa(f.getGhiChu()));
        return c;
    }
}
