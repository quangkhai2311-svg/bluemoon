package vn.edu.hust.bluemoon.tongquan.service;

import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.edu.hust.bluemoon.cauhinh.cache.KhaiBaoCache;
import vn.edu.hust.bluemoon.cauhinh.cache.KhaiBaoCache.LuatXoa;
import vn.edu.hust.bluemoon.cauhinh.cache.KhaiBaoCache.ThoiHan;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;

@Configuration
public class CacheTongQuan {

    public static final String TEN = "tongQuan";
    /** Số lượng chỉ đổi khi thêm dòng; sửa thông tin thì giữ cache. */
    private static final LuatXoa KHI_THEM = (dong, capNhat) -> capNhat ? null : KhaiBaoCache.TAT_CA;

    @Bean
    static KhaiBaoCache khaiBaoCacheTongQuan() {
        return new KhaiBaoCache(TEN, 10, ThoiHan.giay(120, 30, 60), ThoiHan.giay(15, 10, 15), Map.of(
                TaiKhoan.class, KHI_THEM, CanHo.class, KHI_THEM, Ho.class, KHI_THEM,
                // Chuyển đến, chuyển đi là sửa dòng nhưng vẫn đổi số người đang ở
                NhanKhau.class, (dong, capNhat) -> KhaiBaoCache.TAT_CA));
    }
}
