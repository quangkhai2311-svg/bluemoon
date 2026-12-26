package vn.edu.hust.bluemoon.taikhoan.service;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.db.BangGhiBoSung;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.TheoLuat;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.taikhoan.dto.DoiMatKhauForm;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto;
import vn.edu.hust.bluemoon.taikhoan.dto.ThongTinCaNhanForm;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.IdTaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.ThongTinTaiKhoan;

/** US-018: người dùng tự đổi mật khẩu và sửa thông tin cá nhân của tài khoản đang đăng nhập. */
@Service
@Transactional
@PreAuthorize("isAuthenticated()")
public class CaNhanService {

    private final DbGateway db;
    private final PasswordEncoder encoder;
    private final NhatKyKiemToanService nhatKy;

    CaNhanService(DbGateway db, PasswordEncoder encoder, NhatKyKiemToanService nhatKy) {
        this.db = db;
        this.encoder = encoder;
        this.nhatKy = nhatKy;
    }

    @Transactional(readOnly = true)
    public TaiKhoanDto thongTinDto(String tenDangNhap) {
        return db.hoiCaNhan(tenDangNhap, new ThongTinTaiKhoan(tenDangNhap))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy tài khoản"));
    }

    /**
     * AC1: đúng mật khẩu cũ, mật khẩu mới 8–64 ký tự, nhập lại khớp thì đổi; lần đăng nhập sau chỉ mật khẩu mới dùng được.
     * AC2: sai mật khẩu cũ, nhập lại không khớp hoặc độ dài ngoài 8–64 thì từ chối, mật khẩu giữ nguyên.
     */
    @BangGhiBoSung(TaiKhoan.class)
    @TheoLuat(LuatTaiKhoan.DoiMatKhau.class)
    public void doiMatKhau(String tenDangNhap, @Valid DoiMatKhauForm f) {
        TaiKhoan taiKhoan = layCuaMinh(tenDangNhap);
        taiKhoan.doiMatKhau(encoder.encode(f.getMatKhauMoi()));
        nhatKy.ghi("DOI_MAT_KHAU", taiKhoan.getTenDangNhap(), "Người dùng tự đổi mật khẩu");
    }

    /** AC3: sửa họ tên, số điện thoại của chính mình. */
    @BangGhiBoSung(TaiKhoan.class)
    public TaiKhoanDto capNhatThongTin(String tenDangNhap, @Valid ThongTinCaNhanForm f) {
        layCuaMinh(tenDangNhap).capNhatThongTin(f.getHoTen(), f.getSoDienThoai());
        return thongTinDto(tenDangNhap);
    }

    private TaiKhoan layCuaMinh(String tenDangNhap) {
        return db.layCaNhanDeSua(TaiKhoan.class, tenDangNhap, new IdTaiKhoan(tenDangNhap));
    }
}
