package vn.edu.hust.bluemoon.taikhoan.service;

import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import vn.edu.hust.bluemoon.cauhinh.baomat.GioiHanDangNhap;
import vn.edu.hust.bluemoon.cauhinh.baomat.JwtService;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService.ThongTinXacThuc;

@Service
public class DangNhapService {
    private final TaiKhoanService taiKhoan;
    private final TaiKhoanCacheService phien;
    private final JwtService jwt;
    private final GioiHanDangNhap gioiHan;

    public DangNhapService(TaiKhoanService taiKhoan, TaiKhoanCacheService phien, JwtService jwt, GioiHanDangNhap gioiHan) {
        this.taiKhoan = taiKhoan;
        this.phien = phien;
        this.jwt = jwt;
        this.gioiHan = gioiHan;
    }

    public sealed interface KetQua permits TuChoi, ThanhCong {}
    public enum TuChoi implements KetQua { QUA_GIOI_HAN, SAI_THONG_TIN }
    public record ThanhCong(String token, ThongTinXacThuc nguoiDung) implements KetQua {}

    public KetQua dangNhap(String diaChi, String tenDangNhap, String matKhau) {
        String ten = tenDangNhap == null ? "" : tenDangNhap.trim().toLowerCase(Locale.ROOT);
        String khoa = (diaChi == null ? "local" : diaChi) + ":" + ten;
        if (gioiHan.biChan(khoa)) return TuChoi.QUA_GIOI_HAN;
        var tk = taiKhoan.xacThucDangNhap(tenDangNhap, matKhau).orElse(null);
        var tt = tk == null ? null : hienTai(tk.getTenDangNhap()).orElse(null);
        if (tt == null || tt.phienBan() != tk.getPhienBan()) {
            gioiHan.ghiThatBai(khoa);
            return TuChoi.SAI_THONG_TIN;
        }
        gioiHan.xoa(khoa);
        return new ThanhCong(jwt.taoToken(tk.getTenDangNhap(), tk.getPhienBan()), tt);
    }

    public Optional<ThongTinXacThuc> hienTai(String ten) {
        return phien.lay(ten).filter(ThongTinXacThuc::hoatDong);
    }
}
