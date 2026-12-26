package vn.edu.hust.bluemoon.thuphi.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.ThucThe;
import vn.edu.hust.bluemoon.cudan.entity.Ho;

/**
 * Phần giống nhau của một lần thu tiền, dù là nộp phí ({@link LanNop}) hay đóng góp ({@link DongGop}). Mỗi loại vẫn có bảng riêng.
 * Chụp người thu và chủ hộ lúc thu; ghi nhầm thì hủy mềm chứ không sửa, không xóa.
 * Hàm ở đây không được khai final: Hibernate bọc entity bằng lớp con nên hàm final sẽ đọc phải dữ liệu rỗng.
 */
@MappedSuperclass
public abstract class GiaoDichThu implements ThucThe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_phien", nullable = false, unique = true, length = 36)
    private String maPhien;

    @Column(name = "so_tien", nullable = false, precision = 15)
    private BigDecimal soTien;

    @Column(name = "nguoi_thu", nullable = false, length = 50)
    private String nguoiThu;

    @Column(name = "thoi_diem", nullable = false)
    private LocalDateTime thoiDiem;

    @Column(name = "ghi_chu", length = 255)
    private String ghiChu;

    @Column(name = "chu_ho_luc_thu", length = 100)
    String chuHoLucThu;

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

    protected GiaoDichThu() {
    }

    protected GiaoDichThu(String maPhien, Ho ho, BigDecimal soTien, String nguoiThu, LocalDateTime thoiDiem, String ghiChu,
            String tenNguoiThu, HinhThucThanhToan hinhThuc) {
        this.maPhien = maPhien;
        this.soTien = soTien;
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
    public BigDecimal getSoTien() { return soTien; }
    public String getNguoiThu() { return nguoiThu; }
    public LocalDateTime getThoiDiem() { return thoiDiem; }
    public String getGhiChu() { return ghiChu; }
    public HinhThucThanhToan getHinhThuc() { return hinhThuc; }
    public TrangThaiGiaoDich getTrangThai() { return trangThai; }
    public String getLyDoHuy() { return lyDoHuy; }
    public String getNguoiHuy() { return nguoiHuy; }
    public LocalDateTime getThoiDiemHuy() { return thoiDiemHuy; }
    public int getSoLanIn() { return soLanIn; }
    String getTenNguoiThu() { return tenNguoiThu; }

    /**
     * US-011: phiếu gửi lại phải khớp mọi thông tin người dùng đã nhập, lệch một chi tiết là một giao dịch khác; và phiếu đã lưu
     * chưa bị hủy. {@code cungNoiNop}: hai phiếu cùng nơi nhận tiền và cùng người nộp, mỗi loại tự so vì cột khác nhau.
     */
    void xetGuiLai(boolean cungNoiNop, GiaoDichThu moi) {
        boolean cungNoiDung = cungNoiNop && soTien.compareTo(moi.soTien) == 0 && Objects.equals(ghiChu, moi.ghiChu)
                && Objects.equals(nguoiThu, moi.nguoiThu) && hinhThuc == moi.hinhThuc;
        if (!cungNoiDung) throw new XungDotMaPhienException();
        if (isDaHuy()) throw new NghiepVuException("chung", "Phiên giao dịch này đã bị hủy trước đó, hãy mở form mới để ghi lại");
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
}
