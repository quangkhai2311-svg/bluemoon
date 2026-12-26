package vn.edu.hust.bluemoon.taikhoan.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen;
import vn.edu.hust.bluemoon.cauhinh.baomat.QuyenChuoi;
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
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTro;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.DanhSachTaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.MaVaiTroDaCo;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.TaiKhoanTheoTen;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.VaiTroTheoMa;

/** US-017: quản trị viên đăng ký tài khoản, gán vai trò động, khóa và mở khóa. */
@Service
@Transactional
public class TaiKhoanService {

    /** Băm giả để cân bằng thời gian xác thực khi tài khoản không tồn tại hoặc đã khóa (chống dò tài khoản qua timing). */
    private final String bamGia;
    private final DbGateway db;
    private final PasswordEncoder encoder;
    private final NhatKyKiemToanService nhatKy;
    private final BoKiemTraQuyen quyen;
    private final VaiTroService vaiTroService;

    TaiKhoanService(DbGateway db, PasswordEncoder encoder, NhatKyKiemToanService nhatKy,
                    BoKiemTraQuyen quyen, VaiTroService vaiTroService) {
        this.db = db;
        this.encoder = encoder;
        this.bamGia = encoder.encode("bluemoon-timing-guard-placeholder");
        this.nhatKy = nhatKy;
        this.quyen = quyen;
        this.vaiTroService = vaiTroService;
    }

    @Transactional(readOnly = true)
    public List<TaiKhoanDto> dsDto(Pageable pageable) {
        return db.hoi(new DanhSachTaiKhoan(pageable));
    }

    /** US-016: xác thực đăng nhập (tên đăng nhập + mật khẩu + trạng thái hoạt động). */
    @DocHeThong
    @Transactional(readOnly = true)
    public Optional<TaiKhoan> xacThucDangNhap(String tenDangNhap, String matKhau) {
        if (matKhau == null) return Optional.empty();
        if (tenDangNhap == null || tenDangNhap.isBlank()) {
            encoder.matches(matKhau, bamGia);
            return Optional.empty();
        }
        String ten = tenDangNhap.trim();
        Optional<TaiKhoan> tim = db.hoiHeThong(new TaiKhoanTheoTen(ten))
                // So khớp chính xác bằng Java để tránh collation utf8mb4_0900_ai_ci của MySQL gộp biến thể có dấu ("ádmín" -> "admin")
                .filter(taiKhoan -> taiKhoan.getTenDangNhap().equalsIgnoreCase(ten));
        if (tim.isEmpty() || !tim.get().isHoatDong()) {
            encoder.matches(matKhau, bamGia);
            return Optional.empty();
        }
        return encoder.matches(matKhau, tim.get().getMatKhau()) ? tim : Optional.empty();
    }

    @YeuCauQuyen(ghi = TaiKhoan.class)
    public TaiKhoanDto dangKy(@Valid DangKyRequest f) {
        VaiTroEntity vaiTro = vaiTro(f.vaiTro());
        phaiBaoTrumVaiTro(vaiTro);
        TaiKhoan taiKhoan = db.them(new TaiKhoan(f.tenDangNhap().toLowerCase(Locale.ROOT), encoder.encode(f.matKhau()), f.hoTen(), vaiTro.getMaVaiTro()));
        nhatKy.ghi("TAO_TAI_KHOAN", taiKhoan.getTenDangNhap(), "Vai trò " + vaiTro.getMaVaiTro());
        return new TaiKhoanDto(taiKhoan.getId(), taiKhoan.getTenDangNhap(), taiKhoan.getHoTen(), taiKhoan.getMaVaiTro(),
                vaiTro.getTenVaiTro(), taiKhoan.isHoatDong(), taiKhoan.getSoDienThoai());
    }

