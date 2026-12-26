package vn.edu.hust.bluemoon.thuphi.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import vn.edu.hust.bluemoon.thuphi.entity.HinhThucThanhToan;
import vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich;

/** CQRS Read DTO cho bảng lan_nop — đọc thẳng từ SQL, không nạp JPA Entity. */
public record LanNopDto(
        Long id, Long khoanPhaiThuId, String maHo, String maCanHo, String chuHo, String maKhoanThu,
        String tenKhoanThu, int nam, int thang, BigDecimal soTien, String nguoiNop,
        String nguoiThu, LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu,
        String hinhThuc, String tenHinhThuc, String trangThai, String lyDoHuy,
        String nguoiHuy, LocalDateTime thoiDiemHuy, int soLanIn, boolean kyDaChot,
        boolean hoDaDong, boolean coTheSuaHuy, String lyDoKhongSuaHuy) {

    public LanNopDto(Long id, Long khoanPhaiThuId, String maHo, String maCanHo, String chuHo, String maKhoanThu,
                     String tenKhoanThu, int nam, int thang, BigDecimal soTien, String nguoiNop,
                     String nguoiThu, LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu,
                     HinhThucThanhToan hinhThuc, TrangThaiGiaoDich trangThai, String lyDoHuy,
                     String nguoiHuy, LocalDateTime thoiDiemHuy, int soLanIn, boolean kyDaChot,
                     LocalDate ngayHoNgungHoatDong) {
        this(id, khoanPhaiThuId, maHo, maCanHo, chuHo, maKhoanThu, tenKhoanThu, nam, thang, soTien,
                nguoiNop, nguoiThu, thoiDiem, ghiChu, tenNguoiThu,
                (hinhThuc == null ? HinhThucThanhToan.TIEN_MAT : hinhThuc).name(),
                (hinhThuc == null ? HinhThucThanhToan.TIEN_MAT : hinhThuc).getTen(),
                (trangThai == null ? TrangThaiGiaoDich.HOP_LE : trangThai).name(),
                lyDoHuy, nguoiHuy, thoiDiemHuy, soLanIn, kyDaChot, ngayHoNgungHoatDong != null, false, null);
    }

    public LanNopDto voiQuyenSuaHuy(String lyDoChan) {
        return new LanNopDto(id, khoanPhaiThuId, maHo, maCanHo, chuHo, maKhoanThu, tenKhoanThu,
                nam, thang, soTien, nguoiNop, nguoiThu, thoiDiem, ghiChu, tenNguoiThu,
                hinhThuc, tenHinhThuc, trangThai, lyDoHuy, nguoiHuy, thoiDiemHuy, soLanIn, kyDaChot, hoDaDong,
                lyDoChan == null, lyDoChan);
    }
}
