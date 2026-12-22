package vn.edu.hust.bluemoon.cudan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import vn.edu.hust.bluemoon.chung.NgayThang;

/** Một dòng trong danh sách hộ xuất ra tệp. */
public record HoXuatDto(Long id, String maHo, String maCanHo, BigDecimal dienTich, String nguoiDaiDien,
                        String soDienThoai, long soNguoi, LocalDate ngayLap, LocalDate ngayDong) {

    public static final List<String> COT = List.of("Mã hộ", "Căn hộ", "Diện tích (m²)", "Chủ hộ / người đại diện",
            "Điện thoại", "Số người đang ở", "Ngày lập", "Tình trạng");

    public List<Object> giaTriExcel() {
        return Arrays.asList(maHo, maCanHo, dienTich, nguoiDaiDien, soDienThoai, soNguoi,
                ngayLap.format(NgayThang.HIEN_THI),
                ngayDong == null ? "Đang ở" : "Đã đóng từ " + ngayDong.format(NgayThang.HIEN_THI));
    }
}
