package vn.edu.hust.bluemoon.taikhoan.service;

import java.util.List;
import java.util.Optional;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.NguonXacThuc;
import vn.edu.hust.bluemoon.cauhinh.baomat.QuyenChuoi;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DocHeThong;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTro;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.TaiKhoanTheoTen;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.VaiTroTheoMa;

/**
 * Cache trạng thái xác thực tài khoản và chuỗi quyền động trong Caffeine/Redis (W-TinyLFU, tối đa 500 mục, TTL 5 phút).
 * Việc xóa cache khi dữ liệu đổi do TuDongXoaCacheAspect tự động xử lý sau COMMIT — tầng Service không cần gọi thủ công.
 */
@Service
public class TaiKhoanCacheService implements NguonXacThuc {

    private final DbGateway db;

    public TaiKhoanCacheService(DbGateway db) {
        this.db = db;
    }

    @Override
    @DocHeThong
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheXacThuc.TEN, key = "#tenDangNhap.toLowerCase(T(java.util.Locale).ROOT)", sync = true)
    public Optional<ThongTinXacThuc> lay(String tenDangNhap) {
        if (tenDangNhap == null || tenDangNhap.isBlank()) return Optional.empty();
        return db.hoiHeThong(new TaiKhoanTheoTen(tenDangNhap))
                .filter(taiKhoan -> taiKhoan.getTenDangNhap().equalsIgnoreCase(tenDangNhap))
                .map(taiKhoan -> {
            VaiTroEntity vaiTro = db.hoiHeThong(new VaiTroTheoMa(taiKhoan.getMaVaiTro())).orElse(null);
            String tenVt = vaiTro != null ? vaiTro.getTenVaiTro() : taiKhoan.getMaVaiTro();
            // Quản trị tối cao (QUAN_TRI) luôn luôn có toàn quyền *:rwe
            boolean laQuanTri = VaiTro.QUAN_TRI.name().equalsIgnoreCase(taiKhoan.getMaVaiTro());
            String quyenChuoi = laQuanTri ? QuyenChuoi.TOAN_QUYEN : (vaiTro != null ? vaiTro.getQuyenChuoi() : "");
            List<String> authorities = QuyenChuoi.moRongAuthorities(quyenChuoi);
            return new ThongTinXacThuc(
                    taiKhoan.getId(), taiKhoan.getTenDangNhap(), taiKhoan.getHoTen(),
                    taiKhoan.getMaVaiTro(), tenVt, quyenChuoi, taiKhoan.isHoatDong(),
                    taiKhoan.getPhienBanXacThuc(),
                    authorities);
        });
    }

    public record ThongTinXacThuc(Long id, String tenDangNhap, String hoTen, String vaiTro,
                           String tenVaiTro, String quyenChuoi, boolean hoatDong, long phienBan,
                           List<String> quyen) implements NguonXacThuc.Phien, java.io.Serializable {
    }
}
