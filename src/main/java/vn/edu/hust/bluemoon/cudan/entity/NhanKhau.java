package vn.edu.hust.bluemoon.cudan.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import vn.edu.hust.bluemoon.chung.CoPhienBan;
import vn.edu.hust.bluemoon.chung.TenGoi;

@Entity
@TenGoi("nhân khẩu")
@Table(name = "nhan_khau", indexes = {
        @Index(name = "ix_nhan_khau_ho_tt", columnList = "ho_id, trang_thai"),
        @Index(name = "ix_nhan_khau_tt", columnList = "trang_thai")
})
public class NhanKhau implements CoPhienBan {

    /** Giá trị của quan hệ với chủ hộ khi người này chính là chủ hộ. */
    public static final String CHU_HO = "Chủ hộ";

    public static boolean laChuHo(String quanHe) {
        return CHU_HO.equalsIgnoreCase(quanHe);
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_nhan_khau", nullable = false, unique = true, length = 20)
    private String maNhanKhau;

    @Column(name = "ho_ten", nullable = false, length = 100)
    private String hoTen;

    @Column(name = "ngay_sinh", nullable = false)
    private LocalDate ngaySinh;

    @Enumerated(EnumType.STRING)
    @Column(name = "gioi_tinh", length = 10)
    private GioiTinh gioiTinh;

    @Column(name = "so_cccd", length = 20)
    private String soCccd;

    @Column(name = "quan_he_chu_ho", length = 50)
    private String quanHeChuHo;

    /** Hộ hiện tại; khi đã chuyển đi thì là hộ cuối cùng người đó ở. */
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "ho_id", nullable = false)
    private Ho ho;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private TrangThaiCuTru trangThai;

    @Version
    @Column(name = "phien_ban", nullable = false, columnDefinition = "bigint default 0")
    private Long phienBan = 0L;

    protected NhanKhau() {
    }

    public NhanKhau(String maNhanKhau, String hoTen, LocalDate ngaySinh, GioiTinh gioiTinh,
                    String soCccd, String quanHeChuHo, Ho ho) {
        this.maNhanKhau = maNhanKhau;
        this.hoTen = hoTen;
        this.ngaySinh = ngaySinh;
        this.gioiTinh = gioiTinh;
        this.soCccd = soCccd;
        this.quanHeChuHo = quanHeChuHo;
        this.ho = ho;
        this.trangThai = TrangThaiCuTru.DANG_O;
    }

    public Long getId() { return id; }
    public String getMaNhanKhau() { return maNhanKhau; }
    public String getHoTen() { return hoTen; }
    public LocalDate getNgaySinh() { return ngaySinh; }
    public GioiTinh getGioiTinh() { return gioiTinh; }
    public String getSoCccd() { return soCccd; }
    public String getQuanHeChuHo() { return quanHeChuHo; }
    public Ho getHo() { return ho; }
    public TrangThaiCuTru getTrangThai() { return trangThai; }
    @Override
    public Long getPhienBan() { return phienBan; }

    public boolean dangOHo(Long hoId) {
        return ho.getId().equals(hoId) && trangThai == TrangThaiCuTru.DANG_O;
    }

    /**
     * Mã nhân khẩu không sửa vì dùng để nhận ra người quay lại.
     * @return những gì đã đổi, để ghi nhật ký. Chỉ nêu tên trường, không chép số CCCD ra nơi khác.
     */
    public List<String> capNhat(String hoTen, LocalDate ngaySinh, GioiTinh gioiTinh, String soCccd, String quanHeChuHo) {
        List<String> truongDaDoi = new ArrayList<>();
        if (!hoTen.equals(this.hoTen)) truongDaDoi.add("họ tên " + this.hoTen + " -> " + hoTen);
        if (!ngaySinh.equals(this.ngaySinh)) truongDaDoi.add("ngày sinh");
        if (gioiTinh != this.gioiTinh) truongDaDoi.add("giới tính");
        if (!Objects.equals(soCccd, this.soCccd)) truongDaDoi.add("số CCCD");
        if (!Objects.equals(quanHeChuHo, this.quanHeChuHo)) truongDaDoi.add("quan hệ với chủ hộ");
        this.hoTen = hoTen;
        this.ngaySinh = ngaySinh;
        this.gioiTinh = gioiTinh;
        this.soCccd = soCccd;
        this.quanHeChuHo = quanHeChuHo;
        return truongDaDoi;
    }

    public void chuyenDen(Ho hoMoi, String quanHeChuHo) {
        this.ho = hoMoi;
        this.quanHeChuHo = quanHeChuHo;
        this.trangThai = TrangThaiCuTru.DANG_O;
    }

    public void datQuanHeChuHo(String quanHeChuHo) {
        this.quanHeChuHo = quanHeChuHo;
    }

    public void chuyenDi() {
        this.trangThai = TrangThaiCuTru.DA_CHUYEN_DI;
    }
}
