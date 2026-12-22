package vn.edu.hust.bluemoon.api.thuphi;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.api.live.HanhDongLive;
import vn.edu.hust.bluemoon.api.live.LiveService;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhPhaiThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.DonGiaForm;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.DotDto;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaLapKy;
import vn.edu.hust.bluemoon.thuphi.dto.KhoanThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.KyThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.dto.SuaKhoanThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.ThangNam;
import vn.edu.hust.bluemoon.thuphi.dto.XemTruocKy;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.MucGia;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;

/**
 * US-008 (khoản thu, đợt đóng góp) và US-009 (lập kỳ thu, lập lại kỳ thu theo lô 200 hộ).
 * Thuần tầng HTTP, ủy quyền toàn bộ truy cập DB xuống KhoanThuService / KyThuService.
 */
@RestController
@RequestMapping("/api")
public class KhoanThuApiController {

    private final KhoanThuService khoanThuService;
    private final KyThuService kyThuService;
    private final LiveService liveService;
    private final Clock clock;

    public KhoanThuApiController(KhoanThuService khoanThuService, KyThuService kyThuService,
                                 LiveService liveService, Clock clock) {
        this.khoanThuService = khoanThuService;
        this.kyThuService = kyThuService;
        this.liveService = liveService;
        this.clock = clock;
    }

    @GetMapping("/khoan-thu")
    public List<KhoanThuDto> danhSach() {
        return khoanThuService.danhSach().stream().map(this::dto).toList();
    }

    @PostMapping("/khoan-thu")
    @ResponseStatus(HttpStatus.CREATED)
    public KhoanThuDto tao(@RequestBody KhoanThuForm form, Principal p) {
        KhoanThu k = khoanThuService.tao(form, p.getName());
        liveService.phat(KhoanThu.class, HanhDongLive.THEM);
        return dto(k);
    }

    @PutMapping("/khoan-thu/{id}")
    public KhoanThuDto capNhat(@PathVariable Long id, @RequestBody SuaKhoanThuForm form) {
        KhoanThu k = khoanThuService.capNhat(id, form);
        liveService.phat(KhoanThu.class, HanhDongLive.SUA);
        return dto(k);
    }

    @PostMapping("/khoan-thu/{id}/don-gia")
    public KhoanThuDto doiDonGia(@PathVariable Long id, @RequestBody DonGiaForm form, Principal p) {
        KhoanThu k = khoanThuService.doiDonGia(id, form, p.getName());
        liveService.phat(KhoanThu.class, HanhDongLive.SUA);
        return dto(k);
    }

    @GetMapping("/khoan-thu/{id}/xem-truoc")
    public XemTruocKy xemTruoc(@PathVariable Long id, @RequestParam(required = false) Integer thang,
                               @RequestParam(required = false) Integer nam) {
        return kyThuService.xemTruoc(id, ThangNam.tu(thang, nam, clock));
    }

    @PostMapping("/ky-thu/{id}/huy")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void huyKy(@PathVariable Long id, @RequestBody HuyGiaoDichForm form) {
        kyThuService.huyKy(id, form);
        liveService.phat(KyThu.class, HanhDongLive.SUA);
    }

    @PostMapping("/phai-thu/{id}/dieu-chinh")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dieuChinhPhaiThu(@PathVariable Long id, @RequestBody DieuChinhPhaiThuForm form) {
        kyThuService.dieuChinhPhaiThu(id, form);
        liveService.phat(KyThu.class, HanhDongLive.SUA);
    }

    @GetMapping("/khoan-thu/{id}")
    public ChiTietKhoanThuDto chiTiet(@PathVariable Long id) {
        var ct = khoanThuService.chiTiet(id);
        return new ChiTietKhoanThuDto(
                dto(ct.khoanThu()),
                ct.dsKy().stream().map(KyThuDto::tu).toList(),
                ct.dsDot().stream().map(DotDto::tu).toList(),
                MucGiaDto.lichSu(ct.khoanThu()));
    }

    @PostMapping("/khoan-thu/{id}/dot")
    @ResponseStatus(HttpStatus.CREATED)
    public DotDto moDot(@PathVariable Long id, @RequestBody DotDongGopForm form, Principal p) {
        DotDongGop dot = khoanThuService.moDot(id, form, p.getName());
        liveService.phat(DotDongGop.class, HanhDongLive.THEM);
        return DotDto.tu(dot);
    }

    @PostMapping("/khoan-thu/{id}/ky")
    @ResponseStatus(HttpStatus.CREATED)
    public KetQuaLapKyDto lapKy(@PathVariable Long id, @RequestBody KyThuForm form, Principal p) {
        KetQuaLapKy kq = kyThuService.lapKy(id, form, p.getName());
        liveService.phat(KyThu.class, HanhDongLive.LAP_KY);
        return KetQuaLapKyDto.tu(kq);
    }

