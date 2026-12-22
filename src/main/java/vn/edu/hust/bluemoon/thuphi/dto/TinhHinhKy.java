package vn.edu.hust.bluemoon.thuphi.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Tình hình thu của một kỳ: phải thu, đã thu, còn thiếu và tỷ lệ. */
public record TinhHinhKy(
        Long kyThuId, String maKhoanThu, String tenKhoanThu, int nam, int thang, BigDecimal donGia, boolean daChot,
        long soHo, long soHoNopDu, long soHoChuaLap, BigDecimal phaiThu, BigDecimal daThu) {

    public BigDecimal getConThieu() {
        return phaiThu.subtract(daThu);
    }

    /** Phần trăm đã thu, một chữ số lẻ; null khi không có gì để thu. Làm tròn xuống để 99,99% không hiện thành thu đủ. */
    public BigDecimal getTyLe() {
        return phaiThu.signum() == 0 ? null
                : daThu.multiply(BigDecimal.valueOf(100)).divide(phaiThu, 1, RoundingMode.DOWN);
    }
}
