package vn.edu.hust.bluemoon.thuphi.dto;

import jakarta.validation.constraints.NotBlank;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.SoTienHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;

public record DieuChinhPhaiThuForm(
        @SoTienHopLe(ten = "Số phải thu", duocBang0 = true) String soPhaiThuMoi,
        @NotBlank(message = "Chưa nhập lý do điều chỉnh")
        @ToiDaTrim(entity = KhoanPhaiThu.class, field = "lyDoDieuChinh", tenHienThi = "Lý do điều chỉnh") String lyDo,
        Long phienBan) {
    public DieuChinhPhaiThuForm {
        soPhaiThuMoi = Chuoi.chuanHoa(soPhaiThuMoi);
        lyDo = Chuoi.chuanHoa(lyDo);
    }
}
