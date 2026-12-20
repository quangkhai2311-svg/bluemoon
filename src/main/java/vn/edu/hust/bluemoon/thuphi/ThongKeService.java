package vn.edu.hust.bluemoon.thuphi;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NgayThang;

/**
 * US-015: tổng thực thu theo khoản và khoảng thời gian, tính từ từng giao dịch đã ghi.
 * Phí bắt buộc (lần nộp) và đóng góp tự nguyện được tách riêng (AC3).
 */
@Service
@Transactional(readOnly = true)
@PreAuthorize("@quyen.choPhep('lan_nop:r', 'dong_gop:r')")
public class ThongKeService {

    private final LanNopRepository lanNopRepo;
    private final DongGopRepository dongGopRepo;
    private final DbGateway db;

    public ThongKeService(LanNopRepository lanNopRepo, DongGopRepository dongGopRepo, DbGateway db) {
        this.lanNopRepo = lanNopRepo;
        this.dongGopRepo = dongGopRepo;
        this.db = db;
    }

    /** AC1: tổng bằng tổng các giao dịch trong khoảng (tính cả ngày đầu, ngày cuối). AC2: giao dịch ngoài khoảng không cộng. */
    public KetQuaThongKe thongKe(String tuNgay, String denNgay) {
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
        List<DongThongKe> batBuoc = db.doc(BangDb.LAN_NOP, () -> lanNopRepo.thongKe(tuDt, denDt));
        List<DongThongKe> tuNguyen = db.doc(BangDb.DONG_GOP, () -> dongGopRepo.thongKe(tuDt, denDt));
        return new KetQuaThongKe(tu, den, batBuoc, tong(batBuoc), tuNguyen, tong(tuNguyen));
    }

    private static BigDecimal tong(List<DongThongKe> ds) {
        return ds.stream().map(DongThongKe::tong).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public record KetQuaThongKe(LocalDate tu, LocalDate den, List<DongThongKe> batBuoc, BigDecimal tongBatBuoc,
                                List<DongThongKe> tuNguyen, BigDecimal tongTuNguyen) {

        public BigDecimal tongCong() { return tongBatBuoc.add(tongTuNguyen); }

        public long soGiaoDich() {
            return batBuoc.stream().mapToLong(DongThongKe::soGiaoDich).sum()
                    + tuNguyen.stream().mapToLong(DongThongKe::soGiaoDich).sum();
        }
    }
}
