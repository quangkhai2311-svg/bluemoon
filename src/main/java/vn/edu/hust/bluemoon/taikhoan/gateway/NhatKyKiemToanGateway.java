package vn.edu.hust.bluemoon.taikhoan.gateway;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.taikhoan.dto.NhatKyDto;
import vn.edu.hust.bluemoon.taikhoan.entity.NhatKyKiemToan;
import vn.edu.hust.bluemoon.taikhoan.repo.NhatKyKiemToanRepository;

@Component
public class NhatKyKiemToanGateway {
    private final DbGateway db;
    private final NhatKyKiemToanRepository repo;

    public NhatKyKiemToanGateway(DbGateway db, NhatKyKiemToanRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public List<NhatKyDto> dsDto(Pageable pageable) {
        return db.doc(NhatKyKiemToan.class, () -> repo.dsDto(pageable));
    }
}
