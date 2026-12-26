package vn.edu.hust.bluemoon.taikhoan.service;

import java.util.Locale;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.edu.hust.bluemoon.cauhinh.cache.KhaiBaoCache;
import vn.edu.hust.bluemoon.cauhinh.cache.KhaiBaoCache.ThoiHan;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;

@Configuration
public class CacheXacThuc {

    public static final String TEN = "taiKhoanAuth";

    @Bean
    static KhaiBaoCache khaiBaoCacheXacThuc() {
        return new KhaiBaoCache(TEN, 500, ThoiHan.giay(300, 60, 120), ThoiHan.giay(30, 15, 20), Map.of(
                TaiKhoan.class, (dongDuLieu, capNhat) -> dongDuLieu instanceof TaiKhoan taiKhoan
                        ? taiKhoan.getTenDangNhap().toLowerCase(Locale.ROOT) : KhaiBaoCache.TAT_CA,
                // Nhiều tài khoản dùng chung một vai trò
                VaiTroEntity.class, (dongDuLieu, capNhat) -> KhaiBaoCache.TAT_CA));
    }
}
