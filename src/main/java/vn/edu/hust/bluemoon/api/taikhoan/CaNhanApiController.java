package vn.edu.hust.bluemoon.api.taikhoan;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.cauhinh.baomat.GioiHanDangNhap;
import vn.edu.hust.bluemoon.taikhoan.dto.DoiMatKhauForm;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto;
import vn.edu.hust.bluemoon.taikhoan.dto.ThongTinCaNhanForm;
import vn.edu.hust.bluemoon.taikhoan.service.CaNhanService;
import vn.edu.hust.bluemoon.taikhoan.service.DangNhapService;

/** US-018: REST API người dùng tự xem, sửa họ tên/SĐT và đổi mật khẩu của chính mình. */
@RestController
@RequestMapping("/api/ca-nhan")
public class CaNhanApiController {

    private final CaNhanService caNhanService;
    private final DangNhapService dangNhapService;
    private final GioiHanDangNhap gioiHan;

    public CaNhanApiController(CaNhanService caNhanService, DangNhapService dangNhapService, GioiHanDangNhap gioiHan) {
        this.caNhanService = caNhanService;
        this.dangNhapService = dangNhapService;
        this.gioiHan = gioiHan;
    }

    @GetMapping
    public TaiKhoanDto thongTin(Principal p) {
        return caNhanService.thongTinDto(p.getName());
    }

    @PutMapping("/thong-tin")
    public TaiKhoanDto capNhatThongTin(@RequestBody ThongTinCaNhanForm form, Principal p) {
        return caNhanService.capNhatThongTin(p.getName(), form);
    }

    @PutMapping("/mat-khau")
    public ResponseEntity<Map<String, String>> doiMatKhau(@RequestBody DoiMatKhauForm form, Principal p) {
        String khoa = "doi-mk:" + p.getName().toLowerCase(Locale.ROOT);
        if (gioiHan.thuTheoMuc(khoa, 10) != GioiHanDangNhap.KetQua.CHO_PHEP) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("thongBao", "Thử đổi mật khẩu quá nhiều lần, vui lòng thử lại sau 1 phút"));
        }
        caNhanService.doiMatKhau(p.getName(), form);
        gioiHan.xoa(khoa);
        Map<String, String> kq = new LinkedHashMap<>();
        kq.put("thongBao", "Đã đổi mật khẩu thành công");
        // Cấp JWT mới cho phiên hiện tại (các phiên cũ trên thiết bị khác vẫn bị thu hồi vì phienBanXacThuc đã tăng)
        dangNhapService.capToken(p.getName()).ifPresent(token -> kq.put("token", token));
        return ResponseEntity.ok(kq);
    }
}
