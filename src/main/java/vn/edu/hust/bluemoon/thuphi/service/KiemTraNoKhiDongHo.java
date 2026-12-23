package vn.edu.hust.bluemoon.thuphi.service;

import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DocHeThong;
import vn.edu.hust.bluemoon.cudan.service.DieuKienDongHo;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.SoKhoanConNo;

@Component
public class KiemTraNoKhiDongHo implements DieuKienDongHo {

    private final DbGateway db;

    KiemTraNoKhiDongHo(DbGateway db) {
        this.db = db;
    }

    @Override
    @DocHeThong
    public long soKhoanConNo(Long hoId) {
        return db.hoiHeThong(new SoKhoanConNo(hoId));
    }
}
