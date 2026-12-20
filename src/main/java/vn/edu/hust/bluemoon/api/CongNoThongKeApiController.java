package vn.edu.hust.bluemoon.api;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.chung.XuatExcel;
import vn.edu.hust.bluemoon.thuphi.*;

/**
 * US-014 (lọc hộ còn thiếu theo kỳ — ủy quyền trực tiếp cho CongNoService dùng CQRS PhaiThuDto)
 * và US-015 (thống kê thực thu theo khoản & khoảng thời gian, xuất Excel đòi quyền lan_nop:e và dong_gop:e).
 */
@RestController
@RequestMapping("/api")
public class CongNoThongKeApiController {

    private static final List<String> COT_THONG_KE = List.of(
            "Loại", "Mã khoản thu", "Tên khoản thu", "Số giao dịch", "Thực thu (đồng)");

    private final CongNoService congNoService;
    private final ThongKeService thongKeService;
    private final Clock clock;

    public CongNoThongKeApiController(CongNoService congNoService, ThongKeService thongKeService, Clock clock) {
        this.congNoService = congNoService;
        this.thongKeService = thongKeService;
        this.clock = clock;
    }

    @GetMapping("/cong-no")
    public CongNoService.KetQuaCongNo locConThieu(
            @RequestParam(required = false) Integer thang,
            @RequestParam(required = false) Integer nam,
            @RequestParam(required = false) Long khoanThuId) {
        LocalDate homNay = LocalDate.now(clock);
        int t = thang == null ? homNay.getMonthValue() : thang;
        int n = nam == null ? homNay.getYear() : nam;
        return congNoService.locConThieu(t, n, khoanThuId);
    }

    @GetMapping("/thong-ke")
    public ThongKeDto thongKe(
            @RequestParam(required = false) String tu,
            @RequestParam(required = false) String den) {
        LocalDate homNay = LocalDate.now(clock);
        String tuNgay = (tu == null || tu.isBlank()) ? homNay.withDayOfMonth(1).toString() : tu;
        String denNgay = (den == null || den.isBlank()) ? homNay.toString() : den;
        ThongKeService.KetQuaThongKe kq = thongKeService.thongKe(tuNgay, denNgay);
        return ThongKeDto.tu(kq);
    }

    @GetMapping("/thong-ke/xuat")
    @PreAuthorize("@quyen.choPhep('lan_nop:e', 'dong_gop:e')")
    public ResponseEntity<byte[]> xuatExcel(
            @RequestParam(required = false) String tu,
            @RequestParam(required = false) String den) {
        LocalDate homNay = LocalDate.now(clock);
        String tuNgay = (tu == null || tu.isBlank()) ? homNay.withDayOfMonth(1).toString() : tu;
        String denNgay = (den == null || den.isBlank()) ? homNay.toString() : den;
        ThongKeService.KetQuaThongKe kq = thongKeService.thongKe(tuNgay, denNgay);

        List<List<Object>> dong = new ArrayList<>();
        for (DongThongKe d : kq.batBuoc()) {
            dong.add(List.of(d.loai().getTen(), d.maKhoanThu(), d.tenKhoanThu(), d.soGiaoDich(), d.tong()));
        }
        dong.add(List.of("Cộng phí bắt buộc", "", "",
                kq.batBuoc().stream().mapToLong(DongThongKe::soGiaoDich).sum(), kq.tongBatBuoc()));
        for (DongThongKe d : kq.tuNguyen()) {
            dong.add(List.of(d.loai().getTen(), d.maKhoanThu(), d.tenKhoanThu(), d.soGiaoDich(), d.tong()));
        }
        dong.add(List.of("Cộng đóng góp tự nguyện", "", "",
                kq.tuNguyen().stream().mapToLong(DongThongKe::soGiaoDich).sum(), kq.tongTuNguyen()));
        dong.add(List.of("Tổng thực thu", "", "", kq.soGiaoDich(), kq.tongCong()));

        byte[] file = XuatExcel.taoFile("Thống kê thực thu", COT_THONG_KE, dong);
        String ten = "thong-ke-thuc-thu-" + kq.tu().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + kq.den().format(DateTimeFormatter.BASIC_ISO_DATE) + ".xlsx";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(ten).build().toString())
                .header(HttpHeaders.CONTENT_TYPE, XuatExcel.KIEU_NOI_DUNG)
                .body(file);
    }

    public record ThongKeDto(LocalDate tu, LocalDate den, List<DongThongKe> batBuoc, BigDecimal tongBatBuoc,
                             List<DongThongKe> tuNguyen, BigDecimal tongTuNguyen,
                             BigDecimal tongCong, long soGiaoDich) {
        static ThongKeDto tu(ThongKeService.KetQuaThongKe kq) {
            return new ThongKeDto(kq.tu(), kq.den(), kq.batBuoc(), kq.tongBatBuoc(),
                    kq.tuNguyen(), kq.tongTuNguyen(), kq.tongCong(), kq.soGiaoDich());
        }
    }
}
