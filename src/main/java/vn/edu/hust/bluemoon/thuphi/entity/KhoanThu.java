package vn.edu.hust.bluemoon.thuphi.entity;


import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import vn.edu.hust.bluemoon.chung.ThucThe;

/** US-008: khoản thu bắt buộc (lập kỳ, tính số phải thu) hoặc tự nguyện (mở đợt đóng góp). */
@Entity
@Table(name = "khoan_thu")
public class KhoanThu implements ThucThe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_khoan_thu", nullable = false, unique = true, length = 20)
    private String maKhoanThu;

    @Column(name = "ten_khoan_thu", nullable = false, length = 100)
    private String tenKhoanThu;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoaiKhoanThu loai;

    /** Chỉ dùng cho khoản bắt buộc. */
    @Enumerated(EnumType.STRING)
    @Column(name = "cach_tinh", length = 20)
    private CachTinh cachTinh;

    /** Khoản bắt buộc: đơn giá theo cách tính. Khoản tự nguyện: mức gợi ý, có thể để trống. */
    @Column(name = "don_gia", precision = 15, scale = 2)
    private BigDecimal donGia;

    @Column(name = "ghi_chu", length = 255)
    private String ghiChu;

    @Column(name = "nguoi_tao", nullable = false, length = 50)
    private String nguoiTao;

    @Column(name = "thoi_diem_tao", nullable = false)
    private LocalDateTime thoiDiemTao;

    protected KhoanThu() {
    }

    public KhoanThu(String maKhoanThu, String tenKhoanThu, LoaiKhoanThu loai, CachTinh cachTinh, BigDecimal donGia,
                    String ghiChu, String nguoiTao, LocalDateTime thoiDiemTao) {
        this.maKhoanThu = maKhoanThu;
        this.tenKhoanThu = tenKhoanThu;
        this.loai = loai;
        this.cachTinh = cachTinh;
        this.donGia = donGia;
        this.ghiChu = ghiChu;
        this.nguoiTao = nguoiTao;
        this.thoiDiemTao = thoiDiemTao;
    }

    public Long getId() { return id; }
    public String getMaKhoanThu() { return maKhoanThu; }
    public String getTenKhoanThu() { return tenKhoanThu; }
    public LoaiKhoanThu getLoai() { return loai; }
    public CachTinh getCachTinh() { return cachTinh; }
    public BigDecimal getDonGia() { return donGia; }
    public String getGhiChu() { return ghiChu; }
    public String getNguoiTao() { return nguoiTao; }
    public LocalDateTime getThoiDiemTao() { return thoiDiemTao; }

    public boolean isBatBuoc() { return loai == LoaiKhoanThu.BAT_BUOC; }
}
