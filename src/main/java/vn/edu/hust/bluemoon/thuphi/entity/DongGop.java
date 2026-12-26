package vn.edu.hust.bluemoon.thuphi.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import vn.edu.hust.bluemoon.chung.MaGiaoDich;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.TenGoi;
import vn.edu.hust.bluemoon.chung.ThucThe;
import vn.edu.hust.bluemoon.cudan.entity.Ho;

/**
 * US-012: một lần hộ đóng góp tự nguyện trong một đợt. Chỉ thêm, không sửa, không xóa.
 * Đóng góp không tạo khoản phải thu, nên hộ không tham gia không bị tính nợ (AC2).
 * Mỗi lần mở form mang một mã phiên; lưu lại cùng form không ghi thêm (như US-011).
 */
@Entity
@TenGoi("lần đóng góp")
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
    private DotDongGop dotDongGop;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "ho_id", nullable = false)
    private Ho ho;

    @Column(name = "so_tien", nullable = false, precision = 15)
    private BigDecimal soTien;

    @Column(name = "nguoi_dong", length = 100)
    private String nguoiDongGop;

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

    @Enumerated(EnumType.STRING)
    @Column(name = "hinh_thuc", nullable = false, length = 20)
    private HinhThucThanhToan hinhThuc = HinhThucThanhToan.TIEN_MAT;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private TrangThaiGiaoDich trangThai = TrangThaiGiaoDich.HOP_LE;

    @Column(name = "ly_do_huy", length = 255)
    private String lyDoHuy;

    @Column(name = "nguoi_huy", length = 50)
    private String nguoiHuy;

    @Column(name = "thoi_diem_huy")
    private LocalDateTime thoiDiemHuy;

    @Column(name = "so_lan_in", nullable = false)
    private int soLanIn = 0;

    protected DongGop() {
    }

    public DongGop(String maPhien, DotDongGop dotDongGop, Ho ho, BigDecimal soTien, String nguoiDongGop, String nguoiThu,
            LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu) {
        this(maPhien, dotDongGop, ho, soTien, nguoiDongGop, nguoiThu, thoiDiem, ghiChu, tenNguoiThu, HinhThucThanhToan.TIEN_MAT);
    }

    public DongGop(String maPhien, DotDongGop dotDongGop, Ho ho, BigDecimal soTien, String nguoiDongGop, String nguoiThu,
            LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu, HinhThucThanhToan hinhThuc) {
        this.maPhien = maPhien;
        this.dotDongGop = dotDongGop;
        this.ho = ho;
        this.soTien = soTien;
        this.nguoiDongGop = nguoiDongGop;
        this.nguoiThu = nguoiThu;
        this.chuHoLucThu = ho.getNguoiDaiDien();
        this.tenNguoiThu = tenNguoiThu;
        this.thoiDiem = thoiDiem;
        this.ghiChu = ghiChu;
        this.hinhThuc = hinhThuc == null ? HinhThucThanhToan.TIEN_MAT : hinhThuc;
        this.trangThai = TrangThaiGiaoDich.HOP_LE;
    }

    public Long getId() { return id; }
    public String getMaPhien() { return maPhien; }
    public DotDongGop getDotDongGop() { return dotDongGop; }
    public Ho getHo() { return ho; }
    public BigDecimal getSoTien() { return soTien; }
    public String getNguoiDongGop() { return nguoiDongGop; }
    public String getNguoiThu() { return nguoiThu; }
    public LocalDateTime getThoiDiem() { return thoiDiem; }
    public String getGhiChu() { return ghiChu; }
    public HinhThucThanhToan getHinhThuc() { return hinhThuc; }
    public TrangThaiGiaoDich getTrangThai() { return trangThai; }
    public String getLyDoHuy() { return lyDoHuy; }
    public String getNguoiHuy() { return nguoiHuy; }
    public LocalDateTime getThoiDiemHuy() { return thoiDiemHuy; }
    public int getSoLanIn() { return soLanIn; }
    /** Như {@link LanNop#cungNoiDung}. */
    private boolean cungNoiDung(DongGop khac) {
        return dotDongGop.getId().equals(khac.dotDongGop.getId()) && ho.getId().equals(khac.ho.getId()) && soTien.compareTo(khac.soTien) == 0
                && Objects.equals(nguoiDongGop, khac.nguoiDongGop) && Objects.equals(ghiChu, khac.ghiChu)
                && Objects.equals(nguoiThu, khac.nguoiThu) && hinhThuc == khac.hinhThuc;
    }

    /** US-011: gửi lại cùng một phiên thì trả phiếu đã lưu, miễn là mọi thông tin khớp và phiếu đó chưa bị hủy. */
    public DongGop guiLai(DongGop moi) {
        if (!cungNoiDung(moi)) throw new XungDotMaPhienException();
        if (isDaHuy()) throw new NghiepVuException("chung", "Phiên giao dịch này đã bị hủy trước đó, hãy mở form mới để ghi lại");
        return this;
    }

    public boolean isDaHuy() { return trangThai == TrangThaiGiaoDich.DA_HUY; }

    public void huy(String lyDo, String nguoiHuy, LocalDateTime luc) {
        this.trangThai = TrangThaiGiaoDich.DA_HUY;
        this.lyDoHuy = lyDo;
        this.nguoiHuy = nguoiHuy;
        this.thoiDiemHuy = luc;
    }

    public int tangSoLanIn() {
        this.soLanIn++;
        return this.soLanIn;
    }

    /** US-013: mã giao dịch in trên giấy xác nhận, suy ra từ khóa chính nên xuất lại vẫn giữ nguyên. */
    public String getMaGiaoDich() { return MaGiaoDich.dongGop(id); }
}
