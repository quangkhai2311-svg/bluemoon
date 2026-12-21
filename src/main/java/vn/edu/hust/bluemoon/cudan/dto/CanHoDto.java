package vn.edu.hust.bluemoon.cudan.dto;


import java.math.BigDecimal;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;

/** CQRS Read DTO cho căn hộ: nạp trực tiếp từ SQL Projection, không tạo JPA Entity. */
public record CanHoDto(Long id, String maCanHo, Integer tang, BigDecimal dienTich, String ghiChu, Long phienBan) {
    public static CanHoDto tu(CanHo c) {
        return new CanHoDto(c.getId(), c.getMaCanHo(), c.getTang(), c.getDienTich(), c.getGhiChu(), c.getPhienBan());
    }
}
