package vn.edu.hust.bluemoon.taikhoan.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.taikhoan.dto.NhatKyDto;
import vn.edu.hust.bluemoon.taikhoan.entity.NhatKyKiemToan;
import vn.edu.hust.bluemoon.taikhoan.repo.NhatKyKiemToanBatchRepository;
import vn.edu.hust.bluemoon.taikhoan.repo.NhatKyKiemToanRepository;

/**
 * Nhật ký kiểm toán bất biến (append-only):
 * - Ghi trong cùng transaction nghiệp vụ (ACID: rollback cùng nghiệp vụ, không có UPDATE/DELETE).
 * - Đọc qua DbGateway + @YeuCauQuyen(doc = NhatKyKiemToan.class) (chỉ quản trị viên *:rwe được xem).
 */
@Service
@Transactional
public class NhatKyKiemToanService {

    private final NhatKyKiemToanRepository repo;
    private final NhatKyKiemToanBatchRepository batchRepo;
    private final DbGateway db;
    private final Clock clock;

    public NhatKyKiemToanService(NhatKyKiemToanRepository repo, NhatKyKiemToanBatchRepository batchRepo,
                                 DbGateway db, Clock clock) {
        this.repo = repo;
        this.batchRepo = batchRepo;
        this.db = db;
        this.clock = clock;
    }

    public void ghi(String hanhDong, String doiTuong, String chiTiet) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String nguoi = (auth != null && auth.isAuthenticated() && auth.getName() != null) ? auth.getName() : "system";
        String ct = chiTiet != null && chiTiet.length() > 255 ? chiTiet.substring(0, 255) : chiTiet;
        batchRepo.them(LocalDateTime.now(clock), nguoi, hanhDong, doiTuong, ct);
    }

    @Transactional(readOnly = true)
    @YeuCauQuyen(doc = NhatKyKiemToan.class)
    public List<NhatKyDto> dsDto(Pageable pageable) {
        return db.doc(NhatKyKiemToan.class, () -> repo.dsDto(pageable));
    }
}
