package vn.edu.hust.bluemoon.taikhoan.gateway;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;
import vn.edu.hust.bluemoon.taikhoan.repo.VaiTroRepository;

@Component
public class VaiTroGateway {
    private final DbGateway db;
    private final VaiTroRepository repo;

    public VaiTroGateway(DbGateway db, VaiTroRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public boolean existsByMaVaiTroIgnoreCase(String maVaiTro) {
        return db.doc(VaiTroEntity.class, () -> repo.existsByMaVaiTroIgnoreCase(maVaiTro));
    }

    public Optional<VaiTroEntity> findByMaVaiTroIgnoreCase(String maVaiTro) {
        return db.doc(VaiTroEntity.class, () -> repo.findByMaVaiTroIgnoreCase(maVaiTro));
    }

    public Optional<VaiTroEntity> findByMaVaiTroIgnoreCaseHeThong(String maVaiTro) {
        return db.docHeThong(VaiTroEntity.class, () -> repo.findByMaVaiTroIgnoreCase(maVaiTro));
    }

    public List<VaiTroEntity> findByOrderByMaVaiTroAsc() {
        return db.doc(VaiTroEntity.class, () -> repo.findByOrderByMaVaiTroAsc());
    }

    public VaiTroEntity save(VaiTroEntity dong) {
        return db.ghi(VaiTroEntity.class, () -> repo.save(dong));
    }
}