    @GetMapping("/ky-thu/{id}")
    public ChiTietKyThuDto chiTietKy(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        var ct = kyThuService.chiTietKy(id, PhanTrang.tao(page, size));
        return new ChiTietKyThuDto(KyThuDto.tu(ct.kyThu()), ct.trangPhaiThu().getContent(), ct.trangPhaiThu().hasNext());
    }

    @PostMapping("/ky-thu/{id}/lap-lai")
    public KetQuaLapKyDto lapLai(@PathVariable Long id) {
        KetQuaLapKy kq = kyThuService.lapLai(id);
        liveService.phat(KyThu.class, HanhDongLive.LAP_LAI);
        return KetQuaLapKyDto.tu(kq);
    }

    @PostMapping("/ky-thu/{id}/chot")
    public KyThuDto chotKy(@PathVariable Long id, Principal p) {
        KyThu ky = kyThuService.chotKy(id, p.getName());
        liveService.phat(KyThu.class, HanhDongLive.SUA);
        return KyThuDto.tu(ky);
    }

    @PostMapping("/ky-thu/{id}/mo-chot")
    public KyThuDto moChotKy(@PathVariable Long id, Principal p) {
        KyThu ky = kyThuService.moChotKy(id, p.getName());
        liveService.phat(KyThu.class, HanhDongLive.SUA);
        return KyThuDto.tu(ky);
    }

    public record KhoanThuDto(Long id, String maKhoanThu, String tenKhoanThu, String loai, String tenLoai,
                              String cachTinh, String tenCachTinh, BigDecimal donGia, String ghiChu,
                              String nguoiTao, LocalDateTime thoiDiemTao, boolean ngungApDung) {
        static KhoanThuDto tu(KhoanThu k, LocalDate homNay) {
            return new KhoanThuDto(k.getId(), k.getMaKhoanThu(), k.getTenKhoanThu(),
                    k.getLoai().name(), k.getLoai().getTen(),
                    k.getCachTinh() == null ? null : k.getCachTinh().name(),
                    k.getCachTinh() == null ? null : k.getCachTinh().getTen(),
                    k.donGiaTai(homNay), k.getGhiChu(), k.getNguoiTao(), k.getThoiDiemTao(), k.isNgungApDung());
        }
    }

    /** tuThang null là giá ban đầu, áp dụng cho mọi tháng trước lần đổi đầu tiên. */
    public record MucGiaDto(LocalDate tuThang, BigDecimal donGia, String nguoiDat, LocalDateTime thoiDiemDat) {
        static List<MucGiaDto> lichSu(KhoanThu k) {
            if (!k.isBatBuoc()) return List.of();
            return Stream.concat(
                    k.getBangGia().entrySet().stream().sorted(Map.Entry.<LocalDate, MucGia>comparingByKey().reversed())
                            .map(e -> new MucGiaDto(e.getKey(), e.getValue().donGia(), e.getValue().nguoiDat(), e.getValue().thoiDiemDat())),
                    Stream.of(new MucGiaDto(null, k.getDonGia(), k.getNguoiTao(), k.getThoiDiemTao()))).toList();
        }
    }

    private KhoanThuDto dto(KhoanThu k) {
        return KhoanThuDto.tu(k, LocalDate.now(clock));
    }

    public record KyThuDto(Long id, Long khoanThuId, String maKhoanThu, String tenKhoanThu, int nam, int thang,
                           String cachTinh, BigDecimal donGia, LocalDate hanNop, String nguoiLap, LocalDateTime thoiDiemLap,
                           boolean daChot, String nguoiChot, LocalDateTime thoiDiemChot) {
        static KyThuDto tu(KyThu ky) {
            return new KyThuDto(ky.getId(), ky.getKhoanThu().getId(), ky.getKhoanThu().getMaKhoanThu(),
                    ky.getKhoanThu().getTenKhoanThu(), ky.getNam(), ky.getThang(),
                    ky.getCachTinh().name(), ky.getDonGia(), ky.getHanNop(), ky.getNguoiLap(), ky.getThoiDiemLap(),
                    ky.isDaChot(), ky.getNguoiChot(), ky.getThoiDiemChot());
        }
    }

    public record ChiTietKhoanThuDto(KhoanThuDto khoanThu, List<KyThuDto> dsKy, List<DotDto> dsDot,
                                     List<MucGiaDto> bangGia) {}

    public record ChiTietKyThuDto(KyThuDto kyThu, List<PhaiThuDto> dsPhaiThu, boolean coTrangSau) {}

    public record KetQuaLapKyDto(KyThuDto kyThu, boolean kyMoi, int lapMoi, int chuaLapDuoc, int giuNguyen) {
        static KetQuaLapKyDto tu(KetQuaLapKy kq) {
            return new KetQuaLapKyDto(KyThuDto.tu(kq.kyThu()), kq.kyMoi(), kq.soLapMoi(), kq.soChuaLapDuoc(), kq.soDaCo());
        }
    }
}
