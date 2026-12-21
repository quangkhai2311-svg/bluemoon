package vn.edu.hust.bluemoon.api;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.cache.CacheConfig;
import vn.edu.hust.bluemoon.cauhinh.db.DocHeThong;
import vn.edu.hust.bluemoon.cudan.entity.TrangThaiCuTru;
import vn.edu.hust.bluemoon.cudan.gateway.CanHoGateway;
import vn.edu.hust.bluemoon.cudan.gateway.HoGateway;
import vn.edu.hust.bluemoon.cudan.gateway.NhanKhauGateway;
import vn.edu.hust.bluemoon.taikhoan.gateway.TaiKhoanGateway;

/**
 * Cache số liệu tổng quan Dashboard (tối đa 10 mục, TTL 2 phút) để tránh nhiều trình duyệt
 * đồng loạt đánh SELECT COUNT(*) xuống CSDL khi nhận sự kiện SSE live.
 */
@Service
public class TongQuanCacheService {

    private final CanHoGateway canHoGateway;
    private final HoGateway hoGateway;
    private final NhanKhauGateway nhanKhauGateway;
    private final TaiKhoanGateway taiKhoanGateway;

    public TongQuanCacheService(CanHoGateway canHoGateway, HoGateway hoGateway,
                                NhanKhauGateway nhanKhauGateway, TaiKhoanGateway taiKhoanGateway) {
        this.canHoGateway = canHoGateway;
        this.hoGateway = hoGateway;
        this.nhanKhauGateway = nhanKhauGateway;
        this.taiKhoanGateway = taiKhoanGateway;
    }

    @DocHeThong
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.TONG_QUAN, key = "'mac-dinh'", sync = true)
    public TongQuanDto lay() {
        return new TongQuanDto(
                canHoGateway.countHeThong(),
                hoGateway.countHeThong(),
                nhanKhauGateway.countByTrangThaiHeThong(TrangThaiCuTru.DANG_O),
                taiKhoanGateway.countHeThong());
    }

    public record TongQuanDto(long soCanHo, long soHo, long soNhanKhau, long soTaiKhoan) implements java.io.Serializable {}
}
