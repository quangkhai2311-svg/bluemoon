package vn.edu.hust.bluemoon.api;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.taikhoan.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.TaiKhoanDto;
import vn.edu.hust.bluemoon.taikhoan.TaiKhoanRepository;
import vn.edu.hust.bluemoon.taikhoan.TaiKhoanService;

/**
 * US-017: REST API quản trị tài khoản theo CQRS:
 * - Đọc (GET): nạp thẳng TaiKhoanDto Projection từ TaiKhoanRepository (không nạp cột mat_khau vào RAM).
 * - Ghi (POST/PUT): đi qua TaiKhoanService (@PreAuthorize, @Lock, evict cache).
 */
@RestController
@RequestMapping("/api/tai-khoan")
public class TaiKhoanApiController {

    private final TaiKhoanRepository taiKhoanRepo;
    private final TaiKhoanService taiKhoanService;
    private final LiveService liveService;
    private final DbGateway db;

    public TaiKhoanApiController(TaiKhoanRepository taiKhoanRepo, TaiKhoanService taiKhoanService,
                                 LiveService liveService, DbGateway db) {
        this.taiKhoanRepo = taiKhoanRepo;
        this.taiKhoanService = taiKhoanService;
        this.liveService = liveService;
        this.db = db;
    }

    @GetMapping
    public List<TaiKhoanDto> danhSach(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "100") int size) {
        var pr = PageRequest.of(Math.max(0, page), Math.clamp(size, 1, 200));
        return db.doc(BangDb.TAI_KHOAN, () -> taiKhoanRepo.dsDto(pr));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaiKhoanDto dangKy(@RequestBody DangKyRequest req) {
        TaiKhoan tk = taiKhoanService.dangKyVoiMaVaiTro(req.tenDangNhap(), req.hoTen(), req.matKhau(), req.vaiTro());
        liveService.phat("TAI_KHOAN", "DANG_KY");
        return TaiKhoanDto.tu(tk);
    }

    @PutMapping("/{id}/vai-tro")
    public Map<String, String> doiVaiTro(@PathVariable Long id, @RequestBody DoiVaiTroRequest req, Principal p) {
        taiKhoanService.doiMaVaiTro(id, req == null ? null : req.vaiTro(), p.getName());
        liveService.phat("TAI_KHOAN", "DOI_VAI_TRO");
        return Map.of("thongBao", "Đã cập nhật vai trò");
    }

    @PostMapping("/{id}/khoa")
    public Map<String, String> khoa(@PathVariable Long id, Principal p) {
        taiKhoanService.khoa(id, p.getName());
        liveService.phat("TAI_KHOAN", "KHOA");
        return Map.of("thongBao", "Đã khóa tài khoản");
    }

    @PostMapping("/{id}/mo-khoa")
    public Map<String, String> moKhoa(@PathVariable Long id) {
        taiKhoanService.moKhoa(id);
        liveService.phat("TAI_KHOAN", "MO_KHOA");
        return Map.of("thongBao", "Đã mở khóa tài khoản");
    }

    public record DangKyRequest(String tenDangNhap, String hoTen, String matKhau, String vaiTro) {}

    public record DoiVaiTroRequest(String vaiTro) {}
}
