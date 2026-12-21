package vn.edu.hust.bluemoon.thuphi.gateway;

import java.util.List;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuBatchRepository;

@Component
public class KhoanPhaiThuBatchGateway {
    private final DbGateway db;
    private final KhoanPhaiThuBatchRepository repo;

    public KhoanPhaiThuBatchGateway(DbGateway db, KhoanPhaiThuBatchRepository repo) {
        this.db = db;
        this.repo = repo;
    }

    public void ghiLo(List<KhoanPhaiThu> moi) {
        db.ghi(KhoanPhaiThu.class, () -> repo.ghiLo(moi));
    }
}
