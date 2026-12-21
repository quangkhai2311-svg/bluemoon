package vn.edu.hust.bluemoon.api.taikhoan;

import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.taikhoan.dto.DoiMatKhauForm;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto;
import vn.edu.hust.bluemoon.taikhoan.dto.ThongTinCaNhanForm;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.service.CaNhanService;

/** US-018: REST API người dùng tự xem, sửa họ tên/SĐT và đổi mật khẩu của chính mình. */
@RestController
@RequestMapping("/api/ca-nhan")
public class CaNhanApiController {

    private final CaNhanService caNhanService;

    public CaNhanApiController(CaNhanService caNhanService) {
        this.caNhanService = caNhanService;
    }

    @GetMapping
    public TaiKhoanDto thongTin(Principal p) {
        return caNhanService.thongTinDto(p.getName());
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
