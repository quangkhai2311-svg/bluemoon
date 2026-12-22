package vn.edu.hust.bluemoon.tongquan.service;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DocHeThong;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.repo.CanHoRepository;
import vn.edu.hust.bluemoon.cudan.repo.HoRepository;
import vn.edu.hust.bluemoon.cudan.repo.NhanKhauRepository;
import vn.edu.hust.bluemoon.taikhoan.repo.TaiKhoanRepository;
import vn.edu.hust.bluemoon.tongquan.dto.TongQuanDto;

/**
 * Cache số liệu tổng quan Dashboard (tối đa 10 mục, TTL 2 phút) để tránh nhiều trình duyệt
 * đồng loạt đánh SELECT COUNT(*) xuống CSDL khi nhận sự kiện SSE live.
 */
@Service
public class TongQuanService {

    private final CanHoRepository canHoRepo;
    private final HoRepository hoRepo;
    private final NhanKhauRepository nhanKhauRepo;
    private final TaiKhoanRepository taiKhoanRepo;
    private final DbGateway db;

    public TongQuanService(CanHoRepository canHoRepo, HoRepository hoRepo,
                                NhanKhauRepository nhanKhauRepo, TaiKhoanRepository taiKhoanRepo, DbGateway db) {
        this.canHoRepo = canHoRepo;
        this.hoRepo = hoRepo;
        this.nhanKhauRepo = nhanKhauRepo;
        this.taiKhoanRepo = taiKhoanRepo;
        this.db = db;
    }

    @DocHeThong
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheTongQuan.TEN, key = "'mac-dinh'", sync = true)
    public TongQuanDto lay() {
        return new TongQuanDto(
                db.docHeThong(CanHo.class, () -> canHoRepo.count()),
                db.docHeThong(Ho.class, () -> hoRepo.countByNgayDongIsNull()),
                db.docHeThong(NhanKhau.class, () -> nhanKhauRepo.countByTrangThai(TrangThaiCuTru.DANG_O)),
                db.docHeThong(TaiKhoan.class, () -> taiKhoanRepo.count()));
    }
}
