package vn.edu.hust.bluemoon.thuphi.entity;


import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.thuphi.dto.MaGiaoDich;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * US-012: một lần hộ đóng góp tự nguyện trong một đợt. Chỉ thêm, không sửa, không xóa.
 * Đóng góp không tạo khoản phải thu, nên hộ không tham gia không bị tính nợ (AC2).
 * Mỗi lần mở form mang một mã phiên; lưu lại cùng form không ghi thêm (như US-011).
 */
@Entity
@Table(name = "dong_gop", indexes = {
        @Index(name = "ix_dong_gop_thoi_diem", columnList = "thoi_diem"),
        @Index(name = "ix_dong_gop_dot", columnList = "dot_dong_gop_id, thoi_diem"),
        @Index(name = "ix_dong_gop_ho", columnList = "ho_id, thoi_diem")
})
public class DongGop implements ThucThe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_phien", nullable = false, unique = true, length = 36)
    private String maPhien;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "dot_dong_gop_id", nullable = false)
    private DotDongGop dot;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "ho_id", nullable = false)
    private Ho ho;

    @Column(name = "so_tien", nullable = false, precision = 15)
    private BigDecimal soTien;

    @Column(name = "nguoi_dong", length = 100)
    private String nguoiDong;

    @Column(name = "nguoi_thu", nullable = false, length = 50)
    private String nguoiThu;

    @Column(name = "thoi_diem", nullable = false)
    private LocalDateTime thoiDiem;

    @Column(name = "ghi_chu", length = 255)
    private String ghiChu;

    @Column(name = "chu_ho_luc_thu", length = 100)
    private String chuHoLucThu;

    @Column(name = "ten_nguoi_thu", length = 100)
    private String tenNguoiThu;

    protected DongGop() {
    }

    public DongGop(String maPhien, DotDongGop dot, Ho ho, BigDecimal soTien, String nguoiDong, String nguoiThu,
            LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu) {
        this.maPhien = maPhien;
        this.dot = dot;
        this.ho = ho;
        this.soTien = soTien;
        this.nguoiDong = nguoiDong;
        this.nguoiThu = nguoiThu;
        this.chuHoLucThu = ho.getNguoiDaiDien();
        this.tenNguoiThu = tenNguoiThu;
        this.thoiDiem = thoiDiem;
        this.ghiChu = ghiChu;
    }

    public Long getId() { return id; }
    public String getMaPhien() { return maPhien; }
    public DotDongGop getDot() { return dot; }
    public Ho getHo() { return ho; }
    public BigDecimal getSoTien() { return soTien; }
    public String getNguoiDong() { return nguoiDong; }
    public String getNguoiThu() { return nguoiThu; }
    public LocalDateTime getThoiDiem() { return thoiDiem; }
    public String getGhiChu() { return ghiChu; }

    /** US-013: mã giao dịch in trên giấy xác nhận, suy ra từ khóa chính nên xuất lại vẫn giữ nguyên. */
    public String getMaGiaoDich() { return MaGiaoDich.dongGop(id); }
}
