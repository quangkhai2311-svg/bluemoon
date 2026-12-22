package vn.edu.hust.bluemoon.taikhoan.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.db.BangGhiBoSung;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.taikhoan.dto.NhatKyDto;
import vn.edu.hust.bluemoon.taikhoan.entity.NhatKyKiemToan;
import vn.edu.hust.bluemoon.taikhoan.gateway.NhatKyKiemToanGateway;

/**
 * Nhật ký kiểm toán bất biến (append-only):
 * - Ghi trong cùng transaction nghiệp vụ (ACID: rollback cùng nghiệp vụ, không có UPDATE/DELETE).
 * - Đọc qua DbGateway + @YeuCauQuyen(doc = NhatKyKiemToan.class) (chỉ quản trị viên *:rwe được xem).
 */
@Service
@Transactional
public class NhatKyKiemToanService {

    private final NhatKyKiemToanGateway nhatKyKiemToanGateway;
    private final DbGateway db;
    private final Clock clock;

    public NhatKyKiemToanService(NhatKyKiemToanGateway nhatKyKiemToanGateway, DbGateway db, Clock clock) {
        this.nhatKyKiemToanGateway = nhatKyKiemToanGateway;
        this.db = db;
        this.clock = clock;
    }

    @BangGhiBoSung(NhatKyKiemToan.class)
    public void ghi(String hanhDong, String doiTuong, String chiTiet) {
        db.ghiNhatKy(LocalDateTime.now(clock), hanhDong, doiTuong, chiTiet);
    }

    @Transactional(readOnly = true)
    @YeuCauQuyen(doc = NhatKyKiemToan.class)
    public List<NhatKyDto> dsDto(Pageable pageable) {
        return nhatKyKiemToanGateway.dsDto(pageable);
    }
}
