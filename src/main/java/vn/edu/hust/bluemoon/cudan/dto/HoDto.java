package vn.edu.hust.bluemoon.cudan.dto;


import java.math.BigDecimal;
import java.time.LocalDate;
import vn.edu.hust.bluemoon.cudan.entity.Ho;

/** CQRS Read DTO cho hộ: nạp trực tiếp từ SQL Projection (JOIN can_ho), không tạo JPA Entity. */
public record HoDto(Long id, String maHo, Long canHoId, String maCanHo, BigDecimal dienTich,
                    String nguoiDaiDien, String soDienThoai, LocalDate ngayLap, Long phienBan,
                    Long chuHoId, LocalDate ngayDong) {
    public static HoDto tu(Ho h) {
        return new HoDto(h.getId(), h.getMaHo(), h.getCanHo().getId(), h.getCanHo().getMaCanHo(),
                h.getCanHo().getDienTich(), h.getNguoiDaiDien(), h.getSoDienThoai(), h.getNgayLap(), h.getPhienBan(),
                h.getChuHoId(), h.getNgayNgungHoatDong());
    }
}
