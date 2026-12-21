package vn.edu.hust.bluemoon.api.thuphi;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.api.live.HanhDongLive;
import vn.edu.hust.bluemoon.api.live.LiveService;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopDto;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopForm;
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
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public HoThuPhiDto thuPhiCuaHo(
            @PathVariable Long hoId,
            @RequestParam(defaultValue = "false") boolean chiPhaiThu) {
        List<PhaiThuDto> phaiThu = nopTienService.phaiThuDtoCuaHo(hoId);
        if (chiPhaiThu) {
            return new HoThuPhiDto(phaiThu, List.of(), List.of());
        }
        List<LanNopDto> lanNop = nopTienService.lanNopDtoCuaHo(hoId);
        List<DongGopDto> dongGop = dongGopService.dongGopDtoCuaHo(hoId);
        return new HoThuPhiDto(phaiThu, lanNop, dongGop);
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

    @GetMapping("/dong-gop/dot-dang-mo")
    public List<KhoanThuApiController.DotDto> dotDangMo() {
        return dongGopService.dotDangMo().stream().map(KhoanThuApiController.DotDto::tu).toList();
    }

    @GetMapping("/dong-gop/dot/{dotId}")
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChiTietDotDto chiTietDot(@PathVariable Long dotId) {
        DotDongGop dot = dongGopService.layDot(dotId);
        List<DongGopDto> ds = dongGopService.cuaDotDto(dotId);
        // Tính tổng trực tiếp từ chính snapshot ds vừa đọc: 0 race condition, bớt 1 truy vấn DB
        BigDecimal tong = ds.stream().map(DongGopDto::soTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ChiTietDotDto(KhoanThuApiController.DotDto.tu(dot), tong, ds);
    }

    @PostMapping("/dong-gop")
    @ResponseStatus(HttpStatus.CREATED)
    public KetQuaDongGopDto ghiDongGop(@RequestBody DongGopForm form, Principal p) {
        KetQuaDongGop kq = dongGopService.ghi(form, p.getName());
        if (!kq.ghiTrung()) liveService.phat(DongGop.class, HanhDongLive.THEM);
        DongGopDto dto = dongGopService.layDongGopDto(kq.dongGop().getId());
        return new KetQuaDongGopDto(dto, kq.ghiTrung());
    }

    @GetMapping("/xac-nhan/nop-tien/{id}")
    public GiayXacNhanDto xacNhanNopTien(@PathVariable Long id) {
        LanNopDto l = nopTienService.layLanNopDto(id);
        return new GiayXacNhanDto(
                MaGiaoDich.phieuThu(l.id()), MaGiaoDich.nopTien(l.id()), "PHI_BAT_BUOC",
                l.maHo(), l.maCanHo(), l.chuHo(),
                l.tenKhoanThu() + " (Kỳ " + l.thang() + "/" + l.nam() + ")",
                l.soTien(), SoTien.bangChuTrenPhieu(l.soTien()), l.nguoiNop(),
                tenNguoiThu(l.tenNguoiThu(), l.nguoiThu()), l.thoiDiem(), l.ghiChu());
    }

    @GetMapping("/xac-nhan/dong-gop/{id}")
    public GiayXacNhanDto xacNhanDongGop(@PathVariable Long id) {
        DongGopDto d = dongGopService.layDongGopDto(id);
        return new GiayXacNhanDto(
                MaGiaoDich.phieuDongGop(d.id()), MaGiaoDich.dongGop(d.id()), "DONG_GOP_TU_NGUYEN",
                d.maHo(), d.maCanHo(), d.chuHo(),
                d.tenKhoanThu() + " — " + d.tenDot(),
                d.soTien(), SoTien.bangChuTrenPhieu(d.soTien()), d.nguoiDong(),
                tenNguoiThu(d.tenNguoiThu(), d.nguoiThu()), d.thoiDiem(), d.ghiChu());
    }

    private String tenNguoiThu(String tenDaLuu, String tenDangNhap) {
        if (tenDaLuu != null) return tenDaLuu;
        return taiKhoanCache.lay(tenDangNhap).map(TaiKhoanCacheService.ThongTinXacThuc::hoTen).orElse(tenDangNhap);
    }

    public record HoThuPhiDto(List<PhaiThuDto> phaiThu, List<LanNopDto> lanNop, List<DongGopDto> dongGop) {}

    public record KetQuaNopDto(LanNopDto lanNop, boolean ghiTrung) {}

    public record ChiTietDotDto(KhoanThuApiController.DotDto dot, BigDecimal tong, List<DongGopDto> ds) {}

    public record KetQuaDongGopDto(DongGopDto dongGop, boolean ghiTrung) {}

    public record GiayXacNhanDto(String maPhieu, String maGiaoDich, String loai, String maHo, String maCanHo,
                                 String chuHo, String noiDung, BigDecimal soTien, String soTienBangChu, String nguoiNop,
                                 String nguoiThu, LocalDateTime thoiDiem, String ghiChu) {}
}
