package vn.edu.hust.bluemoon.taikhoan.service;

import java.util.List;
import java.util.Optional;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.baomat.NguonXacThuc;
import vn.edu.hust.bluemoon.cauhinh.baomat.QuyenChuoi;
import vn.edu.hust.bluemoon.cauhinh.db.DocHeThong;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTro;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;
import vn.edu.hust.bluemoon.taikhoan.repo.TaiKhoanRepository;
import vn.edu.hust.bluemoon.taikhoan.repo.VaiTroRepository;

/**
 * Cache trạng thái xác thực tài khoản và chuỗi quyền động trong Caffeine/Redis (W-TinyLFU, tối đa 500 mục, TTL 5 phút).
 * Việc xóa cache khi dữ liệu đổi do TuDongXoaCacheAspect tự động xử lý sau COMMIT — tầng Service không cần gọi thủ công.
 */
@Service
public class TaiKhoanCacheService implements NguonXacThuc {

    private final TaiKhoanRepository taiKhoanRepo;
    private final VaiTroRepository vaiTroRepo;
    private final DbGateway db;

    public TaiKhoanCacheService(TaiKhoanRepository taiKhoanRepo, VaiTroRepository vaiTroRepo, DbGateway db) {
        this.taiKhoanRepo = taiKhoanRepo;
        this.vaiTroRepo = vaiTroRepo;
        this.db = db;
    }

    @Override
    @DocHeThong
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheXacThuc.TEN, key = "#tenDangNhap.toLowerCase()", sync = true)
    public Optional<ThongTinXacThuc> lay(String tenDangNhap) {
        return db.docHeThong(TaiKhoan.class, () -> taiKhoanRepo.findByTenDangNhapIgnoreCase(tenDangNhap)).map(tk -> {
            VaiTroEntity vt = db.docHeThong(VaiTroEntity.class, () -> vaiTroRepo.findByMaVaiTroIgnoreCase(tk.getMaVaiTro())).orElse(null);
            String tenVt = vt != null ? vt.getTenVaiTro() : tk.getMaVaiTro();
            // Quản trị tối cao (QUAN_TRI) luôn luôn có toàn quyền *:rwe
            boolean laQuanTri = VaiTro.QUAN_TRI.name().equalsIgnoreCase(tk.getMaVaiTro());
            String quyenChuoi = laQuanTri ? QuyenChuoi.TOAN_QUYEN : (vt != null ? vt.getQuyenChuoi() : "");
            List<String> authorities = QuyenChuoi.moRongAuthorities(quyenChuoi);
            return new ThongTinXacThuc(
                    tk.getId(), tk.getTenDangNhap(), tk.getHoTen(),
                    tk.getMaVaiTro(), tenVt, quyenChuoi, tk.isHoatDong(),
                    tk.getPhienBan() == null ? 0L : tk.getPhienBan(),
                    authorities);
        });
    }

    public record ThongTinXacThuc(Long id, String tenDangNhap, String hoTen, String vaiTro,
                           String tenVaiTro, String quyenChuoi, boolean hoatDong, long phienBan,
                           List<String> quyen) implements NguonXacThuc.Phien, java.io.Serializable {
    }
}
