package vn.edu.hust.bluemoon.api;

import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.cudan.CanHo;
import vn.edu.hust.bluemoon.cudan.CanHoDto;
import vn.edu.hust.bluemoon.cudan.CanHoForm;
import vn.edu.hust.bluemoon.cudan.CanHoRepository;
import vn.edu.hust.bluemoon.cudan.CanHoService;

/**
 * US-001: REST API quản lý căn hộ theo CQRS:
 * - Đọc (GET): đọc thẳng DTO Projection từ CanHoRepository (không tạo Entity, kiểm tra quyền 1 lần tại AOP).
 * - Ghi (POST/PUT): đi qua CanHoService (validation, @Lock, @Version, @Transactional, SSE live).
 */
@RestController
@RequestMapping("/api/can-ho")
public class CanHoApiController {

    private final CanHoRepository canHoRepo;
    private final CanHoService canHoService;
    private final LiveService liveService;
    private final DbGateway db;

    public CanHoApiController(CanHoRepository canHoRepo, CanHoService canHoService,
                              LiveService liveService, DbGateway db) {
        this.canHoRepo = canHoRepo;
        this.canHoService = canHoService;
        this.liveService = liveService;
        this.db = db;
    }

    @GetMapping
    public List<CanHoDto> danhSach(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "100") int size) {
        var pr = PageRequest.of(Math.max(0, page), Math.clamp(size, 1, 200));
        return db.doc(BangDb.CAN_HO, () -> canHoRepo.dsDto(pr));
    }

    @GetMapping("/{id}")
    public CanHoDto chiTiet(@PathVariable Long id) {
        return db.doc(BangDb.CAN_HO, () -> canHoRepo.layDto(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy căn hộ"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CanHoDto them(@RequestBody CanHoForm form) {
        CanHo c = canHoService.tao(form);
        liveService.phat("CAN_HO", "THEM");
        return CanHoDto.tu(c);
    }

    @PutMapping("/{id}")
    public CanHoDto sua(@PathVariable Long id, @RequestBody CanHoForm form) {
        CanHo c = canHoService.capNhat(id, form);
        liveService.phat("CAN_HO", "SUA");
        return CanHoDto.tu(c);
    }
}
