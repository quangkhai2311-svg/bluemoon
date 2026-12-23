package vn.edu.hust.bluemoon.taikhoan.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DocHeThong;
import vn.edu.hust.bluemoon.cauhinh.db.PhaiCo;
import vn.edu.hust.bluemoon.cauhinh.db.TheoLuat;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.taikhoan.dto.CapLaiMatKhauRequest;
import vn.edu.hust.bluemoon.taikhoan.dto.DangKyRequest;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.DanhSachTaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.MaVaiTroDaCo;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.TaiKhoanTheoTen;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.VaiTroTheoMa;

/** US-017: quản trị viên đăng ký tài khoản, gán vai trò động, khóa và mở khóa. */
@Service
@Transactional
public class TaiKhoanService {

    private final DbGateway db;
    private final PasswordEncoder encoder;
    private final NhatKyKiemToanService nhatKy;

    TaiKhoanService(DbGateway db, PasswordEncoder encoder, NhatKyKiemToanService nhatKy) {
        this.db = db;
        this.encoder = encoder;
        this.nhatKy = nhatKy;
    }

    @Transactional(readOnly = true)
    public List<TaiKhoanDto> dsDto(Pageable pageable) {
        return db.hoi(new DanhSachTaiKhoan(pageable));
    }

    /** US-016: xác thực đăng nhập (tên đăng nhập + mật khẩu + trạng thái hoạt động). */
    @DocHeThong
    @Transactional(readOnly = true)
    public Optional<TaiKhoan> xacThucDangNhap(String tenDangNhap, String matKhau) {
        if (tenDangNhap == null || matKhau == null) return Optional.empty();
        return db.hoiHeThong(new TaiKhoanTheoTen(tenDangNhap.trim()))
                .filter(tk -> tk.isHoatDong() && encoder.matches(matKhau, tk.getMatKhau()));
    }

    @YeuCauQuyen(ghi = TaiKhoan.class)
    public TaiKhoanDto dangKy(@Valid DangKyRequest f) {
        VaiTroEntity vt = vaiTro(f.vaiTro());
        TaiKhoan tk = db.them(new TaiKhoan(f.tenDangNhap().toLowerCase(Locale.ROOT), encoder.encode(f.matKhau()), f.hoTen(), vt.getMaVaiTro()));
        return new TaiKhoanDto(tk.getId(), tk.getTenDangNhap(), tk.getHoTen(), tk.getMaVaiTro(),
                vt.getTenVaiTro(), tk.isHoatDong(), tk.getSoDienThoai());
    }

    @YeuCauQuyen(ghiXuat = TaiKhoan.class)
    @TheoLuat(LuatTaiKhoan.DoiVaiTro.class)
    public void doiMaVaiTro(Long id, @NotBlank(message = "Chưa chọn vai trò")
            @PhaiCo(value = MaVaiTroDaCo.class, message = "Vai trò không tồn tại") String vaiTro, String nguoiThucHien) {
        TaiKhoan tk = db.layDeSua(TaiKhoan.class, id);
        VaiTroEntity moi = vaiTro(vaiTro);
        String cu = tk.getMaVaiTro();
        tk.doiMaVaiTro(moi.getMaVaiTro());
        nhatKy.ghi("DOI_VAI_TRO", tk.getTenDangNhap(), cu + " -> " + moi.getMaVaiTro());
    }

    @YeuCauQuyen(ghiXuat = TaiKhoan.class)
    @TheoLuat(LuatTaiKhoan.Khoa.class)
    public void khoa(Long id, String nguoiThucHien) {
        TaiKhoan tk = db.layDeSua(TaiKhoan.class, id);
        tk.datHoatDong(false);
        nhatKy.ghi("KHOA_TAI_KHOAN", tk.getTenDangNhap(), "Khóa tài khoản");
    }

    @YeuCauQuyen(ghiXuat = TaiKhoan.class)
    public void moKhoa(Long id) {
        TaiKhoan tk = db.layDeSua(TaiKhoan.class, id);
        tk.datHoatDong(true);
        nhatKy.ghi("MO_KHOA_TAI_KHOAN", tk.getTenDangNhap(), "Mở khóa tài khoản");
    }

    /** Người dùng quên mật khẩu. Đổi mật khẩu làm tăng phiên bản tài khoản nên các phiên cũ bị thu hồi. */
    @YeuCauQuyen(ghiXuat = TaiKhoan.class)
    @TheoLuat(LuatTaiKhoan.CapLaiMatKhau.class)
    public void capLaiMatKhau(Long id, @Valid CapLaiMatKhauRequest f, String nguoiThucHien) {
        TaiKhoan tk = db.layDeSua(TaiKhoan.class, id);
        tk.doiMatKhau(encoder.encode(f.matKhauMoi()));
        nhatKy.ghi("CAP_LAI_MAT_KHAU", tk.getTenDangNhap(), "Cấp lại mật khẩu");
    }

    private VaiTroEntity vaiTro(String ma) {
        return db.hoi(new VaiTroTheoMa(ma)).orElseThrow(() -> new KhongTimThayException("Không tìm thấy vai trò"));
    }
}
