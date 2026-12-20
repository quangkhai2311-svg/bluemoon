package vn.edu.hust.bluemoon.api;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.taikhoan.TaiKhoanCacheService;
import vn.edu.hust.bluemoon.thuphi.*;

/**
 * US-010/US-011 (ghi nộp tiền bắt buộc chống ghi trùng theo maPhien),
 * US-012 (ghi đóng góp tự nguyện theo đợt), và US-013 (dữ liệu giấy xác nhận nộp tiền/đóng góp).
 * Toàn bộ chiều đọc (GET) dùng CQRS DTO Projection trực tiếp qua DbGateway, không nạp JPA Entity vào RAM.
 */
@RestController
@RequestMapping("/api")
public class NopTienDongGopApiController {

    private final NopTienService nopTienService;
    private final DongGopService dongGopService;
    private final KhoanPhaiThuRepository phaiThuRepo;
    private final LanNopRepository lanNopRepo;
    private final DongGopRepository dongGopRepo;
    private final TaiKhoanCacheService taiKhoanCache;
    private final DbGateway db;
    private final LiveService liveService;

    public NopTienDongGopApiController(NopTienService nopTienService, DongGopService dongGopService,
                                       KhoanPhaiThuRepository phaiThuRepo, LanNopRepository lanNopRepo,
                                       DongGopRepository dongGopRepo, TaiKhoanCacheService taiKhoanCache,
                                       DbGateway db, LiveService liveService) {
        this.nopTienService = nopTienService;
        this.dongGopService = dongGopService;
        this.phaiThuRepo = phaiThuRepo;
        this.lanNopRepo = lanNopRepo;
        this.dongGopRepo = dongGopRepo;
        this.taiKhoanCache = taiKhoanCache;
        this.db = db;
        this.liveService = liveService;
    }

    @GetMapping("/nop-tien")
    public List<LanNopDto> lichSuGanDay(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "200") int size) {
        var pr = PageRequest.of(Math.max(0, page), Math.clamp(size, 1, 200));
        return db.doc(BangDb.LAN_NOP, () -> lanNopRepo.lichSuDto(pr));
    }

    @GetMapping("/nop-tien/ho/{hoId}")
    public HoThuPhiDto thuPhiCuaHo(@PathVariable Long hoId) {
        List<PhaiThuDto> phaiThu = db.doc(BangDb.KHOAN_PHAI_THU, () -> phaiThuRepo.dsDtoCuaHo(hoId));
        List<LanNopDto> lanNop = db.doc(BangDb.LAN_NOP, () -> lanNopRepo.cuaHoDto(hoId));
        List<DongGopDto> dongGop = db.doc(BangDb.DONG_GOP, () -> dongGopRepo.cuaHoDto(hoId));
        return new HoThuPhiDto(phaiThu, lanNop, dongGop);
    }

    @PostMapping("/nop-tien")
    @ResponseStatus(HttpStatus.CREATED)
    public KetQuaNopDto ghiNop(@RequestBody NopTienForm form, Principal p) {
        KetQuaGhiNop kq = nopTienService.ghi(form, p.getName());
        if (!kq.ghiTrung()) liveService.phat("NOP_TIEN", "THEM");
        LanNopDto dto = db.doc(BangDb.LAN_NOP, () -> lanNopRepo.layDto(kq.lanNop().getId()))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần nộp"));
        return new KetQuaNopDto(dto, kq.ghiTrung());
    }

    @GetMapping("/nop-tien/{id}")
    public LanNopDto chiTietLanNop(@PathVariable Long id) {
        return db.doc(BangDb.LAN_NOP, () -> lanNopRepo.layDto(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần nộp"));
    }

    @GetMapping("/dong-gop/dot-dang-mo")
    public List<KhoanThuApiController.DotDto> dotDangMo() {
        return dongGopService.dotDangMo().stream().map(KhoanThuApiController.DotDto::tu).toList();
    }

    @GetMapping("/dong-gop/dot/{dotId}")
    public ChiTietDotDto chiTietDot(@PathVariable Long dotId) {
        DotDongGop dot = dongGopService.layDot(dotId);
        List<DongGopDto> ds = db.doc(BangDb.DONG_GOP, () -> dongGopRepo.cuaDotDto(dotId));
        BigDecimal tong = dongGopService.tongCuaDot(dotId);
        return new ChiTietDotDto(KhoanThuApiController.DotDto.tu(dot), tong, ds);
    }

    @PostMapping("/dong-gop")
    @ResponseStatus(HttpStatus.CREATED)
    public KetQuaDongGopDto ghiDongGop(@RequestBody DongGopForm form, Principal p) {
        KetQuaDongGop kq = dongGopService.ghi(form, p.getName());
        if (!kq.ghiTrung()) liveService.phat("DONG_GOP", "THEM");
        DongGopDto dto = db.doc(BangDb.DONG_GOP, () -> dongGopRepo.layDto(kq.dongGop().getId()))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần đóng góp"));
        return new KetQuaDongGopDto(dto, kq.ghiTrung());
    }

    @GetMapping("/xac-nhan/nop-tien/{id}")
    public GiayXacNhanDto xacNhanNopTien(@PathVariable Long id) {
        LanNopDto l = db.doc(BangDb.LAN_NOP, () -> lanNopRepo.layDto(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần nộp"));
        return new GiayXacNhanDto(
                "PT-" + l.id(), "PHI_BAT_BUOC",
                l.maHo(), l.maCanHo(), l.chuHo(),
                l.tenKhoanThu() + " (Kỳ " + l.thang() + "/" + l.nam() + ")",
                l.soTien(), SoTien.bangChu(l.soTien()), l.nguoiNop(), tenNguoiThu(l.nguoiThu()), l.thoiDiem(), l.ghiChu());
    }

    @GetMapping("/xac-nhan/dong-gop/{id}")
    public GiayXacNhanDto xacNhanDongGop(@PathVariable Long id) {
        DongGopDto d = db.doc(BangDb.DONG_GOP, () -> dongGopRepo.layDto(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy lần đóng góp"));
        return new GiayXacNhanDto(
                "DG-" + d.id(), "DONG_GOP_TU_NGUYEN",
                d.maHo(), d.maCanHo(), d.chuHo(),
                d.tenKhoanThu() + " — " + d.tenDot(),
                d.soTien(), SoTien.bangChu(d.soTien()), d.nguoiDong(), tenNguoiThu(d.nguoiThu()), d.thoiDiem(), d.ghiChu());
    }

    private String tenNguoiThu(String tenDangNhap) {
        return taiKhoanCache.lay(tenDangNhap).map(TaiKhoanCacheService.ThongTinXacThuc::hoTen).orElse(tenDangNhap);
    }

    public record HoThuPhiDto(List<PhaiThuDto> phaiThu, List<LanNopDto> lanNop, List<DongGopDto> dongGop) {}

    public record ChiTietDotDto(KhoanThuApiController.DotDto dot, BigDecimal tongTien, List<DongGopDto> dsDongGop) {}

    public record KetQuaNopDto(LanNopDto lanNop, boolean ghiTrung) {}

    public record KetQuaDongGopDto(DongGopDto dongGop, boolean ghiTrung) {}

    public record GiayXacNhanDto(String maPhieu, String loai, String maHo, String maCanHo, String chuHo,
                                 String noiDung, BigDecimal soTien, String soTienBangChu, String nguoiNop, String nguoiThu,
                                 LocalDateTime thoiDiem, String ghiChu) {}
}
