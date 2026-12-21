package vn.edu.hust.bluemoon.thuphi.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService;
import vn.edu.hust.bluemoon.thuphi.entity.HinhThucThanhToan;

@Component
class QuyTacGiaoDich {
    private final BoKiemTraQuyen quyen;
    private final Clock clock;
    private final TaiKhoanCacheService taiKhoanCache;

    QuyTacGiaoDich(BoKiemTraQuyen quyen, Clock clock, TaiKhoanCacheService taiKhoanCache) {
        this.taiKhoanCache = taiKhoanCache;
        this.quyen = quyen;
        this.clock = clock;
    }

    String tenNguoiThu(String tenDangNhap) {
        return taiKhoanCache.lay(tenDangNhap)
                .map(TaiKhoanCacheService.ThongTinXacThuc::hoTen).orElse(tenDangNhap);
    }

    void kiemTraSuaHuy(String nguoiLap, LocalDateTime lucLap, String nguoiThucHien) {
        if (quyen.laQuanTri()) return;
        if (!Objects.equals(nguoiLap, nguoiThucHien)) {
            throw new NghiepVuException("chung", "Chỉ người lập phiếu hoặc Quản trị viên mới được hủy/điều chỉnh phiếu này");
        }
        if (lucLap != null && !lucLap.toLocalDate().equals(LocalDate.now(clock))) {
            throw new NghiepVuException("chung", "Chỉ được hủy/điều chỉnh phiếu trong ngày lập; phiếu cũ cần Quản trị viên xử lý");
        }
    }

    static HinhThucThanhToan hinhThuc(String giaTri) {
        HinhThucThanhToan ht = HinhThucThanhToan.tuChuoi(giaTri);
        if (ht == null) throw new NghiepVuException("hinhThuc", "Hình thức thanh toán không hợp lệ");
        return ht;
    }

    static void kiemTraTien(KiemTra kt, String truong, String nhap, BigDecimal tien) {
        kt.batBuoc(truong, nhap, "số tiền");
        if (kt.coLoi(truong)) return;
        kt.neu(SoTien.laSoAm(nhap), truong, "Số tiền phải lớn hơn 0")
          .neu(tien == null, truong, "Số tiền phải là số nguyên (đồng), VD: 500.000")
          .neu(tien != null && tien.signum() <= 0, truong, "Số tiền phải lớn hơn 0")
          .neu(tien != null && tien.compareTo(SoTien.TOI_DA) > 0, truong, "Số tiền vượt giới hạn một lần nộp");
    }
}
