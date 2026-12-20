package vn.edu.hust.bluemoon.api;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.taikhoan.VaiTroEntity;
import vn.edu.hust.bluemoon.taikhoan.VaiTroService;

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
        return VaiTroDto.tu(vaiTroService.tao(req.maVaiTro(), req.tenVaiTro(), req.quyenChuoi()));
    }

    @PutMapping("/{id}")
    public VaiTroDto capNhat(@PathVariable Long id, @RequestBody VaiTroRequest req) {
        return VaiTroDto.tu(vaiTroService.capNhat(id, req.tenVaiTro(), req.quyenChuoi()));
    }

    public record VaiTroRequest(String maVaiTro, String tenVaiTro, String quyenChuoi) {}

    public record VaiTroDto(Long id, String maVaiTro, String tenVaiTro, String quyenChuoi, boolean macDinh) {
        static VaiTroDto tu(VaiTroEntity v) {
            return new VaiTroDto(v.getId(), v.getMaVaiTro(), v.getTenVaiTro(), v.getQuyenChuoi(), v.isMacDinh());
        }
    }
}
