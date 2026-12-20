package vn.edu.hust.bluemoon.thuphi;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * US-010: một lần hộ nộp tiền; chỉ thêm, không sửa, không xóa.
 * maPhien sinh ra khi mở form ghi nộp; lưu lại cùng form đó không tạo lần nộp mới (US-011).
 */
@Entity
@Table(name = "lan_nop", indexes = {
        @Index(name = "ix_lan_nop_thoi_diem", columnList = "thoi_diem"),
        @Index(name = "ix_lan_nop_phai_thu", columnList = "khoan_phai_thu_id, thoi_diem")
})
public class LanNop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_phien", nullable = false, unique = true, length = 36)
    private String maPhien;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "khoan_phai_thu_id", nullable = false)
    private KhoanPhaiThu khoanPhaiThu;

    @Column(name = "so_tien", nullable = false, precision = 15)
    private BigDecimal soTien;

    @Column(name = "nguoi_nop", length = 100)
    private String nguoiNop;

    @Column(name = "nguoi_thu", nullable = false, length = 50)
    private String nguoiThu;

    @Column(name = "thoi_diem", nullable = false)
    private LocalDateTime thoiDiem;

    @Column(name = "ghi_chu", length = 255)
    private String ghiChu;

    protected LanNop() {
    }

    LanNop(String maPhien, KhoanPhaiThu khoanPhaiThu, BigDecimal soTien, String nguoiNop, String nguoiThu,
           LocalDateTime thoiDiem, String ghiChu) {
        this.maPhien = maPhien;
        this.khoanPhaiThu = khoanPhaiThu;
        this.soTien = soTien;
        this.nguoiNop = nguoiNop;
        this.nguoiThu = nguoiThu;
        this.thoiDiem = thoiDiem;
        this.ghiChu = ghiChu;
    }

    public Long getId() { return id; }
    public String getMaPhien() { return maPhien; }
    public KhoanPhaiThu getKhoanPhaiThu() { return khoanPhaiThu; }
    public BigDecimal getSoTien() { return soTien; }
    public String getNguoiNop() { return nguoiNop; }
    public String getNguoiThu() { return nguoiThu; }
    public LocalDateTime getThoiDiem() { return thoiDiem; }
    public String getGhiChu() { return ghiChu; }

    /** US-013: mã giao dịch in trên giấy xác nhận. */
    public String getMaGiaoDich() { return MaGiaoDich.nopTien(id); }
}
