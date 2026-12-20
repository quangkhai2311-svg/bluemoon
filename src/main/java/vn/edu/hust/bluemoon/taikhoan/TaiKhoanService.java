package vn.edu.hust.bluemoon.taikhoan;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.BangDb;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NghiepVuException;

/** US-017: quản trị viên đăng ký tài khoản, gán vai trò động, khóa và mở khóa. */
@Service
@Transactional
public class TaiKhoanService {

    static final int DO_DAI_MAT_KHAU_TOI_THIEU = 8;
    /** BCrypt chỉ dùng 72 byte đầu; giới hạn 64 ký tự để mật khẩu dài không bị cắt ngầm. */
    static final int DO_DAI_MAT_KHAU_TOI_DA = 64;

    private final TaiKhoanRepository taiKhoanRepo;
    private final VaiTroRepository vaiTroRepo;
    private final DbGateway db;
    private final PasswordEncoder encoder;
    private final String tenAdminGoc;

    public TaiKhoanService(TaiKhoanRepository taiKhoanRepo, VaiTroRepository vaiTroRepo,
                           DbGateway db, PasswordEncoder encoder,
                           @Value("${bluemoon.quan-tri.ten-dang-nhap:admin}") String tenAdminGoc) {
        this.taiKhoanRepo = taiKhoanRepo;
        this.vaiTroRepo = vaiTroRepo;
        this.db = db;
        this.encoder = encoder;
        this.tenAdminGoc = tenAdminGoc;
    }

    @PreAuthorize("@quyen.choPhep('tai_khoan:w')")
    public TaiKhoan dangKy(TaiKhoanForm f) {
        return dangKyVoiMaVaiTro(f.getTenDangNhap(), f.getHoTen(), f.getMatKhau(),
                f.getVaiTro() == null ? null : f.getVaiTro().name());
    }

    @PreAuthorize("@quyen.choPhep('tai_khoan:w')")
    public TaiKhoan dangKyVoiMaVaiTro(String tenDangNhap, String hoTen, String matKhau, String maVaiTro) {
        String ten = KiemTra.chuanHoa(tenDangNhap);
        String maVt = KiemTra.chuanHoa(maVaiTro);
        KiemTra kt = new KiemTra()
                .batBuoc("tenDangNhap", ten, "tên đăng nhập")
                .batBuoc("hoTen", KiemTra.chuanHoa(hoTen), "họ tên")
                .batBuoc("matKhau", matKhau, "mật khẩu")
                .batBuoc("vaiTro", maVt, "vai trò");
        if (!kt.coLoi("tenDangNhap")) {
            kt.neu(!ten.matches("[A-Za-z0-9._-]{3,50}"), "tenDangNhap", "Tên đăng nhập 3–50 ký tự, chỉ gồm chữ không dấu, số, dấu . _ -")
              .neu(db.doc(BangDb.TAI_KHOAN, () -> taiKhoanRepo.existsByTenDangNhapIgnoreCase(ten)), "tenDangNhap", "Tên đăng nhập đã tồn tại");
        }
        if (!kt.coLoi("matKhau")) {
            kt.neu(!doDaiHopLe(matKhau), "matKhau", THONG_BAO_DO_DAI);
        }
        VaiTroEntity vt = null;
        if (!kt.coLoi("vaiTro")) {
            vt = vaiTroRepo.findByMaVaiTroIgnoreCase(maVt).orElse(null);
            kt.neu(vt == null, "vaiTro", "Vai trò không tồn tại");
        }
        kt.nemNeuCoLoi();
        String maVaiTroChuan = vt.getMaVaiTro();
        return db.ghi(BangDb.TAI_KHOAN, () -> taiKhoanRepo.save(
                new TaiKhoan(ten.toLowerCase(), encoder.encode(matKhau), hoTen.trim(), maVaiTroChuan)));
    }

    @PreAuthorize("@quyen.choPhep('tai_khoan:we')")
    public void doiMaVaiTro(Long id, String maVaiTro, String nguoiThucHien) {
        TaiKhoan tk = lay(id);
        String maVt = KiemTra.chuanHoa(maVaiTro);
        if (maVt == null) throw new NghiepVuException("vaiTro", "Chưa chọn vai trò");
        VaiTroEntity vt = vaiTroRepo.findByMaVaiTroIgnoreCase(maVt)
                .orElseThrow(() -> new NghiepVuException("vaiTro", "Vai trò không tồn tại"));
        if (tk.getTenDangNhap().equalsIgnoreCase(tenAdminGoc) && !VaiTro.QUAN_TRI.name().equalsIgnoreCase(vt.getMaVaiTro())) {
            throw new NghiepVuException("vaiTro", "Tài khoản quản trị tối cao luôn giữ vai trò QUAN_TRI (*:rwe)");
        }
        if (tk.getTenDangNhap().equalsIgnoreCase(nguoiThucHien) && !VaiTro.QUAN_TRI.name().equalsIgnoreCase(vt.getMaVaiTro())) {
            throw new NghiepVuException("vaiTro", "Không thể tự bỏ quyền quản trị của chính mình");
        }
        tk.doiMaVaiTro(vt.getMaVaiTro());
    }

    @PreAuthorize("@quyen.choPhep('tai_khoan:we')")
    public void khoa(Long id, String nguoiThucHien) {
        TaiKhoan tk = lay(id);
        if (tk.getTenDangNhap().equalsIgnoreCase(tenAdminGoc)) {
            throw new NghiepVuException("hoatDong", "Không thể khóa tài khoản quản trị tối cao");
        }
        if (tk.getTenDangNhap().equalsIgnoreCase(nguoiThucHien)) {
            throw new NghiepVuException("hoatDong", "Không thể tự khóa tài khoản đang dùng");
        }
        tk.datHoatDong(false);
    }

    @PreAuthorize("@quyen.choPhep('tai_khoan:we')")
    public void moKhoa(Long id) {
        TaiKhoan tk = lay(id);
        tk.datHoatDong(true);
    }

    static final String THONG_BAO_DO_DAI =
            "Mật khẩu từ " + DO_DAI_MAT_KHAU_TOI_THIEU + " đến " + DO_DAI_MAT_KHAU_TOI_DA + " ký tự";

    static boolean doDaiHopLe(String matKhau) {
        return matKhau.length() >= DO_DAI_MAT_KHAU_TOI_THIEU && matKhau.length() <= DO_DAI_MAT_KHAU_TOI_DA;
    }

    private TaiKhoan lay(Long id) {
        return db.ghi(BangDb.TAI_KHOAN, () -> taiKhoanRepo.khoaDeGhi(id))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy tài khoản"));
    }
}
