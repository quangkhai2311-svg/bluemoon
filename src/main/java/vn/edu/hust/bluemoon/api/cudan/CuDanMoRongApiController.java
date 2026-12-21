package vn.edu.hust.bluemoon.api.cudan;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.api.live.HanhDongLive;
import vn.edu.hust.bluemoon.api.live.LiveService;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.chung.XuatExcel;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.dto.TraCuuNhanKhauDto;
import vn.edu.hust.bluemoon.cudan.entity.LoaiCuTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.service.TamTruService;
import vn.edu.hust.bluemoon.cudan.service.TraCuuService;

/**
 * US-006 (tạm trú, tạm vắng theo hộ) và US-007 (tra cứu nhân khẩu qua TraCuuService CQRS DTO,
 * xuất Excel streaming O(1) RAM dùng Keyset Pagination, cần quyền nhan_khau:e).
 */
@RestController
@RequestMapping("/api")
public class CuDanMoRongApiController {

    /** Các cột hiển thị và xuất file, theo đúng thứ tự. */
    private static final List<String> COT = List.of("Mã nhân khẩu", "Họ tên", "Ngày sinh", "Giới tính", "Quan hệ với chủ hộ",
            "Mã hộ", "Căn hộ", "Loại cư trú", "Thời hạn", "Nơi thường trú / nơi đến");

    private static final int KICH_THUOC_LO_EXCEL = PhanTrang.KICH_THUOC_LO;

    private final TamTruService tamTruService;
    private final TraCuuService traCuuService;
    private final LiveService liveService;
    private final Clock clock;

    public CuDanMoRongApiController(TamTruService tamTruService, TraCuuService traCuuService,
                                    LiveService liveService, Clock clock) {
        this.tamTruService = tamTruService;
        this.traCuuService = traCuuService;
        this.liveService = liveService;
        this.clock = clock;
    }

    @GetMapping("/ho/{hoId}/tam-tru")
    @YeuCauQuyen(doc = TamTruTamVang.class)
    public List<TamTruDto> dsTamTru(@PathVariable Long hoId) {
        return tamTruService.cuaHo(hoId).stream().map(TamTruDto::tu).toList();
    }

    @PostMapping("/ho/{hoId}/tam-tru")
    @ResponseStatus(HttpStatus.CREATED)
    public TamTruDto ghiTamTru(@PathVariable Long hoId, @RequestBody TamTruForm form, Principal p) {
        TamTruTamVang t = tamTruService.ghi(hoId, form, p.getName());
        liveService.phat(TamTruTamVang.class, HanhDongLive.THEM);
        return TamTruDto.tu(t);
    }

    @GetMapping("/tam-tru/sap-het-han")
    public List<TamTruSapHetHanDto> tamTruSapHetHan(@RequestParam(defaultValue = "7") int soNgay) {
        return tamTruService.sapHetHan(soNgay).stream().map(TamTruSapHetHanDto::tu).toList();
    }

    @GetMapping("/nhan-khau")
    public List<TraCuuNhanKhauDto> traCuu(
            @RequestParam(required = false) String maHo,
            @RequestParam(required = false) String maCanHo,
            @RequestParam(required = false) String hoTen,
            @RequestParam(required = false) LoaiCuTru loai,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        return traCuuService.traCuu(maHo, maCanHo, hoTen, loai, page, size);
    }

    @GetMapping("/nhan-khau/xuat")
    @YeuCauQuyen(xuat = NhanKhau.class)
    public void xuatExcel(
            @RequestParam(required = false) String maHo,
            @RequestParam(required = false) String maCanHo,
            @RequestParam(required = false) String hoTen,
            @RequestParam(required = false) LoaiCuTru loai,
            HttpServletResponse response) throws IOException {
        String ten = "danh-sach-nhan-khau-" + LocalDate.now(clock).format(DateTimeFormatter.BASIC_ISO_DATE) + ".xlsx";
        response.setContentType(XuatExcel.KIEU_NOI_DUNG);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(ten).build().toString());

        // Đọc từng lô 200 DTO bằng Keyset Pagination (n.id > sauId) và stream thẳng ra client (O(1) RAM)
        XuatExcel.ghiStream(response.getOutputStream(), "Nhân khẩu", COT, writer -> {
            Long sauId = null;
            List<TraCuuNhanKhauDto> lo;
            do {
                lo = traCuuService.traCuuKeyset(maHo, maCanHo, hoTen, loai, sauId, KICH_THUOC_LO_EXCEL);
                for (TraCuuNhanKhauDto d : lo) {
                    writer.ghi(d.giaTriExcel());
                }
                if (!lo.isEmpty()) {
                    sauId = lo.getLast().id();
                }
            } while (lo.size() == KICH_THUOC_LO_EXCEL);
        });
    }

    public record TamTruDto(Long id, Long nhanKhauId, String maNhanKhau, String hoTen, String loai, String tenLoai,
                            LocalDate tuNgay, LocalDate denNgay, String diaDiem, String lyDo,
                            String nguoiGhi, LocalDateTime thoiDiemGhi, LocalDate ngayDung) {
        static TamTruDto tu(TamTruTamVang t) {
            return new TamTruDto(t.getId(), t.getNhanKhau().getId(), t.getNhanKhau().getMaNhanKhau(),
                    t.getNhanKhau().getHoTen(), t.getLoai().name(), t.getLoai().getTen(),
                    t.getTuNgay(), t.getDenNgay(), t.getDiaDiem(), t.getLyDo(),
                    t.getNguoiGhi(), t.getThoiDiemGhi(), t.getNgayDung());
        }
    }

    public record TamTruSapHetHanDto(Long id, Long hoId, String maHo, String maCanHo,
                                     Long nhanKhauId, String maNhanKhau, String hoTen,
                                     String loai, String tenLoai, LocalDate tuNgay, LocalDate denNgay,
                                     String diaDiem, String lyDo) {
        static TamTruSapHetHanDto tu(TamTruTamVang t) {
            return new TamTruSapHetHanDto(t.getId(), t.getHo().getId(), t.getHo().getMaHo(),
                    t.getHo().getCanHo().getMaCanHo(), t.getNhanKhau().getId(),
                    t.getNhanKhau().getMaNhanKhau(), t.getNhanKhau().getHoTen(),
                    t.getLoai().name(), t.getLoai().getTen(), t.getTuNgay(), t.getDenNgay(),
                    t.getDiaDiem(), t.getLyDo());
        }
    }
}
