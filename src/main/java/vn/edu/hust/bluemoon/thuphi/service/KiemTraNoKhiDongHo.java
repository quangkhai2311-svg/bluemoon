package vn.edu.hust.bluemoon.thuphi.service;

import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DocHeThong;
import vn.edu.hust.bluemoon.cudan.service.DieuKienDongHo;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuRepository;

@Component
public class KiemTraNoKhiDongHo implements DieuKienDongHo {

    private final KhoanPhaiThuRepository phaiThuRepo;
    private final DbGateway db;

    public KiemTraNoKhiDongHo(KhoanPhaiThuRepository phaiThuRepo, DbGateway db) {
        this.phaiThuRepo = phaiThuRepo;
        this.db = db;
    }

    @Override
    @DocHeThong
    public long soKhoanConNo(Long hoId) {
        return db.docHeThong(KhoanPhaiThu.class, () -> phaiThuRepo.demConNo(hoId));
    }
}
