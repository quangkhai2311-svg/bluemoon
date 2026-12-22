package vn.edu.hust.bluemoon.thuphi.dto;

import jakarta.validation.constraints.NotBlank;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;

public record DieuChinhPhaiThuForm(
        String soPhaiThuMoi,
        @NotBlank(message = "Chưa nhập lý do điều chỉnh")
        @ToiDaTrim(entity = KhoanPhaiThu.class, field = "lyDoDieuChinh", tenHienThi = "Lý do điều chỉnh") String lyDo) {
}
