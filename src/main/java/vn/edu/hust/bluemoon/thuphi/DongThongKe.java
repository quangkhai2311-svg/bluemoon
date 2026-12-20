package vn.edu.hust.bluemoon.thuphi;

import java.math.BigDecimal;

/** US-015: một dòng thống kê thực thu của một khoản thu trong khoảng thời gian chọn. */
public record DongThongKe(String maKhoanThu, String tenKhoanThu, LoaiKhoanThu loai, Long soGiaoDich, BigDecimal tong) {
}
