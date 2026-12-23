package vn.edu.hust.bluemoon.taikhoan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import vn.edu.hust.bluemoon.cauhinh.db.KhongTrung;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.TaoMoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.MaVaiTroDaCo;

public record VaiTroRequest(
        @NotBlank(groups = TaoMoi.class, message = "Chưa nhập mã vai trò")
        @ToiDaTrim(entity = VaiTroEntity.class, field = "maVaiTro", tenHienThi = "Mã vai trò")
        @Pattern(groups = TaoMoi.class, regexp = "[A-Za-z0-9_]{2,}", message = "Mã vai trò tối thiểu 2 ký tự (chữ không dấu, số, _)")
        @KhongTrung(groups = TaoMoi.class, value = MaVaiTroDaCo.class, message = "Mã vai trò đã tồn tại") String maVaiTro,
        @NotBlank(message = "Chưa nhập tên vai trò")
        @ToiDaTrim(entity = VaiTroEntity.class, field = "tenVaiTro", tenHienThi = "Tên vai trò") String tenVaiTro,
        @QuyenHopLe String quyenChuoi,
        Long phienBan) {

    public VaiTroRequest {
        maVaiTro = Chuoi.ma(maVaiTro);
        tenVaiTro = Chuoi.chuanHoa(tenVaiTro);
    }
}
