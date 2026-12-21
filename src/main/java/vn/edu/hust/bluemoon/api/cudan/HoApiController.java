package vn.edu.hust.bluemoon.api.cudan;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.api.live.HanhDongLive;
import vn.edu.hust.bluemoon.api.live.LiveService;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.cudan.dto.ChuyenDiForm;
import vn.edu.hust.bluemoon.cudan.dto.HoDto;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.dto.NhanKhauForm;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;

/**
 * US-002, US-003 (tìm/sửa), US-004 (nhân khẩu), US-005 (chuyển đến/đi).
 * Thuần tầng HTTP, ủy quyền toàn bộ truy cập DB xuống HoService / NhanKhauService.
 */
@RestController
@RequestMapping("/api/ho")
public class HoApiController {

    private final HoService hoService;
    private final NhanKhauService nhanKhauService;
    private final LiveService liveService;

    public HoApiController(HoService hoService, NhanKhauService nhanKhauService, LiveService liveService) {
        this.hoService = hoService;
        this.nhanKhauService = nhanKhauService;
        this.liveService = liveService;
    }

    @GetMapping
    public List<HoDto> danhSach(
            @RequestParam(defaultValue = "CHUA") HoService.KieuTim kieu,
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "100") int size) {
        return hoService.dsDto(kieu, q, PhanTrang.tao(page, size));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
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
        liveService.phat(Ho.class, HanhDongLive.THEM);
        return HoDto.tu(ho);
    }

    @PutMapping("/{id}")
    public HoDto sua(@PathVariable Long id, @RequestBody HoForm form) {
        Ho ho = hoService.capNhat(id, form);
        liveService.phat(Ho.class, HanhDongLive.SUA);
        return HoDto.tu(ho);
    }

    @PostMapping("/{id}/nhan-khau")
    @ResponseStatus(HttpStatus.CREATED)
    public NhanKhauDto themNhanKhau(@PathVariable Long id, @RequestBody NhanKhauForm form, Principal p) {
        NhanKhau nk = nhanKhauService.them(id, form, p.getName());
        liveService.phat(NhanKhau.class, HanhDongLive.THEM);
        return NhanKhauDto.tu(nk);
    }

    @PostMapping("/{id}/chuyen-den")
    @ResponseStatus(HttpStatus.CREATED)
    public NhanKhauDto chuyenDen(@PathVariable Long id, @RequestBody NhanKhauForm form, Principal p) {
        NhanKhau nk = nhanKhauService.chuyenDen(id, form, p.getName());
        liveService.phat(NhanKhau.class, HanhDongLive.CHUYEN_DEN);
        return NhanKhauDto.tu(nk);
    }

    @PostMapping("/{id}/nhan-khau/{nhanKhauId}/chuyen-di")
    public NhanKhauDto chuyenDi(@PathVariable Long id, @PathVariable Long nhanKhauId,
                                @RequestBody ChuyenDiForm form, Principal p) {
        NhanKhau nk = nhanKhauService.chuyenDi(id, nhanKhauId, form, p.getName());
        liveService.phat(NhanKhau.class, HanhDongLive.CHUYEN_DI);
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
