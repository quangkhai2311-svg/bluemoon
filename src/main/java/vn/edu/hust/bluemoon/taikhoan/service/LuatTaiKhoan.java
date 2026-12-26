package vn.edu.hust.bluemoon.taikhoan.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import vn.edu.hust.bluemoon.cauhinh.db.DaLay;
import vn.edu.hust.bluemoon.cauhinh.db.Luat;
import vn.edu.hust.bluemoon.taikhoan.dto.DoiMatKhauForm;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTro;

/** Hệ thống luôn còn người quản trị: tài khoản gốc không bị khóa hay hạ quyền, và không ai tự làm vậy với mình. */
final class LuatTaiKhoan {

    private LuatTaiKhoan() {
    }

    private interface TrenTaiKhoan {
        DaLay d();
        Long id();
        String nguoiThucHien();

        default TaiKhoan taiKhoan() {
            return d().mot(TaiKhoan.class, id());
        }

        default boolean laChinhMinh() {
            return taiKhoan().getTenDangNhap().equalsIgnoreCase(nguoiThucHien());
        }
    }

    record DoiVaiTro(DaLay d, QuanTriGoc goc, Long id, String vaiTro, String nguoiThucHien) implements TrenTaiKhoan {
        private boolean vanLaQuanTri() {
            return VaiTro.QUAN_TRI.name().equalsIgnoreCase(vaiTro);
        }

        @Luat(truong = "vaiTro", loi = "Tài khoản quản trị tối cao luôn giữ vai trò QUAN_TRI (*:rwe)")
        boolean gocLuonLaQuanTri() {
            return vanLaQuanTri() || !goc.laTaiKhoanGoc(taiKhoan());
        }

        @Luat(truong = "vaiTro", loi = "Không thể tự bỏ quyền quản trị của chính mình")
        boolean khongTuBoQuyen() {
            return vanLaQuanTri() || !laChinhMinh();
        }
    }

    record Khoa(DaLay d, QuanTriGoc goc, Long id, String nguoiThucHien) implements TrenTaiKhoan {
        @Luat(truong = "hoatDong", loi = "Không thể khóa tài khoản quản trị tối cao")
        boolean khongKhoaGoc() {
            return !goc.laTaiKhoanGoc(taiKhoan());
        }

        @Luat(truong = "hoatDong", loi = "Không thể tự khóa tài khoản đang dùng")
        boolean khongTuKhoa() {
            return !laChinhMinh();
        }
    }

    record CapLaiMatKhau(DaLay d, QuanTriGoc goc, Long id, String nguoiThucHien) implements TrenTaiKhoan {
        @Luat(loi = "Tài khoản của mình thì đổi ở trang Cá nhân")
        boolean khongTuCapLai() {
            return !laChinhMinh();
        }

        @Luat(loi = "Không cấp lại mật khẩu cho tài khoản quản trị tối cao")
        boolean khongCapLaiChoGoc() {
            return !goc.laTaiKhoanGoc(taiKhoan());
        }
    }

    record DoiMatKhau(DaLay d, PasswordEncoder encoder, DoiMatKhauForm f) {
        @Luat(truong = "matKhauCu", loi = "Mật khẩu hiện tại không đúng")
        boolean dungMatKhauCu() {
            return d.het(TaiKhoan.class).stream().allMatch(taiKhoan -> encoder.matches(f.getMatKhauCu(), taiKhoan.getMatKhau()));
        }
    }
}
