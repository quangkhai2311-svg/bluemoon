package vn.edu.hust.bluemoon.thuphi.dto;

import jakarta.validation.constraints.NotBlank;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;

public record SuaKhoanThuForm(
        @NotBlank(message = "Chưa nhập tên khoản thu")
        @ToiDaTrim(entity = KhoanThu.class, field = "tenKhoanThu", tenHienThi = "Tên khoản thu") String tenKhoanThu,
        @ToiDaTrim(entity = KhoanThu.class, field = "ghiChu", tenHienThi = "Ghi chú") String ghiChu,
        boolean ngungApDung, Long phienBan) {
    public SuaKhoanThuForm {
        tenKhoanThu = Chuoi.chuanHoa(tenKhoanThu);
        ghiChu = Chuoi.chuanHoa(ghiChu);
    }
}
