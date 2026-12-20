package vn.edu.hust.bluemoon.api;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.cudan.*;

/**
 * US-002, US-003 (tìm/sửa), US-004 (nhân khẩu), US-005 (chuyển đến/đi):
 * - Đọc danh sách hộ (GET /api/ho): CQRS Read trực tiếp sang HoDto Projection từ HoRepository.
 * - Ghi (POST/PUT): đi qua HoService / NhanKhauService (@Lock, @Version, @Transactional).
 */
@RestController
@RequestMapping("/api/ho")
public class HoApiController {

    private final HoRepository hoRepo;
    private final HoService hoService;
    private final NhanKhauService nhanKhauService;
    private final LiveService liveService;
    private final DbGateway db;

    public HoApiController(HoRepository hoRepo, HoService hoService,
                           NhanKhauService nhanKhauService, LiveService liveService, DbGateway db) {
        this.hoRepo = hoRepo;
        this.hoService = hoService;
        this.nhanKhauService = nhanKhauService;
        this.liveService = liveService;
        this.db = db;
    }

    @GetMapping
    public List<HoDto> danhSach(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "100") int size) {
        var pr = PageRequest.of(Math.max(0, page), Math.clamp(size, 1, 200));
        String tuKhoa = KiemTra.chuanHoa(q);
        return db.doc(BangDb.HO, () -> tuKhoa == null ? hoRepo.dsDto(pr) : hoRepo.timKiemDto(KiemTra.mauChua(tuKhoa), pr));
    }

    @GetMapping("/{id}")
    public ChiTietHoDto chiTiet(@PathVariable Long id) {
        Ho ho = hoService.lay(id);
        List<NhanKhauDto> dangO = nhanKhauService.dangO(id).stream().map(NhanKhauDto::tu).toList();
        List<BienDongDto> lichSu = nhanKhauService.lichSu(id).stream().map(BienDongDto::tu).toList();
        return new ChiTietHoDto(HoDto.tu(ho), dangO, lichSu);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HoDto them(@RequestBody HoForm form) {
        Ho ho = hoService.tao(form);
        liveService.phat("HO", "THEM");
        return HoDto.tu(ho);
    }

    @PutMapping("/{id}")
    public HoDto sua(@PathVariable Long id, @RequestBody HoForm form) {
        Ho ho = hoService.capNhat(id, form);
        liveService.phat("HO", "SUA");
        return HoDto.tu(ho);
    }

    @PostMapping("/{id}/nhan-khau")
    @ResponseStatus(HttpStatus.CREATED)
    public NhanKhauDto themNhanKhau(@PathVariable Long id, @RequestBody NhanKhauForm form, Principal p) {
        NhanKhau nk = nhanKhauService.them(id, form, p.getName());
        liveService.phat("NHAN_KHAU", "THEM");
        return NhanKhauDto.tu(nk);
    }

    @PostMapping("/{id}/chuyen-den")
    @ResponseStatus(HttpStatus.CREATED)
    public NhanKhauDto chuyenDen(@PathVariable Long id, @RequestBody NhanKhauForm form, Principal p) {
        NhanKhau nk = nhanKhauService.chuyenDen(id, form, p.getName());
        liveService.phat("NHAN_KHAU", "CHUYEN_DEN");
        return NhanKhauDto.tu(nk);
    }

    @PostMapping("/{id}/nhan-khau/{nhanKhauId}/chuyen-di")
    public NhanKhauDto chuyenDi(@PathVariable Long id, @PathVariable Long nhanKhauId,
                                @RequestBody ChuyenDiForm form, Principal p) {
        NhanKhau nk = nhanKhauService.chuyenDi(id, nhanKhauId, form, p.getName());
        liveService.phat("NHAN_KHAU", "CHUYEN_DI");
        return NhanKhauDto.tu(nk);
    }

    public record NhanKhauDto(Long id, String maNhanKhau, String hoTen, LocalDate ngaySinh,
                              String gioiTinh, String tenGioiTinh, String soCccd, String quanHeChuHo, String trangThai) {
        static NhanKhauDto tu(NhanKhau n) {
            return new NhanKhauDto(n.getId(), n.getMaNhanKhau(), n.getHoTen(), n.getNgaySinh(),
                    n.getGioiTinh() == null ? null : n.getGioiTinh().name(),
                    n.getGioiTinh() == null ? null : n.getGioiTinh().getTen(),
                    n.getSoCccd(), n.getQuanHeChuHo(), n.getTrangThai().name());
        }
    }

    public record BienDongDto(Long id, String maNhanKhau, String hoTen, String loai, String tenLoai,
                              LocalDate ngayHieuLuc, String diaDiem, String nguoiGhi, LocalDateTime thoiDiemGhi) {
        static BienDongDto tu(BienDong b) {
            return new BienDongDto(b.getId(), b.getNhanKhau().getMaNhanKhau(), b.getNhanKhau().getHoTen(),
                    b.getLoai().name(), b.getLoai().getTen(), b.getNgayHieuLuc(), b.getDiaDiem(),
                    b.getNguoiGhi(), b.getThoiDiemGhi());
        }
    }

    public record ChiTietHoDto(HoDto ho, List<NhanKhauDto> dangO, List<BienDongDto> lichSu) {}
}
