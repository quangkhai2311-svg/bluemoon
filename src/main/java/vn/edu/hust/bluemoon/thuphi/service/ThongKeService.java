package vn.edu.hust.bluemoon.thuphi.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.rangbuoc.NgayHopLe;
import vn.edu.hust.bluemoon.thuphi.dto.DongThongKe;
import vn.edu.hust.bluemoon.thuphi.dto.KhoangNgay;
import vn.edu.hust.bluemoon.thuphi.dto.TongHinhThuc;
import vn.edu.hust.bluemoon.thuphi.entity.DongGop;
import vn.edu.hust.bluemoon.thuphi.entity.HinhThucThanhToan;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.ThucThuBatBuoc;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.ThucThuBatBuocTheoHinhThuc;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.ThucThuTuNguyen;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.ThucThuTuNguyenTheoHinhThuc;

/**
 * US-015: tổng thực thu theo khoản và khoảng thời gian, tính từ từng giao dịch đã ghi.
 * Phí bắt buộc (lần nộp) và đóng góp tự nguyện được tách riêng (AC3), kèm tách Tiền mặt / Chuyển khoản.
 */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
@YeuCauQuyen(doc = {LanNop.class, DongGop.class})
public class ThongKeService {

    private final DbGateway db;
    private final Clock clock;

    ThongKeService(DbGateway db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    /** AC1: tổng bằng tổng các giao dịch trong khoảng (tính cả ngày đầu, ngày cuối). AC2: giao dịch ngoài khoảng không cộng. */
    public KetQuaThongKe thongKe(@NgayHopLe String tuNgay, @NgayHopLe String denNgay) {
        KhoangNgay k = KhoangNgay.doc(tuNgay, denNgay, LocalDate.now(clock));
        List<DongThongKe> batBuoc = db.hoi(new ThucThuBatBuoc(k.tuLuc(), k.truocLuc()));
        List<DongThongKe> tuNguyen = db.hoi(new ThucThuTuNguyen(k.tuLuc(), k.truocLuc()));
        List<TongHinhThuc> htLanNop = db.hoi(new ThucThuBatBuocTheoHinhThuc(k.tuLuc(), k.truocLuc()));
        List<TongHinhThuc> htDongGop = db.hoi(new ThucThuTuNguyenTheoHinhThuc(k.tuLuc(), k.truocLuc()));
        BigDecimal tienMat = congHinhThuc(htLanNop, HinhThucThanhToan.TIEN_MAT)
                .add(congHinhThuc(htDongGop, HinhThucThanhToan.TIEN_MAT));
        BigDecimal chuyenKhoan = congHinhThuc(htLanNop, HinhThucThanhToan.CHUYEN_KHOAN)
                .add(congHinhThuc(htDongGop, HinhThucThanhToan.CHUYEN_KHOAN));
        long gdTienMat = demHinhThuc(htLanNop, HinhThucThanhToan.TIEN_MAT)
                + demHinhThuc(htDongGop, HinhThucThanhToan.TIEN_MAT);
        long gdChuyenKhoan = demHinhThuc(htLanNop, HinhThucThanhToan.CHUYEN_KHOAN)
                + demHinhThuc(htDongGop, HinhThucThanhToan.CHUYEN_KHOAN);

        return new KetQuaThongKe(k.tu(), k.den(), batBuoc, tong(batBuoc), tuNguyen, tong(tuNguyen),
                tienMat, chuyenKhoan, gdTienMat, gdChuyenKhoan);
    }

    private static BigDecimal tong(List<DongThongKe> ds) {
        return ds.stream().map(DongThongKe::tong).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal congHinhThuc(List<TongHinhThuc> ds, HinhThucThanhToan hinhThuc) {
        return ds.stream().filter(x -> x.hinhThuc() == hinhThuc).map(TongHinhThuc::tong).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static long demHinhThuc(List<TongHinhThuc> ds, HinhThucThanhToan hinhThuc) {
        return ds.stream().filter(x -> x.hinhThuc() == hinhThuc).mapToLong(TongHinhThuc::soGiaoDich).sum();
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
