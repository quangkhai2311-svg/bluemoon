package vn.edu.hust.bluemoon.thuphi.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.TenGoi;
import vn.edu.hust.bluemoon.chung.ThucThe;

/** US-009: một kỳ (tháng) của một khoản thu bắt buộc. Đơn giá được chụp lại lúc lập kỳ. */
@Entity
@TenGoi("kỳ thu")
@Table(name = "ky_thu",
        uniqueConstraints = @UniqueConstraint(name = "uk_ky_thu", columnNames = {"khoan_thu_id", "nam", "thang"}),
        indexes = @Index(name = "ix_ky_thu_nam_thang", columnList = "nam, thang, khoan_thu_id"))
public class KyThu implements ThucThe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "khoan_thu_id", nullable = false)
    private KhoanThu khoanThu;

    @Column(nullable = false)
    private int nam;

    @Column(nullable = false)
    private int thang;

    @Column(name = "don_gia", nullable = false, precision = 15, scale = 2)
    private BigDecimal donGia;

    @Enumerated(EnumType.STRING)
    @Column(name = "cach_tinh", nullable = false, length = 20)
    private CachTinh cachTinh;

    @Column(name = "han_nop")
    private LocalDate hanNop;

    @Column(name = "nguoi_lap", nullable = false, length = 50)
    private String nguoiLap;

    @Column(name = "thoi_diem_lap", nullable = false)
    private LocalDateTime thoiDiemLap;

    @Column(name = "da_chot", nullable = false)
    private boolean daChot = false;

    @Column(name = "nguoi_chot", length = 50)
    private String nguoiChot;

    @Column(name = "thoi_diem_chot")
    private LocalDateTime thoiDiemChot;

    protected KyThu() {
    }

    public KyThu(KhoanThu khoanThu, int nam, int thang, LocalDate hanNop, String nguoiLap, LocalDateTime thoiDiemLap) {
        this.khoanThu = khoanThu;
        this.nam = nam;
        this.thang = thang;
        this.donGia = khoanThu.donGiaTai(LocalDate.of(nam, thang, 1));
        this.cachTinh = khoanThu.getCachTinh();
        this.hanNop = hanNop;
        this.nguoiLap = nguoiLap;
        this.thoiDiemLap = thoiDiemLap;
    }

    public Long getId() { return id; }
    public KhoanThu getKhoanThu() { return khoanThu; }
    public int getNam() { return nam; }
    public int getThang() { return thang; }
    public BigDecimal getDonGia() { return donGia; }
    public CachTinh getCachTinh() { return cachTinh; }
    public LocalDate getHanNop() { return hanNop; }
    public String getNguoiLap() { return nguoiLap; }
    public LocalDateTime getThoiDiemLap() { return thoiDiemLap; }
    public boolean isDaChot() { return daChot; }
    public String getNguoiChot() { return nguoiChot; }
    public LocalDateTime getThoiDiemChot() { return thoiDiemChot; }

    /** Null khi kỳ còn mở. @param viec thao tác bị từ chối, để ghép vào thông báo */
    public String lyDoDaChot(String viec) {
        return daChot ? "Kỳ thu " + getTenKy() + " đã chốt sổ, không thể " + viec : null;
    }

    public void chot(String nguoiChot, LocalDateTime luc) {
        if (daChot) throw new NghiepVuException("chung", "Kỳ thu này đã được chốt sổ trước đó");
        this.daChot = true;
        this.nguoiChot = nguoiChot;
        this.thoiDiemChot = luc;
    }

    public void moChot() {
        if (!daChot) throw new NghiepVuException("chung", "Kỳ thu này chưa chốt sổ");
        this.daChot = false;
        this.nguoiChot = null;
        this.thoiDiemChot = null;
    }

    public String getTenKy() { return "Tháng %02d/%d".formatted(thang, nam); }

    public String getTen() { return khoanThu.getTenKhoanThu() + " – " + getTenKy(); }
}
