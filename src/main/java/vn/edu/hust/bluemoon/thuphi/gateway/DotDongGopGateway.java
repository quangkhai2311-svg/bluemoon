package vn.edu.hust.bluemoon.thuphi.gateway;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.repo.DotDongGopRepository;

@Component
public class DotDongGopGateway {
    private final DbGateway db;
    private final DotDongGopRepository repo;

    public DotDongGopGateway(DbGateway db, DotDongGopRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public List<DotDongGop> dangMo(LocalDate ngay) {
        return db.doc(DotDongGop.class, () -> repo.dangMo(ngay));
    }

    public Optional<DotDongGop> findById(Long id) {
        return db.doc(DotDongGop.class, () -> repo.findById(id));
    }

    public List<DotDongGop> findByKhoanThuIdOrderByNgayBatDauDescIdDesc(Long khoanThuId) {
        return db.doc(DotDongGop.class, () -> repo.findByKhoanThuIdOrderByNgayBatDauDescIdDesc(khoanThuId));
    }

    public DotDongGop save(DotDongGop dong) {
        return db.ghi(DotDongGop.class, () -> repo.save(dong));
    }
}