    @YeuCauQuyen(ghiXuat = TaiKhoan.class)
    @TheoLuat(LuatTaiKhoan.DoiVaiTro.class)
    public void doiMaVaiTro(Long id, @NotBlank(message = "Chưa chọn vai trò")
            @PhaiCo(value = MaVaiTroDaCo.class, message = "Vai trò không tồn tại") String vaiTro, String nguoiThucHien) {
        TaiKhoan taiKhoan = db.layDeSua(TaiKhoan.class, id);
        phaiBaoTrumTaiKhoan(taiKhoan);
        VaiTroEntity moi = vaiTro(vaiTro);
        phaiBaoTrumVaiTro(moi);
        String cu = taiKhoan.getMaVaiTro();
        taiKhoan.doiMaVaiTro(moi.getMaVaiTro());
        nhatKy.ghi("DOI_VAI_TRO", taiKhoan.getTenDangNhap(), cu + " -> " + moi.getMaVaiTro());
    }

    @YeuCauQuyen(ghiXuat = TaiKhoan.class)
    @TheoLuat(LuatTaiKhoan.Khoa.class)
    public void khoa(Long id, String nguoiThucHien) {
        TaiKhoan taiKhoan = db.layDeSua(TaiKhoan.class, id);
        phaiBaoTrumTaiKhoan(taiKhoan);
        taiKhoan.datHoatDong(false);
        nhatKy.ghi("KHOA_TAI_KHOAN", taiKhoan.getTenDangNhap(), "Khóa tài khoản");
    }

    @YeuCauQuyen(ghiXuat = TaiKhoan.class)
    public void moKhoa(Long id) {
        TaiKhoan taiKhoan = db.layDeSua(TaiKhoan.class, id);
        phaiBaoTrumTaiKhoan(taiKhoan);
        taiKhoan.datHoatDong(true);
        nhatKy.ghi("MO_KHOA_TAI_KHOAN", taiKhoan.getTenDangNhap(), "Mở khóa tài khoản");
    }

    /** Người dùng quên mật khẩu. Đổi mật khẩu làm tăng phiên bản tài khoản nên các phiên cũ bị thu hồi. */
    @YeuCauQuyen(ghiXuat = TaiKhoan.class)
    @TheoLuat(LuatTaiKhoan.CapLaiMatKhau.class)
    public void capLaiMatKhau(Long id, @Valid CapLaiMatKhauRequest f, String nguoiThucHien) {
        TaiKhoan taiKhoan = db.layDeSua(TaiKhoan.class, id);
        phaiBaoTrumTaiKhoan(taiKhoan);
        taiKhoan.doiMatKhau(encoder.encode(f.matKhauMoi()));
        nhatKy.ghi("CAP_LAI_MAT_KHAU", taiKhoan.getTenDangNhap(), "Cấp lại mật khẩu");
    }

    private void phaiBaoTrumVaiTro(VaiTroEntity vaiTro) {
        if (quyen.laQuanTri()) return;
        String chuoi = VaiTro.QUAN_TRI.name().equalsIgnoreCase(vaiTro.getMaVaiTro()) ? QuyenChuoi.TOAN_QUYEN : vaiTro.getQuyenChuoi();
        if (!quyen.baoTrum(chuoi)) {
            throw new AccessDeniedException("Không có quyền cấp hoặc gán vai trò vượt quá quyền hạn hiện tại");
        }
    }

    private void phaiBaoTrumTaiKhoan(TaiKhoan taiKhoan) {
        if (quyen.laQuanTri()) return;
        if (VaiTro.QUAN_TRI.name().equalsIgnoreCase(taiKhoan.getMaVaiTro())) {
            throw new AccessDeniedException("Không có quyền tác động lên tài khoản quản trị");
        }
        if (!quyen.baoTrum(vaiTroService.quyenCua(taiKhoan.getMaVaiTro()))) {
            throw new AccessDeniedException("Không có quyền tác động lên tài khoản có quyền hạn cao hơn");
        }
    }

    private VaiTroEntity vaiTro(String ma) {
        return db.hoi(new VaiTroTheoMa(ma)).orElseThrow(() -> new KhongTimThayException("Không tìm thấy vai trò"));
    }
}
