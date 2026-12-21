package vn.edu.hust.bluemoon.thuphi.dto;

import vn.edu.hust.bluemoon.thuphi.entity.KyThu;

/** Kết quả lập (hoặc lập lại) một kỳ: số hộ vừa lập, số hộ chưa lập được, số hộ đã có từ trước. */
public record KetQuaLapKy(KyThu kyThu, boolean kyMoi, int soLapMoi, int soChuaLapDuoc, int soDaCo) {

    public String moTa() {
        StringBuilder s = new StringBuilder(kyMoi ? "Đã lập kỳ " : "Đã lập lại kỳ ").append(kyThu.getTen()).append(": ");
        s.append(soLapMoi).append(" hộ được tính số phải thu");
        if (soDaCo > 0) s.append(", ").append(soDaCo).append(" hộ đã có từ trước nên giữ nguyên");
        if (soChuaLapDuoc > 0) s.append(", ").append(soChuaLapDuoc).append(" hộ chưa lập được (xem cột Ghi chú)");
        return s.append('.').toString();
    }
}
