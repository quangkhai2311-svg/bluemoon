package vn.edu.hust.bluemoon.thuphi.dto;


import java.math.BigDecimal;
import java.time.LocalDateTime;

/** CQRS Read DTO cho bảng lan_nop — đọc thẳng từ SQL, không nạp JPA Entity. */
public record LanNopDto(
        Long id, Long khoanPhaiThuId, String maHo, String maCanHo, String chuHo, String maKhoanThu,
        String tenKhoanThu, int nam, int thang, BigDecimal soTien, String nguoiNop,
        String nguoiThu, LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu) {
}
