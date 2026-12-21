package vn.edu.hust.bluemoon.api.taikhoan;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.api.TongQuanCacheService;
import vn.edu.hust.bluemoon.cauhinh.baomat.JwtService;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanService;

/** US-016: đăng nhập REST API cấp JWT Bearer token và lấy thông tin người dùng hiện tại. */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    private static final String LOI_DANG_NHAP = "Sai tên đăng nhập, mật khẩu hoặc tài khoản đã bị khóa";

    private final TaiKhoanService taiKhoanService;
    private final TaiKhoanCacheService taiKhoanCache;
    private final TongQuanCacheService tongQuanCache;
    private final JwtService jwtService;

    public AuthApiController(TaiKhoanService taiKhoanService, TaiKhoanCacheService taiKhoanCache,
                             TongQuanCacheService tongQuanCache, JwtService jwtService) {
        this.taiKhoanService = taiKhoanService;
        this.taiKhoanCache = taiKhoanCache;
        this.tongQuanCache = tongQuanCache;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> dangNhap(@RequestBody DangNhapRequest req) {
        TaiKhoan tk = req == null ? null : taiKhoanService.xacThucDangNhap(req.tenDangNhap(), req.matKhau()).orElse(null);
        // US-016 AC2: cùng một thông báo cho sai tên, sai mật khẩu hay tài khoản bị khóa
        if (tk == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("thongBao", LOI_DANG_NHAP));
        }
        String token = jwtService.taoToken(tk.getTenDangNhap(), tk.getPhienBan());
        var tt = taiKhoanCache.lay(tk.getTenDangNhap()).orElseThrow();
        return ResponseEntity.ok(new DangNhapResponse(token, NguoiDungDto.tu(tt)));
    }

    @GetMapping("/me")
    public ResponseEntity<?> hienTai(Principal principal) {
        var tk = taiKhoanCache.lay(principal.getName()).orElse(null);
        if (tk == null || !tk.hoatDong()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("thongBao", "Phiên đăng nhập không hợp lệ"));
        }
        return ResponseEntity.ok(Map.of(
                "nguoiDung", NguoiDungDto.tu(tk),
                "tongQuan", tongQuanCache.lay()));
    }

    public record DangNhapRequest(String tenDangNhap, String matKhau) {}

    public record DangNhapResponse(String token, NguoiDungDto nguoiDung) {}

    public record NguoiDungDto(Long id, String tenDangNhap, String hoTen, String vaiTro,
                               String tenVaiTro, String quyenChuoi, List<String> quyen) {
        static NguoiDungDto tu(TaiKhoanCacheService.ThongTinXacThuc tk) {
            return new NguoiDungDto(tk.id(), tk.tenDangNhap(), tk.hoTen(), tk.vaiTro(),
                    tk.tenVaiTro(), tk.quyenChuoi(), tk.quyen());
        }
    }
}
