package vn.edu.hust.bluemoon.thuphi.gateway;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.repo.KyThuRepository;

@Component
public class KyThuGateway {
    private final DbGateway db;
    private final KyThuRepository repo;

    public KyThuGateway(DbGateway db, KyThuRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public boolean coKy(int nam, int thang, Long khoanThuId) {
        return db.doc(KyThu.class, () -> repo.coKy(nam, thang, khoanThuId));
    }

    public Optional<KyThu> findById(Long id) {
        return db.doc(KyThu.class, () -> repo.findById(id));
    }

    public Optional<Long> timIdDeLapLai(Long khoanThuId, int nam, int thang) {
        return db.ghi(KyThu.class, () -> repo.timIdDeLapLai(khoanThuId, nam, thang));
    }

    public List<KyThu> findByKhoanThuIdOrderByNamDescThangDesc(Long khoanThuId) {
        return db.doc(KyThu.class, () -> repo.findByKhoanThuIdOrderByNamDescThangDesc(khoanThuId));
    }

    public KyThu save(KyThu dong) {
        return db.ghi(KyThu.class, () -> repo.save(dong));
    }
}
