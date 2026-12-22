package vn.edu.hust.bluemoon.thuphi.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.thuphi.dto.DongThongKe;
import vn.edu.hust.bluemoon.thuphi.dto.TongHinhThuc;
import vn.edu.hust.bluemoon.thuphi.entity.DongGop;
import vn.edu.hust.bluemoon.thuphi.entity.HinhThucThanhToan;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.repo.DongGopRepository;
import vn.edu.hust.bluemoon.thuphi.repo.LanNopRepository;

/**
 * US-015: tổng thực thu theo khoản và khoảng thời gian, tính từ từng giao dịch đã ghi.
 * Phí bắt buộc (lần nộp) và đóng góp tự nguyện được tách riêng (AC3), kèm tách Tiền mặt / Chuyển khoản.
 */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
@YeuCauQuyen(doc = {LanNop.class, DongGop.class})
public class ThongKeService {

    private final Clock clock;
    private final LanNopRepository lanNopRepo;
    private final DongGopRepository dongGopRepo;
    private final DbGateway db;

    public ThongKeService(LanNopRepository lanNopRepo, DongGopRepository dongGopRepo, DbGateway db, Clock clock) {
        this.clock = clock;
        this.lanNopRepo = lanNopRepo;
        this.dongGopRepo = dongGopRepo;
        this.db = db;
    }

    /** AC1: tổng bằng tổng các giao dịch trong khoảng (tính cả ngày đầu, ngày cuối). AC2: giao dịch ngoài khoảng không cộng. */
    public KetQuaThongKe thongKe(String tuNgay, String denNgay) {
        LocalDate nay = LocalDate.now(clock);
        if (tuNgay == null || tuNgay.isBlank()) tuNgay = nay.withDayOfMonth(1).toString();
        if (denNgay == null || denNgay.isBlank()) denNgay = nay.toString();
        LocalDate tu = NgayThang.doc(tuNgay);
        LocalDate den = NgayThang.doc(denNgay);
        KiemTra kt = new KiemTra().batBuoc("tuNgay", KiemTra.chuanHoa(tuNgay), "từ ngày")
                .batBuoc("denNgay", KiemTra.chuanHoa(denNgay), "đến ngày");
        if (!kt.coLoi("tuNgay")) kt.neu(tu == null, "tuNgay", "Ngày không tồn tại");
        if (!kt.coLoi("denNgay")) kt.neu(den == null, "denNgay", "Ngày không tồn tại");
        if (tu != null && den != null) kt.neu(den.isBefore(tu), "denNgay", "Đến ngày phải từ ngày bắt đầu trở đi");
        kt.nemNeuCoLoi();
        var tuDt = tu.atStartOfDay();
        var denDt = den.plusDays(1).atStartOfDay();
        List<DongThongKe> batBuoc = db.doc(LanNop.class, () -> lanNopRepo.thongKe(tuDt, denDt));
        List<DongThongKe> tuNguyen = db.doc(DongGop.class, () -> dongGopRepo.thongKe(tuDt, denDt));
        List<TongHinhThuc> htLanNop = db.doc(LanNop.class, () -> lanNopRepo.thongKeHinhThuc(tuDt, denDt));
        List<TongHinhThuc> htDongGop = db.doc(DongGop.class, () -> dongGopRepo.thongKeHinhThuc(tuDt, denDt));

        BigDecimal tienMat = congHinhThuc(htLanNop, HinhThucThanhToan.TIEN_MAT)
                .add(congHinhThuc(htDongGop, HinhThucThanhToan.TIEN_MAT));
        BigDecimal chuyenKhoan = congHinhThuc(htLanNop, HinhThucThanhToan.CHUYEN_KHOAN)
                .add(congHinhThuc(htDongGop, HinhThucThanhToan.CHUYEN_KHOAN));
        long gdTienMat = demHinhThuc(htLanNop, HinhThucThanhToan.TIEN_MAT)
                + demHinhThuc(htDongGop, HinhThucThanhToan.TIEN_MAT);
        long gdChuyenKhoan = demHinhThuc(htLanNop, HinhThucThanhToan.CHUYEN_KHOAN)
                + demHinhThuc(htDongGop, HinhThucThanhToan.CHUYEN_KHOAN);

        return new KetQuaThongKe(tu, den, batBuoc, tong(batBuoc), tuNguyen, tong(tuNguyen),
                tienMat, chuyenKhoan, gdTienMat, gdChuyenKhoan);
    }

    private static BigDecimal tong(List<DongThongKe> ds) {
        return ds.stream().map(DongThongKe::tong).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal congHinhThuc(List<TongHinhThuc> ds, HinhThucThanhToan ht) {
        return ds.stream().filter(x -> x.hinhThuc() == ht).map(TongHinhThuc::tong).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static long demHinhThuc(List<TongHinhThuc> ds, HinhThucThanhToan ht) {
        return ds.stream().filter(x -> x.hinhThuc() == ht).mapToLong(TongHinhThuc::soGiaoDich).sum();
    }

    public record KetQuaThongKe(LocalDate tu, LocalDate den, List<DongThongKe> batBuoc, BigDecimal tongBatBuoc,
                                List<DongThongKe> tuNguyen, BigDecimal tongTuNguyen,
                                BigDecimal tongTienMat, BigDecimal tongChuyenKhoan,
                                long soGiaoDichTienMat, long soGiaoDichChuyenKhoan) {

        public BigDecimal tongCong() { return tongBatBuoc.add(tongTuNguyen); }

        public long soGiaoDichBatBuoc() { return batBuoc.stream().mapToLong(DongThongKe::soGiaoDich).sum(); }
        public long soGiaoDichTuNguyen() { return tuNguyen.stream().mapToLong(DongThongKe::soGiaoDich).sum(); }
        public long soGiaoDich() { return soGiaoDichBatBuoc() + soGiaoDichTuNguyen(); }
    }
}
