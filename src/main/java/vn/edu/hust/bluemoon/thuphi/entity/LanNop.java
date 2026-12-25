package vn.edu.hust.bluemoon.thuphi.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import vn.edu.hust.bluemoon.chung.KhoaCung;
import vn.edu.hust.bluemoon.chung.MaGiaoDich;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.TenGoi;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * US-010: một lần hộ nộp tiền; chỉ thêm, không sửa, không xóa.
 * maPhien sinh ra khi mở form ghi nộp; lưu lại cùng form đó không tạo lần nộp mới (US-011).
 */
@Entity
@TenGoi("lần nộp")
@Table(name = "lan_nop", indexes = {
        @Index(name = "ix_lan_nop_thoi_diem", columnList = "thoi_diem"),
        @Index(name = "ix_lan_nop_phai_thu", columnList = "khoan_phai_thu_id, thoi_diem")
})
public class LanNop implements ThucThe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_phien", nullable = false, unique = true, length = 36)
    private String maPhien;

    /** Hủy hay sửa phiếu đều đổi số đã thu của khoản. */
    @KhoaCung(ghi = true)
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "khoan_phai_thu_id", nullable = false, updatable = false)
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

    protected LanNop() {
    }

    public LanNop(String maPhien, KhoanPhaiThu khoanPhaiThu, BigDecimal soTien, String nguoiNop, String nguoiThu,
           LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu) {
        this(maPhien, khoanPhaiThu, soTien, nguoiNop, nguoiThu, thoiDiem, ghiChu, tenNguoiThu, HinhThucThanhToan.TIEN_MAT);
    }

    public LanNop(String maPhien, KhoanPhaiThu khoanPhaiThu, BigDecimal soTien, String nguoiNop, String nguoiThu,
           LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu, HinhThucThanhToan hinhThuc) {
        this.maPhien = maPhien;
        this.khoanPhaiThu = khoanPhaiThu;
        this.soTien = soTien;
        this.nguoiNop = nguoiNop;
        this.nguoiThu = nguoiThu;
        this.chuHoLucThu = khoanPhaiThu.getHo().getNguoiDaiDien();
        this.tenNguoiThu = tenNguoiThu;
        this.thoiDiem = thoiDiem;
        this.ghiChu = ghiChu;
        this.hinhThuc = hinhThuc == null ? HinhThucThanhToan.TIEN_MAT : hinhThuc;
        this.trangThai = TrangThaiGiaoDich.HOP_LE;
    }

    /**
     * Phiếu thay thế khi điều chỉnh: giữ ngày thu, người thu, người nộp và chủ hộ của phiếu gốc, vì tiền đã thu từ lúc đó.
     * Nhờ vậy doanh thu không bị chuyển sang tháng sửa phiếu. Ai sửa, sửa lúc nào nằm ở phần hủy của phiếu gốc.
     */
    public LanNop thayThe(String maPhien, BigDecimal soTienMoi, HinhThucThanhToan hinhThucMoi, String ghiChuMoi) {
        LanNop moi = new LanNop(maPhien, khoanPhaiThu, soTienMoi, nguoiNop, nguoiThu, thoiDiem, ghiChuMoi, tenNguoiThu, hinhThucMoi);
        moi.chuHoLucThu = chuHoLucThu;
        return moi;
    }

    public Long getId() { return id; }
    public String getMaPhien() { return maPhien; }
    public KhoanPhaiThu getKhoanPhaiThu() { return khoanPhaiThu; }
    public BigDecimal getSoTien() { return soTien; }
    public String getNguoiNop() { return nguoiNop; }
    public String getNguoiThu() { return nguoiThu; }
    public LocalDateTime getThoiDiem() { return thoiDiem; }
    public String getGhiChu() { return ghiChu; }
    public HinhThucThanhToan getHinhThuc() { return hinhThuc; }
    public TrangThaiGiaoDich getTrangThai() { return trangThai; }
    public String getLyDoHuy() { return lyDoHuy; }
    public String getNguoiHuy() { return nguoiHuy; }
    public LocalDateTime getThoiDiemHuy() { return thoiDiemHuy; }
    public int getSoLanIn() { return soLanIn; }
    /** US-011: phiếu gửi lại phải khớp mọi thông tin người dùng đã nhập, lệch một chi tiết là một giao dịch khác. */
    private boolean cungNoiDung(LanNop khac) {
        return khoanPhaiThu.getId().equals(khac.khoanPhaiThu.getId()) && soTien.compareTo(khac.soTien) == 0
                && Objects.equals(nguoiNop, khac.nguoiNop) && Objects.equals(ghiChu, khac.ghiChu)
                && Objects.equals(nguoiThu, khac.nguoiThu) && hinhThuc == khac.hinhThuc;
    }

    /** US-011: gửi lại cùng một phiên thì trả phiếu đã lưu, miễn là mọi thông tin khớp và phiếu đó chưa bị hủy. */
    public LanNop guiLai(LanNop moi) {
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

    /** US-013: mã giao dịch in trên giấy xác nhận. */
    public String getMaGiaoDich() { return MaGiaoDich.nopTien(id); }
}
