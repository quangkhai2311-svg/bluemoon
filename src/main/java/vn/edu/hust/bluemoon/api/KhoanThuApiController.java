package vn.edu.hust.bluemoon.api;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.thuphi.*;

/**
 * US-008 (khoản thu, đợt đóng góp) và US-009 (lập kỳ thu, lập lại kỳ thu theo lô 200 hộ).
 * Bảng phải thu theo kỳ (GET /api/ky-thu/{id}) đọc thẳng CQRS PhaiThuDto, không nạp Entity vào RAM.
 */
@RestController
@RequestMapping("/api")
public class KhoanThuApiController {

    private final KhoanThuService khoanThuService;
    private final KyThuService kyThuService;
    private final KhoanPhaiThuRepository phaiThuRepo;
    private final DbGateway db;
    private final LiveService liveService;

    public KhoanThuApiController(KhoanThuService khoanThuService, KyThuService kyThuService,
                                 KhoanPhaiThuRepository phaiThuRepo, DbGateway db, LiveService liveService) {
        this.khoanThuService = khoanThuService;
        this.kyThuService = kyThuService;
        this.phaiThuRepo = phaiThuRepo;
        this.db = db;
        this.liveService = liveService;
    }

    @GetMapping("/khoan-thu")
    public List<KhoanThuDto> danhSach() {
        return khoanThuService.danhSach().stream().map(KhoanThuDto::tu).toList();
    }

    @PostMapping("/khoan-thu")
    @ResponseStatus(HttpStatus.CREATED)
    public KhoanThuDto tao(@RequestBody KhoanThuForm form, Principal p) {
        KhoanThu k = khoanThuService.tao(form, p.getName());
        liveService.phat("KHOAN_THU", "THEM");
        return KhoanThuDto.tu(k);
    }

    @GetMapping("/khoan-thu/{id}")
    public ChiTietKhoanThuDto chiTiet(@PathVariable Long id) {
        KhoanThu k = khoanThuService.lay(id);
        List<KyThuDto> dsKy = k.isBatBuoc() ? kyThuService.dsKy(id).stream().map(KyThuDto::tu).toList() : List.of();
        List<DotDto> dsDot = k.isBatBuoc() ? List.of() : khoanThuService.dsDot(id).stream().map(DotDto::tu).toList();
        return new ChiTietKhoanThuDto(KhoanThuDto.tu(k), dsKy, dsDot);
    }

    @PostMapping("/khoan-thu/{id}/dot")
    @ResponseStatus(HttpStatus.CREATED)
    public DotDto moDot(@PathVariable Long id, @RequestBody DotDongGopForm form, Principal p) {
        DotDongGop dot = khoanThuService.moDot(id, form, p.getName());
        liveService.phat("DOT_DONG_GOP", "THEM");
        return DotDto.tu(dot);
    }

    @PostMapping("/khoan-thu/{id}/ky")
    @ResponseStatus(HttpStatus.CREATED)
    public KetQuaLapKyDto lapKy(@PathVariable Long id, @RequestBody KyThuForm form, Principal p) {
        KetQuaLapKy kq = kyThuService.lapKy(id, form, p.getName());
        liveService.phat("KY_THU", "LAP_KY");
        return KetQuaLapKyDto.tu(kq);
    }

    @GetMapping("/ky-thu/{id}")
    public ChiTietKyThuDto chiTietKy(@PathVariable Long id) {
        KyThu ky = kyThuService.lay(id);
        List<PhaiThuDto> ds = db.doc(BangDb.KHOAN_PHAI_THU, () -> phaiThuRepo.dsDtoTheoKy(id));
        return new ChiTietKyThuDto(KyThuDto.tu(ky), ds);
    }

    @PostMapping("/ky-thu/{id}/lap-lai")
    public KetQuaLapKyDto lapLai(@PathVariable Long id) {
        KetQuaLapKy kq = kyThuService.lapLai(id);
        liveService.phat("KY_THU", "LAP_LAI");
        return KetQuaLapKyDto.tu(kq);
    }

    public record KhoanThuDto(Long id, String maKhoanThu, String tenKhoanThu, String loai, String tenLoai,
                              String cachTinh, String tenCachTinh, BigDecimal donGia, String ghiChu,
                              String nguoiTao, LocalDateTime thoiDiemTao) {
        static KhoanThuDto tu(KhoanThu k) {
            return new KhoanThuDto(k.getId(), k.getMaKhoanThu(), k.getTenKhoanThu(),
                    k.getLoai().name(), k.getLoai().getTen(),
                    k.getCachTinh() == null ? null : k.getCachTinh().name(),
                    k.getCachTinh() == null ? null : k.getCachTinh().getTen(),
                    k.getDonGia(), k.getGhiChu(), k.getNguoiTao(), k.getThoiDiemTao());
        }
    }

    public record KyThuDto(Long id, Long khoanThuId, String maKhoanThu, String tenKhoanThu, int nam, int thang,
                           String cachTinh, BigDecimal donGia, LocalDate hanNop, String nguoiLap, LocalDateTime thoiDiemLap) {
        static KyThuDto tu(KyThu ky) {
            return new KyThuDto(ky.getId(), ky.getKhoanThu().getId(), ky.getKhoanThu().getMaKhoanThu(),
                    ky.getKhoanThu().getTenKhoanThu(), ky.getNam(), ky.getThang(),
                    ky.getCachTinh().name(), ky.getDonGia(), ky.getHanNop(), ky.getNguoiLap(), ky.getThoiDiemLap());
        }
    }

    public record DotDto(Long id, Long khoanThuId, String maKhoanThu, String tenKhoanThu, String tenDot,
                         LocalDate ngayBatDau, LocalDate ngayKetThuc, String nguoiMo) {
        static DotDto tu(DotDongGop d) {
            return new DotDto(d.getId(), d.getKhoanThu().getId(), d.getKhoanThu().getMaKhoanThu(),
                    d.getKhoanThu().getTenKhoanThu(), d.getTenDot(), d.getNgayBatDau(), d.getNgayKetThuc(), d.getNguoiMo());
        }
    }

    public record ChiTietKhoanThuDto(KhoanThuDto khoanThu, List<KyThuDto> dsKy, List<DotDto> dsDot) {}

    public record ChiTietKyThuDto(KyThuDto kyThu, List<PhaiThuDto> dsPhaiThu) {}

    public record KetQuaLapKyDto(KyThuDto kyThu, boolean kyMoi, int lapMoi, int chuaLapDuoc, int giuNguyen) {
        static KetQuaLapKyDto tu(KetQuaLapKy kq) {
            return new KetQuaLapKyDto(KyThuDto.tu(kq.kyThu()), kq.kyMoi(), kq.soLapMoi(), kq.soChuaLapDuoc(), kq.soDaCo());
        }
    }
}
