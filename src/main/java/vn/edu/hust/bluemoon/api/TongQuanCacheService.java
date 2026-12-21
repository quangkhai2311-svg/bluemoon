package vn.edu.hust.bluemoon.api;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.cache.CacheConfig;
import vn.edu.hust.bluemoon.cauhinh.db.DocHeThong;
import vn.edu.hust.bluemoon.cudan.repo.CanHoRepository;
import vn.edu.hust.bluemoon.cudan.repo.HoRepository;
import vn.edu.hust.bluemoon.cudan.repo.NhanKhauRepository;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.taikhoan.repo.TaiKhoanRepository;

/**
 * Cache số liệu tổng quan Dashboard (tối đa 10 mục, TTL 2 phút) để tránh nhiều trình duyệt
 * đồng loạt đánh SELECT COUNT(*) xuống CSDL khi nhận sự kiện SSE live.
 */
@Service
public class TongQuanCacheService {

    private final CanHoRepository canHoRepo;
    private final HoRepository hoRepo;
    private final NhanKhauRepository nhanKhauRepo;
    private final TaiKhoanRepository taiKhoanRepo;

    public TongQuanCacheService(CanHoRepository canHoRepo, HoRepository hoRepo,
                                NhanKhauRepository nhanKhauRepo, TaiKhoanRepository taiKhoanRepo) {
        this.canHoRepo = canHoRepo;
        this.hoRepo = hoRepo;
        this.nhanKhauRepo = nhanKhauRepo;
        this.taiKhoanRepo = taiKhoanRepo;
    }

    @DocHeThong
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.TONG_QUAN, key = "'mac-dinh'", sync = true)
    public TongQuanDto lay() {
        return new TongQuanDto(
                canHoRepo.count(),
                hoRepo.count(),
                nhanKhauRepo.countByTrangThai(TrangThaiCuTru.DANG_O),
                taiKhoanRepo.count());
    }

    public record TongQuanDto(long soCanHo, long soHo, long soNhanKhau, long soTaiKhoan) implements java.io.Serializable {}
}
