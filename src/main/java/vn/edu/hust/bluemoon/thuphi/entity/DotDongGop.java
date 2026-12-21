package vn.edu.hust.bluemoon.thuphi.entity;


import jakarta.persistence.*;
import java.time.LocalDate;
import vn.edu.hust.bluemoon.chung.ThucThe;

/** US-008 AC4: đợt nhận đóng góp tự nguyện, chỉ nhận trong khoảng ngày bắt đầu – ngày kết thúc. */
@Entity
@Table(name = "dot_dong_gop", indexes = {
        @Index(name = "ix_dot_ngay", columnList = "ngay_bat_dau, ngay_ket_thuc"),
        @Index(name = "ix_dot_khoan_thu", columnList = "khoan_thu_id, ngay_bat_dau")
})
public class DotDongGop implements ThucThe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "khoan_thu_id", nullable = false)
    private KhoanThu khoanThu;

    @Column(name = "ten_dot", nullable = false, length = 100)
    private String tenDot;

    @Column(name = "ngay_bat_dau", nullable = false)
    private LocalDate ngayBatDau;

    @Column(name = "ngay_ket_thuc", nullable = false)
    private LocalDate ngayKetThuc;

    @Column(name = "nguoi_mo", nullable = false, length = 50)
    private String nguoiMo;

    protected DotDongGop() {
    }

    public DotDongGop(KhoanThu khoanThu, String tenDot, LocalDate ngayBatDau, LocalDate ngayKetThuc, String nguoiMo) {
        this.khoanThu = khoanThu;
        this.tenDot = tenDot;
        this.ngayBatDau = ngayBatDau;
        this.ngayKetThuc = ngayKetThuc;
        this.nguoiMo = nguoiMo;
    }

    public Long getId() { return id; }
    public KhoanThu getKhoanThu() { return khoanThu; }
    public String getTenDot() { return tenDot; }
    public LocalDate getNgayBatDau() { return ngayBatDau; }
    public LocalDate getNgayKetThuc() { return ngayKetThuc; }
    public String getNguoiMo() { return nguoiMo; }

    /** Đợt có nhận đóng góp vào ngày này không (tính cả ngày bắt đầu và ngày kết thúc). */
    public boolean nhanDongGop(LocalDate ngay) {
        return !ngay.isBefore(ngayBatDau) && !ngay.isAfter(ngayKetThuc);
    }

    public String trangThai(LocalDate homNay) {
        if (homNay.isBefore(ngayBatDau)) return "Chưa mở";
        return homNay.isAfter(ngayKetThuc) ? "Đã kết thúc" : "Đang nhận đóng góp";
    }
}
