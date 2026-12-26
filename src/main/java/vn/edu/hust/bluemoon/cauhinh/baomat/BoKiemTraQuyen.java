package vn.edu.hust.bluemoon.cauhinh.baomat;

import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Bean kiểm tra quyền động cho @YeuCauQuyen() và BaoVeTruyCapDbAspect.
 * - Phân tích bitmask quyền đúng 1 lần trong luồng hiện tại (tránh check 2 lần giữa Service và Repository).
 * - Luôn kiểm tra hạn JWT (hetHanGiay) để chặn & tự rollback nếu phiên hết hạn giữa chừng.
 * - Được dọn sạch bằng donDepLuong() trong finally cuối mỗi HTTP request để tránh rò rỉ ThreadLocal trên Tomcat pool.
 */
@Component("quyen")
public class BoKiemTraQuyen {

    private static final ThreadLocal<PhienQuyen> BO_NHO_LUONG = new ThreadLocal<>();

    private final Clock clock;

    public BoKiemTraQuyen(Clock clock) {
        this.clock = clock;
    }

    public static void donDepLuong() {
        BO_NHO_LUONG.remove();
    }

    public boolean choPhep(String... yeuCau) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        PhienQuyen phien = layPhien(auth);
        if (phien == null) return false;
        for (String mucYeuCau : yeuCau) {
            if (!phien.kiemTraVaGhiNho(mucYeuCau)) {
                return false;
            }
        }
        return true;
    }

    /** Kiểm tra người dùng hiện tại có toàn quyền quản trị (*:rwe) hay không — dùng chung 1 cơ chế cache & hạn JWT. */
    public boolean laQuanTri() {
        return choPhep(QuyenChuoi.TOAN_QUYEN);
    }

    /** Kiểm tra người dùng hiện tại nắm giữ toàn bộ quyền trong {@code quyenChuoi} (chống leo thang đặc quyền). */
    public boolean baoTrum(String quyenChuoi) {
        if (laQuanTri()) return true;
        if (quyenChuoi == null || quyenChuoi.isBlank()) return true;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        PhienQuyen phien = layPhien(auth);
        if (phien == null) return false;
        for (String a : QuyenChuoi.moRongAuthorities(quyenChuoi)) {
            if (!a.startsWith(QuyenChuoi.PREFIX)) continue;
            if (!phien.kiemTraVaGhiNho(a.substring(QuyenChuoi.PREFIX.length()))) return false;
        }
        return true;
    }

    /** Trả về tên đăng nhập hiện tại trong phiên bảo mật (hoặc "system" nếu là tác vụ hệ thống). */
    public String tenNguoiDungHienTai() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken) && auth.getName() != null)
                ? auth.getName()
                : "system";
    }

    /** Được gọi bởi BaoVeTruyCapDbAspect: bỏ qua ngay O(1) nếu quyền đó đã được @PreAuthorize duyệt trước đó. */
    public boolean choPhepNhanh(Authentication auth, String yeuCau) {
        PhienQuyen phien = layPhien(auth);
        return phien != null && phien.kiemTraVaGhiNho(yeuCau);
    }

    private PhienQuyen layPhien(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            BO_NHO_LUONG.remove();
            return null;
        }
        // Kiểm tra phiên JWT có hết hạn giữa chừng lúc hàm đang chạy hay không
        if (auth.getDetails() instanceof ThongTinPhienJwt jwt) {
            if (Instant.now(clock).getEpochSecond() >= jwt.hetHanGiay()) {
                BO_NHO_LUONG.remove();
                return null;
            }
        }
        PhienQuyen hienTai = BO_NHO_LUONG.get();
        if (hienTai != null && hienTai.auth == auth) {
            return hienTai;
        }
        List<String> authorities = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        PhienQuyen moi = new PhienQuyen(auth, QuyenChuoi.tuAuthorities(authorities));
        BO_NHO_LUONG.set(moi);
        return moi;
    }

    public record ThongTinPhienJwt(long hetHanGiay, long phienBan) {
        public ThongTinPhienJwt(long hetHanGiay) {
            this(hetHanGiay, 0L);
        }
    }

    private static final class PhienQuyen {
        final Authentication auth;
        final Map<String, Integer> quyenCo;
        final Set<String> daDuyet = new HashSet<>();

        PhienQuyen(Authentication auth, Map<String, Integer> quyenCo) {
            this.auth = auth;
            this.quyenCo = quyenCo;
        }

        boolean kiemTraVaGhiNho(String yeuCau) {
            if (daDuyet.contains(yeuCau)) return true;
            if (QuyenChuoi.thoaMan(quyenCo, yeuCau)) {
                daDuyet.add(yeuCau);
                return true;
            }
            return false;
        }
    }
}
