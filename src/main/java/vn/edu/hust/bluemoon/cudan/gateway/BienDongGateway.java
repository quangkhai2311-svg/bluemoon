package vn.edu.hust.bluemoon.cudan.gateway;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.repo.BienDongRepository;

@Component
public class BienDongGateway {
    private final DbGateway db;
    private final BienDongRepository repo;

    public BienDongGateway(DbGateway db, BienDongRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public List<BienDong> findByHoIdOrderByNgayHieuLucDescIdDesc(Long hoId) {
        return db.doc(BienDong.class, () -> repo.findByHoIdOrderByNgayHieuLucDescIdDesc(hoId));
    }

    public Optional<BienDong> findFirstByNhanKhauIdOrderByNgayHieuLucDescIdDesc(Long nhanKhauId) {
        return db.doc(BienDong.class, () -> repo.findFirstByNhanKhauIdOrderByNgayHieuLucDescIdDesc(nhanKhauId));
    }

    public BienDong save(BienDong dong) {
        return db.ghi(BienDong.class, () -> repo.save(dong));
    }
}
