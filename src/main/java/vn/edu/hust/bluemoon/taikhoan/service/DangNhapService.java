package vn.edu.hust.bluemoon.taikhoan.service;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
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
    private static final Pattern TEN_HOP_LE = Pattern.compile("[a-z0-9._-]{1,50}");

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
        boolean tenHopLe = TEN_HOP_LE.matcher(ten).matches();
        String khoaIp = "ip:" + diaChi;
        var luotIp = gioiHan.thuTheoMuc(khoaIp, gioiHan.toiDaMoiPhut() * 5);
        if (luotIp != GioiHanDangNhap.KetQua.CHO_PHEP) {
            if (luotIp == GioiHanDangNhap.KetQua.VUA_CHAN) {
                log.warn("CHAN_DANG_NHAP theo IP (quá nhiều lần thử từ địa chỉ {})", diaChi);
            }
            return TuChoi.QUA_GIOI_HAN;
        }
        String khoa = diaChi + ":" + (ten.length() > TEN_TOI_DA ? ten.substring(0, TEN_TOI_DA) : ten);
        var luot = gioiHan.thu(khoa);
        if (luot != GioiHanDangNhap.KetQua.CHO_PHEP) {
            if (luot == GioiHanDangNhap.KetQua.VUA_CHAN) ghiNhatKy("CHAN_DANG_NHAP", tenHopLe ? ten : "", diaChi);
            return TuChoi.QUA_GIOI_HAN;
        }
        var taiKhoanDangNhap = tenHopLe ? taiKhoan.xacThucDangNhap(ten, matKhau).orElse(null)
                : taiKhoan.xacThucDangNhap(null, matKhau).orElse(null);
        var thongTin = taiKhoanDangNhap == null ? null : hienTai(taiKhoanDangNhap.getTenDangNhap()).orElse(null);
        if (thongTin == null || thongTin.phienBan() != taiKhoanDangNhap.getPhienBanXacThuc()) {
            ghiNhatKy("DANG_NHAP_SAI", tenHopLe ? ten : "", diaChi);
            return TuChoi.SAI_THONG_TIN;
        }
        gioiHan.xoa(khoa);
        return new ThanhCong(jwt.taoToken(taiKhoanDangNhap.getTenDangNhap(), taiKhoanDangNhap.getPhienBanXacThuc()), thongTin);
    }

    /**
     * Tên không có trong hệ thống thì chỉ ghi log và không ghi tên đó ra: người dùng hay gõ nhầm mật khẩu vào ô tên,
     * và kẻ dò tên không làm phình được bảng nhật ký.
     */
    private void ghiNhatKy(String hanhDong, String ten, String diaChi) {
        if (ten.isEmpty()) {
            log.warn("{} với tên không hợp lệ, từ địa chỉ {}", hanhDong, diaChi);
            return;
        }
        phien.lay(ten).ifPresentOrElse(
                taiKhoanDangNhap -> nhatKy.ghi(hanhDong, taiKhoanDangNhap.tenDangNhap(), "Từ địa chỉ " + diaChi),
                () -> log.warn("{} với tên không tồn tại, từ địa chỉ {}", hanhDong, diaChi));
    }

    public Optional<ThongTinXacThuc> hienTai(String ten) {
        return phien.lay(ten).filter(ThongTinXacThuc::hoatDong);
    }

    /** Cấp JWT mới theo phiên bản xác thực hiện tại (dùng ngay sau khi người dùng tự đổi mật khẩu). */
    public Optional<String> capToken(String ten) {
        return hienTai(ten).map(thongTin -> jwt.taoToken(thongTin.tenDangNhap(), thongTin.phienBan()));
    }
}
