package vn.edu.hust.bluemoon.thuphi.dto;


import java.math.BigDecimal;
import vn.edu.hust.bluemoon.thuphi.entity.TrangThaiPhaiThu;

/** CQRS Read DTO cho bảng khoan_phai_thu — đọc thẳng từ SQL, không nạp JPA Entity vào Hibernate Session. */
public record PhaiThuDto(
        Long id, Long kyThuId, int nam, int thang, String maKhoanThu, String tenKhoanThu,
        Long hoId, String maHo, String maCanHo, String nguoiDaiDien,
        BigDecimal dienTich, BigDecimal soPhaiThu, BigDecimal soDaThu, BigDecimal soConThieu,
        String trangThai, String lyDoChuaLap) {

    public PhaiThuDto(Long id, Long kyThuId, int nam, int thang, String maKhoanThu, String tenKhoanThu,
                      Long hoId, String maHo, String maCanHo, String nguoiDaiDien,
                      BigDecimal dienTich, BigDecimal soPhaiThu, BigDecimal soDaThu,
                      TrangThaiPhaiThu trangThai, String lyDoChuaLap) {
        this(id, kyThuId, nam, thang, maKhoanThu, tenKhoanThu, hoId, maHo, maCanHo, nguoiDaiDien,
                dienTich, soPhaiThu, soDaThu,
                soPhaiThu == null ? null : soPhaiThu.subtract(soDaThu),
                trangThai.name(), lyDoChuaLap);
    }
}
