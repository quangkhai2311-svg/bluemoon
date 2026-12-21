package vn.edu.hust.bluemoon.api.thuphi;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.api.live.HanhDongLive;
import vn.edu.hust.bluemoon.api.live.LiveService;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.chung.XuatExcel;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopDto;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaDongGop;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaGhiNop;
import vn.edu.hust.bluemoon.thuphi.dto.LanNopDto;
import vn.edu.hust.bluemoon.thuphi.dto.MaGiaoDich;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.entity.DongGop;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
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
    private final TaiKhoanCacheService taiKhoanCache;
    private final LiveService liveService;

    public NopTienDongGopApiController(NopTienService nopTienService, DongGopService dongGopService,
                                       TaiKhoanCacheService taiKhoanCache, LiveService liveService) {
        this.nopTienService = nopTienService;
        this.dongGopService = dongGopService;
        this.taiKhoanCache = taiKhoanCache;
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
    public List<KhoanThuApiController.DotDto> dotDangMo() {
        return dongGopService.dotDangMo().stream().map(KhoanThuApiController.DotDto::tu).toList();
    }

    @GetMapping("/dong-gop/dot/{dotId}")
    public ChiTietDotDto chiTietDot(@PathVariable Long dotId) {
        var ct = dongGopService.chiTietDot(dotId);
        return new ChiTietDotDto(KhoanThuApiController.DotDto.tu(ct.dot()), ct.tong(), ct.ds());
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
                boolean daHuy = "DA_HUY".equals(d.trangThai());
                writer.ghi(List.of(
                        MaGiaoDich.dongGop(d.id()),
                        d.thoiDiem() == null ? "" : d.thoiDiem().toString(),
                        d.maHo(), d.maCanHo(), d.chuHo(),
                        d.nguoiDong() == null ? "" : d.nguoiDong(),
                        d.tenHinhThuc(),
                        d.soTien(),
                        daHuy ? "Đã hủy" : "Hợp lệ",
                        daHuy ? (d.lyDoHuy() == null ? "" : d.lyDoHuy()) : (d.ghiChu() == null ? "" : d.ghiChu())));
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
        LanNopDto l = nopTienService.layLanNopDto(id);
        return new GiayXacNhanDto(
                MaGiaoDich.phieuThu(l.id()), MaGiaoDich.nopTien(l.id()), "PHI_BAT_BUOC",
                l.maHo(), l.maCanHo(), l.chuHo(),
                l.tenKhoanThu() + " (Kỳ " + l.thang() + "/" + l.nam() + ")",
                l.soTien(), SoTien.bangChuTrenPhieu(l.soTien()), l.nguoiNop(),
                tenNguoiThu(l.tenNguoiThu(), l.nguoiThu()), l.thoiDiem(), l.ghiChu(),
                l.hinhThuc(), l.tenHinhThuc(), l.trangThai(), l.lyDoHuy(), l.soLanIn(), l.soLanIn() > 1);
    }

    @PostMapping("/xac-nhan/nop-tien/{id}/in")
    public KetQuaInDto inXacNhanNopTien(@PathVariable Long id) {
        int soLanIn = nopTienService.danhDauDaIn(id);
        return new KetQuaInDto(soLanIn, soLanIn > 1);
    }

    @GetMapping("/xac-nhan/dong-gop/{id}")
    public GiayXacNhanDto xacNhanDongGop(@PathVariable Long id) {
        DongGopDto d = dongGopService.layDongGopDto(id);
        return new GiayXacNhanDto(
                MaGiaoDich.phieuDongGop(d.id()), MaGiaoDich.dongGop(d.id()), "DONG_GOP_TU_NGUYEN",
                d.maHo(), d.maCanHo(), d.chuHo(),
                d.tenKhoanThu() + " — " + d.tenDot(),
                d.soTien(), SoTien.bangChuTrenPhieu(d.soTien()), d.nguoiDong(),
                tenNguoiThu(d.tenNguoiThu(), d.nguoiThu()), d.thoiDiem(), d.ghiChu(),
                d.hinhThuc(), d.tenHinhThuc(), d.trangThai(), d.lyDoHuy(), d.soLanIn(), d.soLanIn() > 1);
    }

    @PostMapping("/xac-nhan/dong-gop/{id}/in")
    public KetQuaInDto inXacNhanDongGop(@PathVariable Long id) {
        int soLanIn = dongGopService.danhDauDaIn(id);
        return new KetQuaInDto(soLanIn, soLanIn > 1);
    }

    private String tenNguoiThu(String tenDaLuu, String tenDangNhap) {
        if (tenDaLuu != null) return tenDaLuu;
        return taiKhoanCache.lay(tenDangNhap).map(TaiKhoanCacheService.ThongTinXacThuc::hoTen).orElse(tenDangNhap);
    }

    public record HoThuPhiDto(List<PhaiThuDto> phaiThu, List<LanNopDto> lanNop, List<DongGopDto> dongGop) {}

    public record KetQuaNopDto(LanNopDto lanNop, boolean ghiTrung) {}

    public record ChiTietDotDto(KhoanThuApiController.DotDto dot, BigDecimal tong, List<DongGopDto> ds) {}

    public record KetQuaDongGopDto(DongGopDto dongGop, boolean ghiTrung) {}

    public record KetQuaInDto(int soLanIn, boolean laBanSao) {}

    public record GiayXacNhanDto(String maPhieu, String maGiaoDich, String loai, String maHo, String maCanHo,
                                 String chuHo, String noiDung, BigDecimal soTien, String soTienBangChu, String nguoiNop,
                                 String nguoiThu, LocalDateTime thoiDiem, String ghiChu,
                                 String hinhThuc, String tenHinhThuc, String trangThai, String lyDoHuy,
                                 int soLanIn, boolean laBanSao) {}
}
