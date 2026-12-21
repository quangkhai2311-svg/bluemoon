package vn.edu.hust.bluemoon.api.thuphi;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.chung.XuatExcel;
import vn.edu.hust.bluemoon.thuphi.dto.DongThongKe;
import vn.edu.hust.bluemoon.thuphi.dto.PhaiThuDto;
import vn.edu.hust.bluemoon.thuphi.dto.ThongBaoPhiDto;
import vn.edu.hust.bluemoon.thuphi.service.CongNoService;
import vn.edu.hust.bluemoon.thuphi.service.ThongKeService;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.thuphi.entity.DongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;

/**
 * US-014 (lọc hộ còn thiếu theo kỳ — ủy quyền trực tiếp cho CongNoService dùng CQRS PhaiThuDto)
 * và US-015 (thống kê thực thu theo khoản & khoảng thời gian, xuất Excel streaming đòi quyền lan_nop:e và dong_gop:e).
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
            @RequestParam(required = false) Long khoanThuId,
            @RequestParam(defaultValue = "false") boolean chiQuaHan,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        LocalDate homNay = LocalDate.now(clock);
        int t = thang == null ? homNay.getMonthValue() : thang;
        int n = nam == null ? homNay.getYear() : nam;
        return congNoService.locConThieu(t, n, khoanThuId, chiQuaHan, PhanTrang.tao(page, size));
    }

    @GetMapping("/cong-no/xuat")
    @YeuCauQuyen(xuat = KhoanPhaiThu.class)
    public void xuatExcelCongNo(
            @RequestParam(required = false) Integer thang,
            @RequestParam(required = false) Integer nam,
            @RequestParam(required = false) Long khoanThuId,
            @RequestParam(defaultValue = "false") boolean chiQuaHan,
            HttpServletResponse response) throws IOException {
        LocalDate homNay = LocalDate.now(clock);
        int t = thang == null ? homNay.getMonthValue() : thang;
        int n = nam == null ? homNay.getYear() : nam;
        String ten = "cong-no-" + n + "-" + String.format("%02d", t) + (chiQuaHan ? "-qua-han" : "") + ".xlsx";
        response.setContentType(XuatExcel.KIEU_NOI_DUNG);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(ten).build().toString());
        List<String> cot = List.of("Mã hộ", "Chủ hộ", "Căn hộ", "Khoản thu", "Hạn nộp", "Tình trạng",
                "Phải thu (đồng)", "Đã thu (đồng)", "Còn thiếu (đồng)");
        XuatExcel.ghiStream(response.getOutputStream(), "Hộ còn thiếu", cot, writer -> {
            int p = 0;
            BigDecimal tongConThieu = BigDecimal.ZERO;
            CongNoService.KetQuaCongNo kq;
            do {
                kq = congNoService.locConThieu(t, n, khoanThuId, chiQuaHan, PhanTrang.tao(p, PhanTrang.KICH_THUOC_LO));
                for (PhaiThuDto d : kq.ds()) {
                    boolean qh = d.hanNop() != null && d.hanNop().isBefore(homNay);
                    writer.ghi(List.of(
                            d.maHo(), d.nguoiDaiDien(), d.maCanHo(), d.tenKhoanThu(),
                            d.hanNop() == null ? "" : d.hanNop().toString(),
                            qh ? "Quá hạn" : "Trong hạn",
                            d.soPhaiThu(), d.soDaThu(), d.soConThieu()));
                    tongConThieu = tongConThieu.add(d.soConThieu());
                }
                p++;
            } while (kq.coTrangSau());
            writer.ghi(List.of("Tổng còn thiếu", "", "", "", "", "", "", "", tongConThieu));
        });
    }

    @GetMapping("/thong-bao-phi/ho/{hoId}")
    public ThongBaoPhiDto thongBaoPhi(
            @PathVariable Long hoId,
            @RequestParam(required = false) Integer thang,
            @RequestParam(required = false) Integer nam) {
        LocalDate homNay = LocalDate.now(clock);
        int t = thang == null ? homNay.getMonthValue() : thang;
        int n = nam == null ? homNay.getYear() : nam;
        return congNoService.thongBaoPhi(hoId, t, n);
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
    @YeuCauQuyen(xuat = {LanNop.class, DongGop.class})
    public void xuatExcel(
            @RequestParam(required = false) String tu,
            @RequestParam(required = false) String den,
            HttpServletResponse response) throws IOException {
        LocalDate homNay = LocalDate.now(clock);
        String tuNgay = (tu == null || tu.isBlank()) ? homNay.withDayOfMonth(1).toString() : tu;
        String denNgay = (den == null || den.isBlank()) ? homNay.toString() : den;
        ThongKeService.KetQuaThongKe kq = thongKeService.thongKe(tuNgay, denNgay);

        String ten = "thong-ke-thuc-thu-" + kq.tu().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + kq.den().format(DateTimeFormatter.BASIC_ISO_DATE) + ".xlsx";
        response.setContentType(XuatExcel.KIEU_NOI_DUNG);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(ten).build().toString());

        XuatExcel.ghiStream(response.getOutputStream(), "Thống kê thực thu", COT_THONG_KE, writer -> {
            for (DongThongKe d : kq.batBuoc()) {
                writer.ghi(List.of(d.loai().getTen(), d.maKhoanThu(), d.tenKhoanThu(), d.soGiaoDich(), d.tong()));
            }
            writer.ghi(List.of("Cộng phí bắt buộc", "", "",
                    kq.batBuoc().stream().mapToLong(DongThongKe::soGiaoDich).sum(), kq.tongBatBuoc()));
            for (DongThongKe d : kq.tuNguyen()) {
                writer.ghi(List.of(d.loai().getTen(), d.maKhoanThu(), d.tenKhoanThu(), d.soGiaoDich(), d.tong()));
            }
            writer.ghi(List.of("Cộng đóng góp tự nguyện", "", "",
                    kq.tuNguyen().stream().mapToLong(DongThongKe::soGiaoDich).sum(), kq.tongTuNguyen()));
            writer.ghi(List.of("Tổng thực thu", "", "", kq.soGiaoDich(), kq.tongCong()));
        });
    }

    public record ThongKeDto(LocalDate tu, LocalDate den, List<DongThongKe> batBuoc, BigDecimal tongBatBuoc,
                             List<DongThongKe> tuNguyen, BigDecimal tongTuNguyen,
                             BigDecimal tongCong, long soGiaoDich,
                             BigDecimal tongTienMat, BigDecimal tongChuyenKhoan,
                             long soGiaoDichTienMat, long soGiaoDichChuyenKhoan) {
        static ThongKeDto tu(ThongKeService.KetQuaThongKe kq) {
            return new ThongKeDto(kq.tu(), kq.den(), kq.batBuoc(), kq.tongBatBuoc(),
                    kq.tuNguyen(), kq.tongTuNguyen(), kq.tongCong(), kq.soGiaoDich(),
                    kq.tongTienMat(), kq.tongChuyenKhoan(),
                    kq.soGiaoDichTienMat(), kq.soGiaoDichChuyenKhoan());
        }
    }
}
