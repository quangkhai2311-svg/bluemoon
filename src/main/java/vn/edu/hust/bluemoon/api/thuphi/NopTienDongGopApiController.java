package vn.edu.hust.bluemoon.api.thuphi;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.api.live.HanhDongLive;
import vn.edu.hust.bluemoon.api.live.LiveService;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.chung.MaGiaoDich;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.chung.XuatExcel;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopDto;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.DotDto;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaDongGop;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaGhiNop;
import vn.edu.hust.bluemoon.thuphi.dto.LanNopDto;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.entity.DongGop;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich;
import vn.edu.hust.bluemoon.thuphi.service.ChungTuService;
import vn.edu.hust.bluemoon.thuphi.service.ChungTuService.GiayXacNhanDto;
import vn.edu.hust.bluemoon.thuphi.service.ChungTuService.KetQuaInDto;
import vn.edu.hust.bluemoon.thuphi.service.DongGopService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;

/**
 * US-010/011 (ghi nộp tiền, chống ghi trùng), US-012 (đóng góp tự nguyện), US-013 (giấy xác nhận giao dịch).
 * Thuần tầng HTTP, ủy quyền toàn bộ truy cập DB xuống NopTienService / DongGopService.
 */
@RestController
@RequestMapping("/api")
public class NopTienDongGopApiController {

    private final NopTienService nopTienService;
    private final DongGopService dongGopService;
    private final ChungTuService chungTuService;
    private final LiveService liveService;

    public NopTienDongGopApiController(NopTienService nopTienService, DongGopService dongGopService,
                                       ChungTuService chungTuService, LiveService liveService) {
        this.nopTienService = nopTienService;
        this.dongGopService = dongGopService;
        this.chungTuService = chungTuService;
        this.liveService = liveService;
    }

