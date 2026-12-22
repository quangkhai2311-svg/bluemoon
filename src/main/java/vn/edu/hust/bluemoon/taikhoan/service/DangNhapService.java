package vn.edu.hust.bluemoon.taikhoan.service;

import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.edu.hust.bluemoon.cauhinh.baomat.GioiHanDangNhap;
import vn.edu.hust.bluemoon.cauhinh.baomat.JwtService;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService.ThongTinXacThuc;

@Service
public class DangNhapService {
    private static final Logger log = LoggerFactory.getLogger(DangNhapService.class);
    private static final int TEN_TOI_DA = BangEntity.doDaiCot(TaiKhoan.class, "tenDangNhap");

    private final TaiKhoanService taiKhoan;
    private final TaiKhoanCacheService phien;
    private final JwtService jwt;
    private final GioiHanDangNhap gioiHan;
    private final NhatKyKiemToanService nhatKy;

    public DangNhapService(TaiKhoanService taiKhoan, TaiKhoanCacheService phien, JwtService jwt, GioiHanDangNhap gioiHan,
                           NhatKyKiemToanService nhatKy) {
        this.taiKhoan = taiKhoan;
        this.phien = phien;
        this.jwt = jwt;
        this.gioiHan = gioiHan;
        this.nhatKy = nhatKy;
    }

    public sealed interface KetQua permits TuChoi, ThanhCong {}
    public enum TuChoi implements KetQua { QUA_GIOI_HAN, SAI_THONG_TIN }
    public record ThanhCong(String token, ThongTinXacThuc nguoiDung) implements KetQua {}

    public KetQua dangNhap(String diaChi, String tenDangNhap, String matKhau) {
        String ten = tenDangNhap == null ? "" : tenDangNhap.trim().toLowerCase(Locale.ROOT);
        String khoa = diaChi + ":" + (ten.length() > TEN_TOI_DA ? ten.substring(0, TEN_TOI_DA) : ten);
        var luot = gioiHan.thu(khoa);
        if (luot != GioiHanDangNhap.KetQua.CHO_PHEP) {
            if (luot == GioiHanDangNhap.KetQua.VUA_CHAN) ghiNhatKy("CHAN_DANG_NHAP", ten, diaChi);
            return TuChoi.QUA_GIOI_HAN;
        }
        var tk = taiKhoan.xacThucDangNhap(tenDangNhap, matKhau).orElse(null);
        var tt = tk == null ? null : hienTai(tk.getTenDangNhap()).orElse(null);
        if (tt == null || tt.phienBan() != tk.getPhienBan()) {
            ghiNhatKy("DANG_NHAP_SAI", ten, diaChi);
            return TuChoi.SAI_THONG_TIN;
        }
        gioiHan.xoa(khoa);
        return new ThanhCong(jwt.taoToken(tk.getTenDangNhap(), tk.getPhienBan()), tt);
    }

    /**
     * Tên không có trong hệ thống thì chỉ ghi log và không ghi tên đó ra: người dùng hay gõ nhầm mật khẩu vào ô tên,
     * và kẻ dò tên không làm phình được bảng nhật ký.
     */
    private void ghiNhatKy(String hanhDong, String ten, String diaChi) {
        phien.lay(ten).ifPresentOrElse(
                tk -> nhatKy.ghi(hanhDong, tk.tenDangNhap(), "Từ địa chỉ " + diaChi),
                () -> log.warn("{} với tên không tồn tại, từ địa chỉ {}", hanhDong, diaChi));
    }

    public Optional<ThongTinXacThuc> hienTai(String ten) {
        return phien.lay(ten).filter(ThongTinXacThuc::hoatDong);
    }
}
