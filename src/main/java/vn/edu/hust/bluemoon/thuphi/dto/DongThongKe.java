package vn.edu.hust.bluemoon.thuphi.dto;


import java.math.BigDecimal;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;

/** US-015: một dòng thống kê thực thu của một khoản thu trong khoảng thời gian chọn. */
public record DongThongKe(String maKhoanThu, String tenKhoanThu, LoaiKhoanThu loai, Long soGiaoDich, BigDecimal tong) {
}
