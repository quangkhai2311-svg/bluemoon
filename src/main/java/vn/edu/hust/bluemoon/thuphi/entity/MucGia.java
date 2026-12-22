package vn.edu.hust.bluemoon.thuphi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Đơn giá của khoản thu kể từ một tháng; tháng hiệu lực là khóa trong bảng giá của khoản thu. */
@Embeddable
public record MucGia(
        @Column(name = "don_gia", nullable = false, precision = 15, scale = 2) BigDecimal donGia,
        @Column(name = "nguoi_dat", nullable = false, length = 50) String nguoiDat,
        @Column(name = "thoi_diem_dat", nullable = false) LocalDateTime thoiDiemDat) {
}
