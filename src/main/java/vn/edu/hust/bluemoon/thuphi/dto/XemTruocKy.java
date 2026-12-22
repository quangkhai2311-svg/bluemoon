package vn.edu.hust.bluemoon.thuphi.dto;

import java.math.BigDecimal;
import java.util.List;

/** Số liệu dự kiến trước khi lập kỳ; không ghi gì vào CSDL. kyTruoc null khi tháng trước chưa lập. */
public record XemTruocKy(
        int thang, int nam, BigDecimal donGia, long soHoLapDuoc, long soHoThieuDienTich, List<String> canThieuDienTich,
        BigDecimal tongDuKien, TinhHinhKy kyTruoc, boolean daLap) {
}
