package vn.edu.hust.bluemoon.thuphi.dto;

import java.time.LocalDate;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;

public record DotDto(Long id, Long khoanThuId, String maKhoanThu, String tenKhoanThu, String tenDot,
                     LocalDate ngayBatDau, LocalDate ngayKetThuc, String nguoiMo) {
    public static DotDto tu(DotDongGop d) {
        return new DotDto(d.getId(), d.getKhoanThu().getId(), d.getKhoanThu().getMaKhoanThu(),
                d.getKhoanThu().getTenKhoanThu(), d.getTenDot(), d.getNgayBatDau(), d.getNgayKetThuc(), d.getNguoiMo());
    }
}
