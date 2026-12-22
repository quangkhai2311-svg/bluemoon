package vn.edu.hust.bluemoon.thuphi.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import vn.edu.hust.bluemoon.thuphi.entity.HinhThucThanhToan;
import vn.edu.hust.bluemoon.thuphi.entity.TrangThaiGiaoDich;

/** CQRS Read DTO cho bảng dong_gop — đọc thẳng từ SQL, không nạp JPA Entity. */
public record DongGopDto(
        Long id, Long dotId, String tenDot, String maKhoanThu, String tenKhoanThu,
        Long hoId, String maHo, String maCanHo, String chuHo, BigDecimal soTien, String nguoiDong,
        String nguoiThu, LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu,
        String hinhThuc, String tenHinhThuc, String trangThai, String lyDoHuy,
        String nguoiHuy, LocalDateTime thoiDiemHuy, int soLanIn,
        boolean coTheSuaHuy, String lyDoKhongSuaHuy) {

    public DongGopDto(Long id, Long dotId, String tenDot, String maKhoanThu, String tenKhoanThu,
                      Long hoId, String maHo, String maCanHo, String chuHo, BigDecimal soTien, String nguoiDong,
                      String nguoiThu, LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu,
                      HinhThucThanhToan hinhThuc, TrangThaiGiaoDich trangThai, String lyDoHuy,
                      String nguoiHuy, LocalDateTime thoiDiemHuy, int soLanIn) {
        this(id, dotId, tenDot, maKhoanThu, tenKhoanThu, hoId, maHo, maCanHo, chuHo, soTien,
                nguoiDong, nguoiThu, thoiDiem, ghiChu, tenNguoiThu,
                (hinhThuc == null ? HinhThucThanhToan.TIEN_MAT : hinhThuc).name(),
                (hinhThuc == null ? HinhThucThanhToan.TIEN_MAT : hinhThuc).getTen(),
                (trangThai == null ? TrangThaiGiaoDich.HOP_LE : trangThai).name(),
                lyDoHuy, nguoiHuy, thoiDiemHuy, soLanIn, false, null);
    }

    public DongGopDto voiQuyenSuaHuy(String lyDoChan) {
        return new DongGopDto(id, dotId, tenDot, maKhoanThu, tenKhoanThu, hoId, maHo, maCanHo,
                chuHo, soTien, nguoiDong, nguoiThu, thoiDiem, ghiChu, tenNguoiThu,
                hinhThuc, tenHinhThuc, trangThai, lyDoHuy, nguoiHuy, thoiDiemHuy, soLanIn,
                lyDoChan == null, lyDoChan);
    }
}
