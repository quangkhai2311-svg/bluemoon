package vn.edu.hust.bluemoon.thuphi.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.TrangThaiPhaiThu;

/** CQRS Read DTO cho bảng khoan_phai_thu — đọc thẳng từ SQL, không nạp JPA Entity vào Hibernate Session. */
public record PhaiThuDto(
        Long id, Long kyThuId, int nam, int thang, LocalDate hanNop, String maKhoanThu, String tenKhoanThu,
        Long hoId, String maHo, String maCanHo, String nguoiDaiDien,
        BigDecimal dienTich, BigDecimal soPhaiThu, BigDecimal soDaThu, BigDecimal soConThieu,
        String trangThai, String lyDoChuaLap, boolean kyDaChot,
        String soDienThoai, BigDecimal soTinhBanDau, String lyDoDieuChinh, Long phienBan) {

    public PhaiThuDto(Long id, Long kyThuId, int nam, int thang, LocalDate hanNop, String maKhoanThu, String tenKhoanThu,
                      Long hoId, String maHo, String maCanHo, String nguoiDaiDien, String soDienThoai,
                      BigDecimal dienTich, BigDecimal soPhaiThu, BigDecimal soDaThu,
                      TrangThaiPhaiThu trangThai, String lyDoChuaLap, boolean kyDaChot,
                      BigDecimal soTinhBanDau, String lyDoDieuChinh, Long phienBan) {
        this(id, kyThuId, nam, thang, hanNop, maKhoanThu, tenKhoanThu, hoId, maHo, maCanHo, nguoiDaiDien,
                dienTich, soPhaiThu, soDaThu,
                KhoanPhaiThu.conThieu(soPhaiThu, soDaThu),
                trangThai.name(), lyDoChuaLap, kyDaChot, soDienThoai, soTinhBanDau, lyDoDieuChinh, phienBan);
    }

    public boolean isCoTheNop() {
        return KhoanPhaiThu.lyDoChanNop(kyDaChot, TrangThaiPhaiThu.valueOf(trangThai), soConThieu) == null;
    }
}
