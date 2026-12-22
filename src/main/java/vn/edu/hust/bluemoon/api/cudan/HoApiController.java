package vn.edu.hust.bluemoon.api.cudan;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.api.ExcelHttp;
import vn.edu.hust.bluemoon.api.live.HanhDongLive;
import vn.edu.hust.bluemoon.api.live.LiveService;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.cudan.dto.ChuyenDiForm;
import vn.edu.hust.bluemoon.cudan.dto.DoiChuHoForm;
import vn.edu.hust.bluemoon.cudan.dto.DongHoForm;
import vn.edu.hust.bluemoon.cudan.dto.HoDto;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.dto.HoXuatDto;
import vn.edu.hust.bluemoon.cudan.dto.NhanKhauForm;
import vn.edu.hust.bluemoon.cudan.dto.TachHoForm;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.service.BienDongHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.cudan.service.QuyenXemCccd;

/**
 * US-002, US-003 (tìm/sửa), US-004 (nhân khẩu), US-005 (chuyển đến/đi).
 * Thuần tầng HTTP, ủy quyền toàn bộ truy cập DB xuống HoService / NhanKhauService.
 */
@RestController
@RequestMapping("/api/ho")
public class HoApiController {

    private final HoService hoService;
    private final NhanKhauService nhanKhauService;
    private final BienDongHoService bienDongHoService;
    private final LiveService liveService;
    private final QuyenXemCccd quyenXemCccd;
    private final Clock clock;

    public HoApiController(HoService hoService, NhanKhauService nhanKhauService,
                           BienDongHoService bienDongHoService, LiveService liveService,
                           QuyenXemCccd quyenXemCccd, Clock clock) {
        this.hoService = hoService;
        this.nhanKhauService = nhanKhauService;
        this.bienDongHoService = bienDongHoService;
        this.liveService = liveService;
        this.quyenXemCccd = quyenXemCccd;
        this.clock = clock;
    }

    @GetMapping
    public List<HoDto> danhSach(
            @RequestParam(defaultValue = "CHUA") HoService.KieuTim kieu,
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "100") int size) {
        return hoService.dsDto(kieu, q, PhanTrang.tao(page, size));
    }

    @GetMapping("/xuat")
    @YeuCauQuyen(doc = Ho.class, xuat = NhanKhau.class)
    public void xuatExcel(@RequestParam(defaultValue = "CHUA") HoService.KieuTim kieu,
                          @RequestParam(name = "q", required = false) String q,
                          HttpServletResponse response) throws IOException {
        String ten = "danh-sach-ho-" + LocalDate.now(clock).format(DateTimeFormatter.BASIC_ISO_DATE) + ".xlsx";
        ExcelHttp.ghi(response, ten, "Hộ", HoXuatDto.COT, writer ->
                hoService.duyetXuat(kieu, q, h -> writer.ghi(h.giaTriExcel())));
    }

    @GetMapping("/{id}")
    public ChiTietHoDto chiTiet(@PathVariable Long id) {
        HoService.ChiTietHo ct = hoService.chiTiet(id);
        return new ChiTietHoDto(
                HoDto.tu(ct.ho()),
                ct.dangO().stream().map(this::dto).toList(),
                ct.lichSu().stream().map(BienDongDto::tu).toList());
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

    @PostMapping("/{id}/chu-ho")
    public HoDto doiChuHo(@PathVariable Long id, @RequestBody DoiChuHoForm form) {
        Ho ho = bienDongHoService.doiChuHo(id, form);
        liveService.phat(Ho.class, HanhDongLive.SUA);
        return HoDto.tu(ho);
    }

    /** Trả hộ mới vừa tách ra. */
    @PostMapping("/{id}/tach")
    @ResponseStatus(HttpStatus.CREATED)
    public HoDto tachHo(@PathVariable Long id, @RequestBody TachHoForm form, Principal p) {
        Ho ho = bienDongHoService.tachHo(id, form, p.getName());
        liveService.phat(Ho.class, HanhDongLive.THEM);
        return HoDto.tu(ho);
    }

    @PostMapping("/{id}/dong")
    public HoDto dongHo(@PathVariable Long id, @RequestBody DongHoForm form, Principal p) {
        Ho ho = bienDongHoService.dongHo(id, form, p.getName());
        liveService.phat(Ho.class, HanhDongLive.SUA);
        return HoDto.tu(ho);
    }

    @PostMapping("/{id}/nhan-khau")
    @ResponseStatus(HttpStatus.CREATED)
    public NhanKhauDto themNhanKhau(@PathVariable Long id, @RequestBody NhanKhauForm form, Principal p) {
        NhanKhau nk = nhanKhauService.them(id, form, p.getName());
        liveService.phat(NhanKhau.class, HanhDongLive.THEM);
        return dto(nk);
    }

    @PutMapping("/{id}/nhan-khau/{nhanKhauId}")
    public NhanKhauDto suaNhanKhau(@PathVariable Long id, @PathVariable Long nhanKhauId, @RequestBody NhanKhauForm form) {
        NhanKhau nk = nhanKhauService.sua(id, nhanKhauId, form);
        liveService.phat(NhanKhau.class, HanhDongLive.SUA);
        return dto(nk);
    }

    @PostMapping("/{id}/chuyen-den")
    @ResponseStatus(HttpStatus.CREATED)
    public NhanKhauDto chuyenDen(@PathVariable Long id, @RequestBody NhanKhauForm form, Principal p) {
        NhanKhau nk = nhanKhauService.chuyenDen(id, form, p.getName());
        liveService.phat(NhanKhau.class, HanhDongLive.CHUYEN_DEN);
        return dto(nk);
    }

    @PostMapping("/{id}/nhan-khau/{nhanKhauId}/chuyen-di")
    public NhanKhauDto chuyenDi(@PathVariable Long id, @PathVariable Long nhanKhauId,
                                @RequestBody ChuyenDiForm form, Principal p) {
        NhanKhau nk = nhanKhauService.chuyenDi(id, nhanKhauId, form, p.getName());
        liveService.phat(NhanKhau.class, HanhDongLive.CHUYEN_DI);
        return dto(nk);
    }

    private NhanKhauDto dto(NhanKhau n) {
        return NhanKhauDto.tu(n, quyenXemCccd.duoc());
    }

    public record NhanKhauDto(Long id, String maNhanKhau, String hoTen, LocalDate ngaySinh,
                              String gioiTinh, String tenGioiTinh, String soCccd, String quanHeChuHo, String trangThai,
                              Long phienBan) {
        static NhanKhauDto tu(NhanKhau n, boolean hienCccd) {
            return new NhanKhauDto(n.getId(), n.getMaNhanKhau(), n.getHoTen(), n.getNgaySinh(),
                    n.getGioiTinh() == null ? null : n.getGioiTinh().name(),
                    n.getGioiTinh() == null ? null : n.getGioiTinh().getTen(),
                    hienCccd ? n.getSoCccd() : null, n.getQuanHeChuHo(), n.getTrangThai().name(), n.getPhienBan());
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
