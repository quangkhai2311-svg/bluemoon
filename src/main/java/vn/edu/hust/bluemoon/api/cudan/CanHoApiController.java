package vn.edu.hust.bluemoon.api.cudan;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.cudan.dto.CanHoDto;
import vn.edu.hust.bluemoon.cudan.dto.CanHoForm;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;

/** US-001: REST API quản lý căn hộ (thuần tầng HTTP, ủy quyền toàn bộ truy cập DB xuống CanHoService). */
@RestController
@RequestMapping("/api/can-ho")
public class CanHoApiController {

    private final CanHoService canHoService;

    public CanHoApiController(CanHoService canHoService) {
        this.canHoService = canHoService;
    }

    @GetMapping
    public List<CanHoDto> danhSach(
            @RequestParam(name = "trong", defaultValue = "false") boolean trong,
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "100") int size) {
        var trang = PhanTrang.tao(page, size);
        return trong ? canHoService.dsTrongDto(q, trang) : canHoService.dsDto(trang);
    }

    @GetMapping("/{id}")
    public CanHoDto chiTiet(@PathVariable Long id) {
        return canHoService.layDto(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CanHoDto them(@RequestBody CanHoForm form) {
        CanHo c = canHoService.tao(form);
        return CanHoDto.tu(c);
    }

    @PutMapping("/{id}")
    public CanHoDto sua(@PathVariable Long id, @RequestBody CanHoForm form) {
        CanHo c = canHoService.capNhat(id, form);
        return CanHoDto.tu(c);
    }
}
