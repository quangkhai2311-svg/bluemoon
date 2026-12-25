package vn.edu.hust.bluemoon.taikhoan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import vn.edu.hust.bluemoon.cauhinh.db.KhongTrung;
import vn.edu.hust.bluemoon.cauhinh.db.PhaiCo;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.MaVaiTroDaCo;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.TenDangNhapDaCo;

public record DangKyRequest(
        @NotBlank(message = "Chưa nhập tên đăng nhập")
        @ToiDaTrim(entity = TaiKhoan.class, field = "tenDangNhap", tenHienThi = "Tên đăng nhập")
        @Pattern(regexp = "(?i)(?!system$)[A-Za-z0-9._-]{3,}", message = "Tên đăng nhập tối thiểu 3 ký tự, chỉ gồm chữ không dấu, số, dấu . _ - và không dùng tên hệ thống")
        @KhongTrung(value = TenDangNhapDaCo.class, message = "Tên đăng nhập đã tồn tại") String tenDangNhap,
        @NotBlank(message = "Chưa nhập họ tên")
        @ToiDaTrim(entity = TaiKhoan.class, field = "hoTen", tenHienThi = "Họ tên") String hoTen,
        @NotBlank(message = "Chưa nhập mật khẩu") @MatKhauHopLe String matKhau,
        @NotBlank(message = "Chưa nhập vai trò")
        @ToiDaTrim(entity = TaiKhoan.class, field = "maVaiTro", tenHienThi = "Vai trò")
        @PhaiCo(value = MaVaiTroDaCo.class, message = "Vai trò không tồn tại") String vaiTro) {

    public DangKyRequest {
        tenDangNhap = Chuoi.chuanHoa(tenDangNhap);
        hoTen = Chuoi.chuanHoa(hoTen);
        vaiTro = Chuoi.ma(vaiTro);
    }

    /** Không để mật khẩu lọt vào log khi in đối tượng. */
    @Override
    public String toString() {
        return "DangKyRequest[" + tenDangNhap + "]";
    }
}
