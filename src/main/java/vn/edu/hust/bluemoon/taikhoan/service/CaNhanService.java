package vn.edu.hust.bluemoon.taikhoan.service;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.BangGhiBoSung;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.taikhoan.dto.DoiMatKhauForm;
import vn.edu.hust.bluemoon.taikhoan.dto.TaiKhoanDto;
import vn.edu.hust.bluemoon.taikhoan.dto.ThongTinCaNhanForm;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.repo.TaiKhoanRepository;

/** US-018: người dùng tự đổi mật khẩu và sửa thông tin cá nhân của tài khoản đang đăng nhập. */
@Service
@Transactional
@PreAuthorize("isAuthenticated()")
public class CaNhanService {

    private final TaiKhoanRepository taiKhoanRepo;
    private final DbGateway db;
    private final PasswordEncoder encoder;

    public CaNhanService(TaiKhoanRepository taiKhoanRepo, DbGateway db, PasswordEncoder encoder) {
        this.taiKhoanRepo = taiKhoanRepo;
        this.db = db;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public TaiKhoanDto thongTinDto(String tenDangNhap) {
        return db.docCaNhan(TaiKhoan.class, tenDangNhap, () -> taiKhoanRepo.layDtoTheoTenDangNhap(tenDangNhap))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy tài khoản"));
    }

    /**
     * AC1: đúng mật khẩu cũ, mật khẩu mới 8–64 ký tự, nhập lại khớp thì đổi; lần đăng nhập sau chỉ mật khẩu mới dùng được.
     * AC2: sai mật khẩu cũ, nhập lại không khớp hoặc độ dài ngoài 8–64 thì từ chối, mật khẩu giữ nguyên.
     */
    @BangGhiBoSung(TaiKhoan.class)
    public void doiMatKhau(String tenDangNhap, DoiMatKhauForm f) {
        TaiKhoan tk = khoa(tenDangNhap);
        KiemTra kt = KiemTra.tu(f);
        if (!kt.coLoi("matKhauCu")) {
            kt.neu(!encoder.matches(f.getMatKhauCu(), tk.getMatKhau()), "matKhauCu", "Mật khẩu hiện tại không đúng");
        }
        if (!kt.coLoi("matKhauMoi")) {
            kt.neu(!TaiKhoanService.doDaiHopLe(f.getMatKhauMoi()), "matKhauMoi", TaiKhoanService.THONG_BAO_DO_DAI);
        }
        if (!kt.coLoi("nhapLai") && !kt.coLoi("matKhauMoi")) {
            kt.neu(!f.getMatKhauMoi().equals(f.getNhapLai()), "nhapLai", "Nhập lại không khớp với mật khẩu mới");
        }
        kt.nemNeuCoLoi();
        tk.doiMatKhau(encoder.encode(f.getMatKhauMoi()));
    }

    /** AC3: sửa họ tên, số điện thoại của chính mình. */
    @BangGhiBoSung(TaiKhoan.class)
    public TaiKhoanDto capNhatThongTin(String tenDangNhap, ThongTinCaNhanForm f) {
        TaiKhoan tk = khoa(tenDangNhap);
        KiemTra.tu(f).nemNeuCoLoi();
        tk.capNhatThongTin(KiemTra.chuanHoa(f.getHoTen()), KiemTra.chuanHoa(f.getSoDienThoai()));
        return thongTinDto(tenDangNhap);
    }

    private TaiKhoan khoa(String tenDangNhap) {
        return db.ghiCaNhan(TaiKhoan.class, tenDangNhap,
                        () -> taiKhoanRepo.timIdTheoTenDangNhap(tenDangNhap).flatMap(taiKhoanRepo::khoaTheoId))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy tài khoản"));
    }
}
