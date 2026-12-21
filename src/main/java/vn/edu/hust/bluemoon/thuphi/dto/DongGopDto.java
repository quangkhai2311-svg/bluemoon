package vn.edu.hust.bluemoon.thuphi.dto;


import java.math.BigDecimal;
import java.time.LocalDateTime;

/** CQRS Read DTO cho bảng dong_gop — đọc thẳng từ SQL, không nạp JPA Entity. */
public record DongGopDto(
        Long id, Long dotId, String tenDot, String maKhoanThu, String tenKhoanThu,
        Long hoId, String maHo, String maCanHo, String chuHo, BigDecimal soTien, String nguoiDong,
        String nguoiThu, LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu) {
}
