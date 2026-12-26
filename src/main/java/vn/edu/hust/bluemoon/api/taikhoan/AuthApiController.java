package vn.edu.hust.bluemoon.api.taikhoan;

import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.taikhoan.service.DangNhapService;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService.ThongTinXacThuc;
import vn.edu.hust.bluemoon.tongquan.service.TongQuanService;

/** US-016: đăng nhập REST API cấp JWT Bearer token (có rate-limit chống brute-force) và lấy thông tin phiên hiện tại. */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    private static final String LOI_DANG_NHAP = "Sai tên đăng nhập, mật khẩu hoặc tài khoản đã bị khóa";
    private static final String LOI_QUA_NHIEU_LAN = "Quá nhiều lần đăng nhập thất bại, vui lòng thử lại sau 1 phút";

    private final DangNhapService dangNhapService;
    private final TongQuanService tongQuanCache;

    public AuthApiController(DangNhapService dangNhapService, TongQuanService tongQuanCache) {
        this.dangNhapService = dangNhapService;
        this.tongQuanCache = tongQuanCache;
    }

    @PostMapping("/login")
    public ResponseEntity<?> dangNhap(@RequestBody DangNhapRequest req, HttpServletRequest httpReq) {
        return switch (dangNhapService.dangNhap(httpReq.getRemoteAddr(), req.tenDangNhap(), req.matKhau())) {
            case DangNhapService.TuChoi.QUA_GIOI_HAN ->
                ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of("thongBao", LOI_QUA_NHIEU_LAN));
            case DangNhapService.TuChoi.SAI_THONG_TIN ->
                ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("thongBao", LOI_DANG_NHAP));
            case DangNhapService.ThanhCong kq ->
                ResponseEntity.ok(new DangNhapResponse(kq.token(), NguoiDungDto.tu(kq.nguoiDung())));
        };
    }

    @GetMapping("/me")
    public ResponseEntity<?> hienTai(Principal principal) {
        var taiKhoan = dangNhapService.hienTai(principal.getName()).orElse(null);
        if (taiKhoan == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("thongBao", "Phiên đăng nhập không hợp lệ"));
        }
        return ResponseEntity.ok(Map.of(
                "nguoiDung", NguoiDungDto.tu(taiKhoan),
                "tongQuan", tongQuanCache.lay()));
    }

    public record DangNhapRequest(String tenDangNhap, String matKhau) {
        @Override
        public String toString() {
            return "DangNhapRequest[" + tenDangNhap + "]";
        }
    }

    public record DangNhapResponse(String token, NguoiDungDto nguoiDung) {}

    public record NguoiDungDto(Long id, String tenDangNhap, String hoTen, String vaiTro,
                               String tenVaiTro, String quyenChuoi, List<String> quyen) {
        static NguoiDungDto tu(ThongTinXacThuc taiKhoan) {
            return new NguoiDungDto(taiKhoan.id(), taiKhoan.tenDangNhap(), taiKhoan.hoTen(), taiKhoan.vaiTro(),
                    taiKhoan.tenVaiTro(), taiKhoan.quyenChuoi(), taiKhoan.quyen());
        }
    }
}
