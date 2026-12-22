package vn.edu.hust.bluemoon.taikhoan.service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.baomat.YeuCauQuyen;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.DocHeThong;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.taikhoan.dto.CapLaiMatKhauRequest;
import vn.edu.hust.bluemoon.taikhoan.dto.DangKyRequest;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanForm;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTro;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;
import vn.edu.hust.bluemoon.taikhoan.repo.TaiKhoanRepository;
import vn.edu.hust.bluemoon.taikhoan.repo.VaiTroRepository;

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
    private final NhatKyKiemToanService nhatKy;
    private final String tenAdminGoc;

    public TaiKhoanService(TaiKhoanRepository taiKhoanRepo, VaiTroRepository vaiTroRepo,
                           DbGateway db, PasswordEncoder encoder, NhatKyKiemToanService nhatKy,
                           @Value("${bluemoon.quan-tri.ten-dang-nhap:admin}") String tenAdminGoc) {
        this.taiKhoanRepo = taiKhoanRepo;
        this.vaiTroRepo = vaiTroRepo;
        this.db = db;
        this.encoder = encoder;
        this.nhatKy = nhatKy;
        this.tenAdminGoc = tenAdminGoc;
    }

    @Transactional(readOnly = true)
    public List<TaiKhoanDto> dsDto(Pageable pageable) {
        return db.doc(TaiKhoan.class, () -> taiKhoanRepo.dsDto(pageable));
    }

    /** US-016: xác thực đăng nhập (tên đăng nhập + mật khẩu + trạng thái hoạt động). */
    @DocHeThong
    @Transactional(readOnly = true)
    public Optional<TaiKhoan> xacThucDangNhap(String tenDangNhap, String matKhau) {
        if (tenDangNhap == null || matKhau == null) return Optional.empty();
        TaiKhoan tk = db.docHeThong(TaiKhoan.class, () -> taiKhoanRepo.findByTenDangNhapIgnoreCase(tenDangNhap.trim())).orElse(null);
        if (tk == null || !tk.isHoatDong() || !encoder.matches(matKhau, tk.getMatKhau())) {
            return Optional.empty();
        }
        return Optional.of(tk);
    }

    @YeuCauQuyen(ghi = TaiKhoan.class)
    public TaiKhoan dangKy(TaiKhoanForm f) {
        return tao(new DangKyRequest(f.getTenDangNhap(), f.getHoTen(), f.getMatKhau(),
                f.getVaiTro() == null ? null : f.getVaiTro().name())).taiKhoan();
    }

    @YeuCauQuyen(ghi = TaiKhoan.class)
    public TaiKhoanDto dangKyVoiMaVaiTro(DangKyRequest f) {
        KetQuaDangKy kq = tao(f);
        TaiKhoan tk = kq.taiKhoan();
        return new TaiKhoanDto(tk.getId(), tk.getTenDangNhap(), tk.getHoTen(), tk.getMaVaiTro(),
                kq.tenVaiTro(), tk.isHoatDong(), tk.getSoDienThoai());
    }

    private record KetQuaDangKy(TaiKhoan taiKhoan, String tenVaiTro) {}

    private KetQuaDangKy tao(DangKyRequest f) {
        String ten = KiemTra.chuanHoa(f.tenDangNhap());
        String hoTenChuan = KiemTra.chuanHoa(f.hoTen());
        String matKhau = f.matKhau();
        String maVt = KiemTra.chuanHoa(f.vaiTro());
        KiemTra kt = KiemTra.tu(f);
        if (!kt.coLoi("tenDangNhap")) {
            kt.neu(!ten.matches("[A-Za-z0-9._-]{3,}"), "tenDangNhap", "Tên đăng nhập tối thiểu 3 ký tự, chỉ gồm chữ không dấu, số, dấu . _ -")
              .neu(db.doc(TaiKhoan.class, () -> taiKhoanRepo.existsByTenDangNhapIgnoreCase(ten)),
                      "tenDangNhap", "Tên đăng nhập đã tồn tại");
        }
        if (!kt.coLoi("matKhau")) {
            kt.neu(!doDaiHopLe(matKhau), "matKhau", THONG_BAO_DO_DAI);
        }
        VaiTroEntity vt = null;
        if (!kt.coLoi("vaiTro")) {
            vt = db.doc(VaiTroEntity.class, () -> vaiTroRepo.findByMaVaiTroIgnoreCase(maVt)).orElse(null);
            kt.neu(vt == null, "vaiTro", "Vai trò không tồn tại");
        }
        kt.nemNeuCoLoi();
        TaiKhoan moi = new TaiKhoan(ten.toLowerCase(Locale.ROOT), encoder.encode(matKhau), hoTenChuan, vt.getMaVaiTro());
        TaiKhoan tk = db.ghi(TaiKhoan.class, () -> taiKhoanRepo.save(moi));
        return new KetQuaDangKy(tk, vt.getTenVaiTro());
    }

    @YeuCauQuyen(ghiXuat = TaiKhoan.class)
    public void doiMaVaiTro(Long id, String maVaiTro, String nguoiThucHien) {
        TaiKhoan tk = lay(id);
        String maVt = KiemTra.chuanHoa(maVaiTro);
        if (maVt == null) throw new NghiepVuException("vaiTro", "Chưa chọn vai trò");
        VaiTroEntity vt = db.doc(VaiTroEntity.class, () -> vaiTroRepo.findByMaVaiTroIgnoreCase(maVt))
                .orElseThrow(() -> new NghiepVuException("vaiTro", "Vai trò không tồn tại"));
        if (tk.getTenDangNhap().equalsIgnoreCase(tenAdminGoc) && !VaiTro.QUAN_TRI.name().equalsIgnoreCase(vt.getMaVaiTro())) {
            throw new NghiepVuException("vaiTro", "Tài khoản quản trị tối cao luôn giữ vai trò QUAN_TRI (*:rwe)");
        }
        if (tk.getTenDangNhap().equalsIgnoreCase(nguoiThucHien) && !VaiTro.QUAN_TRI.name().equalsIgnoreCase(vt.getMaVaiTro())) {
            throw new NghiepVuException("vaiTro", "Không thể tự bỏ quyền quản trị của chính mình");
        }
        String maVaiTroCu = tk.getMaVaiTro();
        tk.doiMaVaiTro(vt.getMaVaiTro());
        nhatKy.ghi("DOI_VAI_TRO", tk.getTenDangNhap(), maVaiTroCu + " -> " + vt.getMaVaiTro());
    }

    @YeuCauQuyen(ghiXuat = TaiKhoan.class)
    public void khoa(Long id, String nguoiThucHien) {
        TaiKhoan tk = lay(id);
        if (tk.getTenDangNhap().equalsIgnoreCase(tenAdminGoc)) {
            throw new NghiepVuException("hoatDong", "Không thể khóa tài khoản quản trị tối cao");
        }
        if (tk.getTenDangNhap().equalsIgnoreCase(nguoiThucHien)) {
            throw new NghiepVuException("hoatDong", "Không thể tự khóa tài khoản đang dùng");
        }
        tk.datHoatDong(false);
        nhatKy.ghi("KHOA_TAI_KHOAN", tk.getTenDangNhap(), "Khóa tài khoản");
    }

    @YeuCauQuyen(ghiXuat = TaiKhoan.class)
    public void moKhoa(Long id) {
        TaiKhoan tk = lay(id);
        tk.datHoatDong(true);
        nhatKy.ghi("MO_KHOA_TAI_KHOAN", tk.getTenDangNhap(), "Mở khóa tài khoản");
    }

    /** Người dùng quên mật khẩu. Đổi mật khẩu làm tăng phiên bản tài khoản nên các phiên cũ bị thu hồi. */
    @YeuCauQuyen(ghiXuat = TaiKhoan.class)
    public void capLaiMatKhau(Long id, CapLaiMatKhauRequest f, String nguoiThucHien) {
        KiemTra kt = KiemTra.tu(f);
        if (!kt.coLoi("matKhauMoi")) kt.neu(!doDaiHopLe(f.matKhauMoi()), "matKhauMoi", THONG_BAO_DO_DAI);
        kt.nemNeuCoLoi();
        TaiKhoan tk = lay(id);
        if (tk.getTenDangNhap().equalsIgnoreCase(nguoiThucHien)) {
            throw new NghiepVuException("chung", "Tài khoản của mình thì đổi ở trang Cá nhân");
        }
        if (tk.getTenDangNhap().equalsIgnoreCase(tenAdminGoc)) {
            throw new NghiepVuException("chung", "Không cấp lại mật khẩu cho tài khoản quản trị tối cao");
        }
        tk.doiMatKhau(encoder.encode(f.matKhauMoi()));
        nhatKy.ghi("CAP_LAI_MAT_KHAU", tk.getTenDangNhap(), "Cấp lại mật khẩu");
    }

    static final String THONG_BAO_DO_DAI =
            "Mật khẩu từ " + DO_DAI_MAT_KHAU_TOI_THIEU + " đến " + DO_DAI_MAT_KHAU_TOI_DA + " ký tự";

    static boolean doDaiHopLe(String matKhau) {
        return matKhau.length() >= DO_DAI_MAT_KHAU_TOI_THIEU && matKhau.length() <= DO_DAI_MAT_KHAU_TOI_DA;
    }

    private TaiKhoan lay(Long id) {
        return db.khoaDeGhi(TaiKhoan.class, id)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy tài khoản"));
    }
}
