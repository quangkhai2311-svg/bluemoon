package vn.edu.hust.bluemoon.api;

import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.XuatExcel;
import vn.edu.hust.bluemoon.cudan.*;

/**
 * US-006 (tạm trú, tạm vắng theo hộ) và US-007 (tra cứu nhân khẩu qua TraCuuService CQRS DTO, xuất Excel cần quyền nhan_khau:e).
 */
@RestController
@RequestMapping("/api")
public class CuDanMoRongApiController {

    private static final int KICH_THUOC_LO_EXCEL = 200;
    private static final int SO_LO_TOI_DA = 50; // tối đa 10.000 dòng; vượt ngưỡng báo lỗi rõ thay vì cắt im lặng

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
    @PreAuthorize("@quyen.choPhep('tam_tru_tam_vang:r')")
    public List<TamTruDto> dsTamTru(@PathVariable Long hoId) {
        return tamTruService.cuaHo(hoId).stream().map(TamTruDto::tu).toList();
    }

    @PostMapping("/ho/{hoId}/tam-tru")
    @ResponseStatus(HttpStatus.CREATED)
    public TamTruDto ghiTamTru(@PathVariable Long hoId, @RequestBody TamTruForm form, Principal p) {
        TamTruTamVang t = tamTruService.ghi(hoId, form, p.getName());
        liveService.phat("TAM_TRU", "THEM");
        return TamTruDto.tu(t);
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
    @PreAuthorize("@quyen.choPhep('nhan_khau:e')")
    public ResponseEntity<byte[]> xuatExcel(
            @RequestParam(required = false) String maHo,
            @RequestParam(required = false) String maCanHo,
            @RequestParam(required = false) String hoTen,
            @RequestParam(required = false) LoaiCuTru loai) {
        List<List<Object>> dong = new ArrayList<>();
        int page = 0;
        List<TraCuuNhanKhauDto> lo;
        do {
            lo = traCuuService.traCuu(maHo, maCanHo, hoTen, loai, page++, KICH_THUOC_LO_EXCEL);
            for (TraCuuNhanKhauDto d : lo) {
                dong.add(d.giaTriExcel());
            }
        } while (lo.size() == KICH_THUOC_LO_EXCEL && page < SO_LO_TOI_DA);

        if (lo.size() == KICH_THUOC_LO_EXCEL
                && !traCuuService.traCuu(maHo, maCanHo, hoTen, loai, page, 1).isEmpty()) {
            throw new NghiepVuException("xuatExcel",
                    "Danh sách vượt quá giới hạn " + (KICH_THUOC_LO_EXCEL * SO_LO_TOI_DA)
                            + " dòng xuất Excel, vui lòng thu hẹp tiêu chí lọc");
        }

        byte[] file = XuatExcel.taoFile("Nhân khẩu", TraCuuService.COT, dong);
        String ten = "danh-sach-nhan-khau-" + LocalDate.now(clock).format(DateTimeFormatter.BASIC_ISO_DATE) + ".xlsx";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(ten).build().toString())
                .header(HttpHeaders.CONTENT_TYPE, XuatExcel.KIEU_NOI_DUNG)
                .body(file);
    }

    public record TamTruDto(Long id, Long nhanKhauId, String maNhanKhau, String hoTen, String loai, String tenLoai,
                            LocalDate tuNgay, LocalDate denNgay, String diaDiem, String lyDo,
                            String nguoiGhi, LocalDateTime thoiDiemGhi) {
        static TamTruDto tu(TamTruTamVang t) {
            return new TamTruDto(t.getId(), t.getNhanKhau().getId(), t.getNhanKhau().getMaNhanKhau(),
                    t.getNhanKhau().getHoTen(), t.getLoai().name(), t.getLoai().getTen(),
                    t.getTuNgay(), t.getDenNgay(), t.getDiaDiem(), t.getLyDo(),
                    t.getNguoiGhi(), t.getThoiDiemGhi());
        }
    }
}
