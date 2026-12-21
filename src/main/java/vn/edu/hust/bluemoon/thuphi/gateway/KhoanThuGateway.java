package vn.edu.hust.bluemoon.thuphi.gateway;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanThuRepository;

@Component
public class KhoanThuGateway {
    private final DbGateway db;
    private final KhoanThuRepository repo;

    public KhoanThuGateway(DbGateway db, KhoanThuRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public boolean existsByMaKhoanThuIgnoreCase(String maKhoanThu) {
        return db.doc(KhoanThu.class, () -> repo.existsByMaKhoanThuIgnoreCase(maKhoanThu));
    }

    public List<KhoanThu> findAllByOrderByLoaiAscMaKhoanThuAsc() {
        return db.doc(KhoanThu.class, () -> repo.findAllByOrderByLoaiAscMaKhoanThuAsc());
    }

    public Optional<KhoanThu> findById(Long id) {
        return db.doc(KhoanThu.class, () -> repo.findById(id));
    }

    public KhoanThu save(KhoanThu dong) {
        return db.ghi(KhoanThu.class, () -> repo.save(dong));
    }
}
