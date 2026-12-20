package vn.edu.hust.bluemoon.taikhoan;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cauhinh.DbGateway;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.KiemTra;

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

    /**
     * AC1: đúng mật khẩu cũ, mật khẩu mới 8–64 ký tự, nhập lại khớp thì đổi; lần đăng nhập sau chỉ mật khẩu mới dùng được.
     * AC2: sai mật khẩu cũ, nhập lại không khớp hoặc độ dài ngoài 8–64 thì từ chối, mật khẩu giữ nguyên.
     */
    public void doiMatKhau(String tenDangNhap, DoiMatKhauForm f) {
        TaiKhoan tk = khoa(tenDangNhap);
        KiemTra kt = new KiemTra()
                .batBuoc("matKhauCu", f.getMatKhauCu(), "mật khẩu hiện tại")
                .batBuoc("matKhauMoi", f.getMatKhauMoi(), "mật khẩu mới")
                .batBuoc("nhapLai", f.getNhapLai(), "lại mật khẩu mới");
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
    public TaiKhoan capNhatThongTin(String tenDangNhap, ThongTinCaNhanForm f) {
        TaiKhoan tk = khoa(tenDangNhap);
        String hoTen = KiemTra.chuanHoa(f.getHoTen());
        String sdt = KiemTra.chuanHoa(f.getSoDienThoai());
        new KiemTra()
                .batBuoc("hoTen", hoTen, "họ tên")
                .neu(hoTen != null && hoTen.length() > 100, "hoTen", "Họ tên tối đa 100 ký tự")
                .neu(sdt != null && !sdt.matches("[0-9 +().-]{8,20}"), "soDienThoai", "Số điện thoại không hợp lệ")
                .nemNeuCoLoi();
        tk.capNhatThongTin(hoTen, sdt);
        return tk;
    }

    private TaiKhoan khoa(String tenDangNhap) {
        return db.ghiCaNhan(tenDangNhap, () -> taiKhoanRepo.khoaTheoTenDangNhap(tenDangNhap))
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy tài khoản"));
    }
}
