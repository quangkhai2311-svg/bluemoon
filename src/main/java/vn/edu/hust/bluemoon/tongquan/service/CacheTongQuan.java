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
    /** Đếm mọi dòng của bảng: chỉ đổi khi thêm dòng, sửa thông tin thì giữ cache. */
    private static final LuatXoa KHI_THEM = (dongDuLieu, capNhat) -> capNhat ? null : KhaiBaoCache.TAT_CA;
    /** Chỉ đếm dòng đang ở: sửa dòng cũng đổi số, như đóng hộ hay chuyển đi. */
    private static final LuatXoa KHI_GHI = (dongDuLieu, capNhat) -> KhaiBaoCache.TAT_CA;

    @Bean
    static KhaiBaoCache khaiBaoCacheTongQuan() {
        return new KhaiBaoCache(TEN, 10, ThoiHan.giay(120, 30, 60), ThoiHan.giay(15, 10, 15), Map.of(
                TaiKhoan.class, KHI_THEM, CanHo.class, KHI_THEM, Ho.class, KHI_GHI, NhanKhau.class, KHI_GHI));
    }
}
