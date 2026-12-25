package vn.edu.hust.bluemoon.taikhoan.entity;

import jakarta.persistence.*;
import vn.edu.hust.bluemoon.chung.CuaCaNhan;
import vn.edu.hust.bluemoon.chung.TenGoi;

@Entity
@TenGoi("tài khoản")
@Table(name = "tai_khoan")
public class TaiKhoan implements CuaCaNhan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ten_dang_nhap", nullable = false, unique = true, length = 50)
    private String tenDangNhap;

    /** Mật khẩu đã băm (BCrypt), không lưu mật khẩu gốc. */
    @Column(name = "mat_khau", nullable = false, length = 100)
    private String matKhau;

    @Column(name = "ho_ten", nullable = false, length = 100)
    private String hoTen;

    @Column(name = "vai_tro", nullable = false, length = 40)
    private String maVaiTro;

    @Column(name = "hoat_dong", nullable = false)
    private boolean hoatDong = true;

    /** US-018: thông tin cá nhân người dùng tự sửa. */
    @Column(name = "so_dien_thoai", length = 20)
    private String soDienThoai;

    @Version
    @Column(name = "phien_ban", nullable = false, columnDefinition = "bigint default 0")
    private Long phienBan = 0L;

    /** Token mang số này. Tăng lên là mọi phiên đăng nhập cũ hết hiệu lực. */
    @Column(name = "phien_ban_xac_thuc", nullable = false, columnDefinition = "bigint default 0")
    private long phienBanXacThuc;

    protected TaiKhoan() {
    }

    public TaiKhoan(String tenDangNhap, String matKhau, String hoTen, VaiTro vaiTro) {
        this(tenDangNhap, matKhau, hoTen, vaiTro.name());
    }

    public TaiKhoan(String tenDangNhap, String matKhau, String hoTen, String maVaiTro) {
        this.tenDangNhap = tenDangNhap;
        this.matKhau = matKhau;
        this.hoTen = hoTen;
        this.maVaiTro = maVaiTro;
    }

    public Long getId() { return id; }
    public String getTenDangNhap() { return tenDangNhap; }
    public String getMatKhau() { return matKhau; }
    public String getHoTen() { return hoTen; }
    public String getMaVaiTro() { return maVaiTro; }

    /** Giữ tương thích với 5 vai trò mặc định; vai trò tùy chỉnh trả về null (dùng getMaVaiTro()). */
    public VaiTro getVaiTro() {
        try {
            return VaiTro.valueOf(maVaiTro);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public boolean isHoatDong() { return hoatDong; }
    public String getSoDienThoai() { return soDienThoai; }
    public Long getPhienBan() { return phienBan; }
    public long getPhienBanXacThuc() { return phienBanXacThuc; }

    public void doiVaiTro(VaiTro vaiTro) { doiMaVaiTro(vaiTro.name()); }

    public void doiMaVaiTro(String maVaiTro) {
        if (!maVaiTro.equals(this.maVaiTro)) phienBanXacThuc++;
        this.maVaiTro = maVaiTro;
    }

    public void datHoatDong(boolean hoatDong) {
        if (hoatDong != this.hoatDong) phienBanXacThuc++;
        this.hoatDong = hoatDong;
    }

    public void doiMatKhau(String matKhauDaBam) {
        phienBanXacThuc++;
        this.matKhau = matKhauDaBam;
    }

    public void capNhatThongTin(String hoTen, String soDienThoai) {
        this.hoTen = hoTen;
        this.soDienThoai = soDienThoai;
    }
}
