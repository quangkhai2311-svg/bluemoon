package vn.edu.hust.bluemoon.tongquan.service;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DocHeThong;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.SoCanHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.SoHoDangO;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.SoNhanKhau;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.SoTaiKhoan;
import vn.edu.hust.bluemoon.tongquan.dto.TongQuanDto;

/**
 * Cache số liệu tổng quan Dashboard (tối đa 10 mục, TTL 2 phút) để tránh nhiều trình duyệt
 * đồng loạt đánh SELECT COUNT(*) xuống CSDL khi nhận sự kiện SSE live.
 */
@Service
public class TongQuanService {

    private final DbGateway db;

    TongQuanService(DbGateway db) {
        this.db = db;
    }

    @DocHeThong
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    @Cacheable(cacheNames = CacheTongQuan.TEN, key = "'mac-dinh'", sync = true)
    public TongQuanDto lay() {
        return new TongQuanDto(
                db.hoiHeThong(new SoCanHo()),
                db.hoiHeThong(new SoHoDangO()),
                db.hoiHeThong(new SoNhanKhau(TrangThaiCuTru.DANG_O)),
                db.hoiHeThong(new SoTaiKhoan()));
    }
}
