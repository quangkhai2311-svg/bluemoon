package vn.edu.hust.bluemoon.api.taikhoan;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.api.live.HanhDongLive;
import vn.edu.hust.bluemoon.api.live.LiveService;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.taikhoan.dto.CapLaiMatKhauRequest;
import vn.edu.hust.bluemoon.taikhoan.dto.DangKyRequest;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanService;

/** US-017: REST API quản trị tài khoản (thuần tầng HTTP, ủy quyền toàn bộ truy cập DB xuống TaiKhoanService). */
@RestController
@RequestMapping("/api/tai-khoan")
public class TaiKhoanApiController {

    private final TaiKhoanService taiKhoanService;
    private final LiveService liveService;

    public TaiKhoanApiController(TaiKhoanService taiKhoanService, LiveService liveService) {
        this.taiKhoanService = taiKhoanService;
        this.liveService = liveService;
    }

    @GetMapping
    public List<TaiKhoanDto> danhSach(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "100") int size) {
        return taiKhoanService.dsDto(PhanTrang.tao(page, size));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaiKhoanDto dangKy(@RequestBody DangKyRequest req) {
        TaiKhoanDto tk = taiKhoanService.dangKy(req);
        liveService.phat(TaiKhoan.class, HanhDongLive.DANG_KY);
        return tk;
    }

    @PutMapping("/{id}/vai-tro")
    public Map<String, String> doiVaiTro(@PathVariable Long id, @RequestBody DoiVaiTroRequest req, Principal p) {
        taiKhoanService.doiMaVaiTro(id, req == null ? null : req.vaiTro(), p.getName());
        liveService.phat(TaiKhoan.class, HanhDongLive.DOI_VAI_TRO);
        return Map.of("thongBao", "Đã cập nhật vai trò");
    }

    @PostMapping("/{id}/mat-khau")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void capLaiMatKhau(@PathVariable Long id, @RequestBody CapLaiMatKhauRequest req, Principal p) {
        taiKhoanService.capLaiMatKhau(id, req, p.getName());
        liveService.phat(TaiKhoan.class, HanhDongLive.SUA);
    }

    @PostMapping("/{id}/khoa")
    public Map<String, String> khoa(@PathVariable Long id, Principal p) {
        taiKhoanService.khoa(id, p.getName());
        liveService.phat(TaiKhoan.class, HanhDongLive.KHOA);
        return Map.of("thongBao", "Đã khóa tài khoản");
    }

    @PostMapping("/{id}/mo-khoa")
    public Map<String, String> moKhoa(@PathVariable Long id) {
        taiKhoanService.moKhoa(id);
        liveService.phat(TaiKhoan.class, HanhDongLive.MO_KHOA);
        return Map.of("thongBao", "Đã mở khóa tài khoản");
    }

    public record DoiVaiTroRequest(String vaiTro) {
        public DoiVaiTroRequest {
            vaiTro = Chuoi.ma(vaiTro);
        }
    }
}
