package vn.edu.hust.bluemoon.thuphi.dto;

import java.math.BigDecimal;
import vn.edu.hust.bluemoon.thuphi.entity.HinhThucThanhToan;

/** Tổng thực thu nhóm theo hình thức thanh toán (Tiền mặt / Chuyển khoản). */
public record TongHinhThuc(HinhThucThanhToan hinhThuc, long soGiaoDich, BigDecimal tong) {
}
