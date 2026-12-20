package vn.edu.hust.bluemoon.api;

import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.taikhoan.*;

/**
 * US-018: REST API người dùng tự xem, sửa họ tên/SĐT và đổi mật khẩu của chính mình.
 * Chiều đọc (GET) dùng CQRS DTO Projection (TaiKhoanDto), không nạp JPA Entity hay cột mat_khau vào RAM.
 */
@RestController
@RequestMapping("/api/ca-nhan")
public class CaNhanApiController {

    private final CaNhanService caNhanService;
    private final TaiKhoanRepository taiKhoanRepo;
    private final DbGateway db;

    public CaNhanApiController(CaNhanService caNhanService, TaiKhoanRepository taiKhoanRepo, DbGateway db) {
        this.caNhanService = caNhanService;
        this.taiKhoanRepo = taiKhoanRepo;
        this.db = db;
    }

    @GetMapping
    public TaiKhoanDto thongTin(Principal p) {
        return db.docCaNhan(p.getName(), () -> taiKhoanRepo.layDtoTheoTenDangNhap(p.getName()))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy tài khoản"));
    }

    @PutMapping("/thong-tin")
    public TaiKhoanDto capNhatThongTin(@RequestBody ThongTinCaNhanForm form, Principal p) {
        TaiKhoan tk = caNhanService.capNhatThongTin(p.getName(), form);
        return TaiKhoanDto.tu(tk);
    }

    @PutMapping("/mat-khau")
    public Map<String, String> doiMatKhau(@RequestBody DoiMatKhauForm form, Principal p) {
        caNhanService.doiMatKhau(p.getName(), form);
        return Map.of("thongBao", "Đã đổi mật khẩu thành công");
    }
}
