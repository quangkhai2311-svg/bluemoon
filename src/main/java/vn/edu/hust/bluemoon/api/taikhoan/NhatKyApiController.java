package vn.edu.hust.bluemoon.api.taikhoan;

import java.util.List;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.taikhoan.dto.NhatKyDto;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;

/** REST API xem nhật ký kiểm toán bất biến (chỉ quản trị viên *:rwe). */
@RestController
@RequestMapping("/api/nhat-ky")
public class NhatKyApiController {

    private final NhatKyKiemToanService nhatKyService;

    public NhatKyApiController(NhatKyKiemToanService nhatKyService) {
        this.nhatKyService = nhatKyService;
    }

    @GetMapping
    public List<NhatKyDto> danhSach(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        return nhatKyService.dsDto(PhanTrang.tao(page, size));
    }
}