    @GetMapping("/nop-tien")
    public List<LanNopDto> lichSuGanDay(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "200") int size) {
        return nopTienService.lichSuDto(PhanTrang.tao(page, size));
    }

    @GetMapping("/nop-tien/ho/{hoId}")
    public HoThuPhiDto thuPhiCuaHo(
            @PathVariable Long hoId,
            @RequestParam(defaultValue = "false") boolean chiPhaiThu) {
        var kq = nopTienService.thuPhiCuaHo(hoId, chiPhaiThu);
        return new HoThuPhiDto(kq.phaiThu(), kq.lanNop(), kq.dongGop());
    }

    @PostMapping("/nop-tien")
    @ResponseStatus(HttpStatus.CREATED)
    public KetQuaNopDto ghiNop(@RequestBody NopTienForm form, Principal p) {
        KetQuaGhiNop kq = nopTienService.ghi(form, p.getName());
        if (!kq.ghiTrung()) liveService.phat(LanNop.class, HanhDongLive.THEM);
        LanNopDto dto = nopTienService.layLanNopDto(kq.lanNop().getId());
        return new KetQuaNopDto(dto, kq.ghiTrung());
    }

    @GetMapping("/nop-tien/{id}")
    public LanNopDto chiTietLanNop(@PathVariable Long id) {
        return nopTienService.layLanNopDto(id);
    }

    @PostMapping("/nop-tien/{id}/huy")
    public LanNopDto huyLanNop(@PathVariable Long id, @RequestBody HuyGiaoDichForm form, Principal p) {
        LanNopDto dto = nopTienService.huy(id, form, p.getName());
        liveService.phat(LanNop.class, HanhDongLive.SUA);
        return dto;
    }

    @PostMapping("/nop-tien/{id}/dieu-chinh")
    public LanNopDto dieuChinhLanNop(@PathVariable Long id, @RequestBody DieuChinhGiaoDichForm form, Principal p) {
        LanNopDto dto = nopTienService.dieuChinh(id, form, p.getName());
        liveService.phat(LanNop.class, HanhDongLive.SUA);
        return dto;
    }

    @GetMapping("/dong-gop/dot-dang-mo")
    public List<DotDto> dotDangMo() {
        return dongGopService.dotDangMo().stream().map(DotDto::tu).toList();
    }

    @GetMapping("/dong-gop/dot/{dotId}")
    public ChiTietDotDto chiTietDot(@PathVariable Long dotId) {
        var ct = dongGopService.chiTietDot(dotId);
        return new ChiTietDotDto(DotDto.tu(ct.dot()), ct.tong(), ct.ds());
    }

    @GetMapping("/dong-gop/dot/{dotId}/xuat")
    @YeuCauQuyen(xuat = DongGop.class)
    public void xuatExcelDot(@PathVariable Long dotId, HttpServletResponse response) throws IOException {
        var ct = dongGopService.chiTietDot(dotId);
        String ten = "dong-gop-dot-" + dotId + ".xlsx";
        response.setContentType(XuatExcel.KIEU_NOI_DUNG);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(ten).build().toString());
        List<String> cot = List.of("Mã GD", "Thời điểm", "Mã hộ", "Căn hộ", "Chủ hộ", "Người đóng",
                "Hình thức", "Số tiền (đồng)", "Trạng thái", "Ghi chú / Lý do hủy");
        XuatExcel.ghiStream(response.getOutputStream(), "Đóng góp tự nguyện", cot, writer -> {
            for (DongGopDto d : ct.ds()) {
                TrangThaiGiaoDich trangThai = TrangThaiGiaoDich.valueOf(d.trangThai());
                writer.ghi(List.of(
                        MaGiaoDich.dongGop(d.id()),
                        d.thoiDiem() == null ? "" : d.thoiDiem().toString(),
                        d.maHo(), d.maCanHo(), d.chuHo(),
                        d.nguoiDong() == null ? "" : d.nguoiDong(),
                        d.tenHinhThuc(),
                        d.soTien(),
                        trangThai.getTen(),
                        trangThai == TrangThaiGiaoDich.DA_HUY ? (d.lyDoHuy() == null ? "" : d.lyDoHuy()) : (d.ghiChu() == null ? "" : d.ghiChu())));
            }
            writer.ghi(List.of("Tổng thực thu hợp lệ", "", "", "", "", "", "", ct.tong(), "", ""));
        });
    }

    @PostMapping("/dong-gop")
    @ResponseStatus(HttpStatus.CREATED)
    public KetQuaDongGopDto ghiDongGop(@RequestBody DongGopForm form, Principal p) {
        KetQuaDongGop kq = dongGopService.ghi(form, p.getName());
        if (!kq.ghiTrung()) liveService.phat(DongGop.class, HanhDongLive.THEM);
        DongGopDto dto = dongGopService.layDongGopDto(kq.dongGop().getId());
        return new KetQuaDongGopDto(dto, kq.ghiTrung());
    }

    @PostMapping("/dong-gop/{id}/huy")
    public DongGopDto huyDongGop(@PathVariable Long id, @RequestBody HuyGiaoDichForm form, Principal p) {
        DongGopDto dto = dongGopService.huy(id, form, p.getName());
        liveService.phat(DongGop.class, HanhDongLive.SUA);
        return dto;
    }

    @GetMapping("/xac-nhan/nop-tien/{id}")
    public GiayXacNhanDto xacNhanNopTien(@PathVariable Long id) {
        return chungTuService.xacNhanNopTien(id);
    }

    @PostMapping("/xac-nhan/nop-tien/{id}/in")
    public KetQuaInDto inXacNhanNopTien(@PathVariable Long id) {
        return chungTuService.inXacNhanNopTien(id);
    }

    @GetMapping("/xac-nhan/dong-gop/{id}")
    public GiayXacNhanDto xacNhanDongGop(@PathVariable Long id) {
        return chungTuService.xacNhanDongGop(id);
    }

    @PostMapping("/xac-nhan/dong-gop/{id}/in")
    public KetQuaInDto inXacNhanDongGop(@PathVariable Long id) {
        return chungTuService.inXacNhanDongGop(id);
    }

    public record HoThuPhiDto(List<PhaiThuDto> phaiThu, List<LanNopDto> lanNop, List<DongGopDto> dongGop) {}

    public record KetQuaNopDto(LanNopDto lanNop, boolean ghiTrung) {}

    public record ChiTietDotDto(DotDto dot, BigDecimal tong, List<DongGopDto> ds) {}

    public record KetQuaDongGopDto(DongGopDto dongGop, boolean ghiTrung) {}

}
