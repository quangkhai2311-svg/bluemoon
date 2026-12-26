package vn.edu.hust.bluemoon.cudan.service;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DieuTietTheo;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.rangbuoc.TaoMoi;
import vn.edu.hust.bluemoon.cudan.dto.CanHoDto;
import vn.edu.hust.bluemoon.cudan.dto.CanHoForm;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.CanHoTrong;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.DanhSachCanHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.MoiCanHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.ThongTinCanHo;

/** US-001: danh mục căn hộ kèm diện tích. */
@Service
@Transactional
public class CanHoService {

    private final DbGateway db;

    public CanHoService(DbGateway db) {
        this.db = db;
    }

    @Transactional(readOnly = true)
    public List<CanHoDto> dsDto(Pageable pageable) {
        return db.hoi(new DanhSachCanHo(pageable));
    }

    @Transactional(readOnly = true)
    public List<CanHoDto> dsTrongDto(String tuKhoa, Pageable pageable) {
        return db.hoi(new CanHoTrong(tuKhoa, pageable));
    }

    @Transactional(readOnly = true)
    public CanHoDto layDto(Long id) {
        return db.hoi(new ThongTinCanHo(id)).orElseThrow(() -> new KhongTimThayException("Không tìm thấy căn hộ"));
    }

    @Transactional(readOnly = true)
    public List<CanHo> danhSach() {
        return db.hoi(new MoiCanHo());
    }

    @Transactional(readOnly = true)
    public CanHo lay(Long id) {
        return db.tim(CanHo.class, id);
    }

    @YeuCauQuyen(ghi = CanHo.class)
    @Validated(TaoMoi.class)
    public CanHo tao(@Valid CanHoForm f) {
        return db.them(new CanHo(f.getMaCanHo(), f.getTang(), f.getDienTich(), f.getGhiChu()));
    }

    /**
     * Mã căn hộ không sửa được vì hộ và các kỳ thu tham chiếu tới. Diện tích mới chỉ áp dụng cho các kỳ thu
     * lập sau: khi lập kỳ (Sprint 2, US-009) hệ thống chụp lại diện tích tại thời điểm đó.
     */
    @YeuCauQuyen(ghi = CanHo.class)
    @DieuTietTheo(CanHo.class)
    public CanHo capNhat(Long id, @Valid CanHoForm f) {
        CanHo c = db.layDeSua(CanHo.class, id, f.getPhienBan());
        c.capNhat(f.getTang(), f.getDienTich(), f.getGhiChu());
        return c;
    }
}
