package vn.edu.hust.bluemoon.api.taikhoan;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.taikhoan.dto.VaiTroRequest;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;
import vn.edu.hust.bluemoon.taikhoan.service.VaiTroService;

/** REST API quản lý vai trò RBAC động (thêm vai trò mới, chỉnh sửa chuỗi quyền r/w/e). */
@RestController
@RequestMapping("/api/vai-tro")
public class VaiTroApiController {

    private final VaiTroService vaiTroService;

    public VaiTroApiController(VaiTroService vaiTroService) {
        this.vaiTroService = vaiTroService;
    }

    @GetMapping
    public List<VaiTroDto> danhSach() {
        return vaiTroService.danhSach().stream().map(VaiTroDto::tu).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VaiTroDto tao(@RequestBody VaiTroRequest req) {
        VaiTroEntity vaiTro = vaiTroService.tao(req);
        return VaiTroDto.tu(vaiTro);
    }

    @PutMapping("/{id}")
    public VaiTroDto capNhat(@PathVariable Long id, @RequestBody VaiTroRequest req) {
        VaiTroEntity vaiTro = vaiTroService.capNhat(id, req);
        return VaiTroDto.tu(vaiTro);
    }

    public record VaiTroDto(Long id, String maVaiTro, String tenVaiTro, String quyenChuoi, boolean macDinh, Long phienBan) {
        static VaiTroDto tu(VaiTroEntity v) {
            return new VaiTroDto(v.getId(), v.getMaVaiTro(), v.getTenVaiTro(), v.getQuyenChuoi(), v.isMacDinh(), v.getPhienBan());
        }
    }
}
