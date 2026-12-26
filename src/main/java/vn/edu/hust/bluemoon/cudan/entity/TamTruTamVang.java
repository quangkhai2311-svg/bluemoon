package vn.edu.hust.bluemoon.cudan.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import vn.edu.hust.bluemoon.chung.KhoaCung;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.TenGoi;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * US-006: một đợt tạm trú hoặc tạm vắng có thời hạn của nhân khẩu. Tạm vắng không đổi hộ của người đó (AC2).
 * Ghi riêng với biến động chuyển đến / chuyển đi, vì đợt có thể ghi trước cho tương lai.
 */
@Entity
@TenGoi("đợt tạm trú, tạm vắng của hộ này")
@Table(name = "tam_tru_tam_vang", indexes = {
        @Index(name = "ix_tam_tru_nk_ngay", columnList = "nhan_khau_id, tu_ngay, den_ngay"),
        @Index(name = "ix_tam_tru_ho_ngay", columnList = "ho_id, tu_ngay, id"),
        @Index(name = "ix_tam_tru_hieu_luc", columnList = "tu_ngay, den_ngay")
})
public class TamTruTamVang implements ThucThe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Ghi đợt mới và chuyển đi cũng khóa nhân khẩu, nên hai thao tác trên cùng một người phải chờ nhau. */
    @KhoaCung(ghi = true)
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "nhan_khau_id", nullable = false, updatable = false)
    private NhanKhau nhanKhau;

    /** Hộ lúc ghi, để lịch sử của hộ không đổi khi người này chuyển sang hộ khác. */
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "ho_id", nullable = false)
    private Ho ho;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoaiTamTru loai;

    @Column(name = "tu_ngay", nullable = false)
    private LocalDate tuNgay;

    @Column(name = "den_ngay", nullable = false)
    private LocalDate denNgay;

    /** Tạm trú: nơi thường trú; tạm vắng: nơi đến. */
    @Column(name = "dia_diem", length = 255)
    private String diaDiem;

    @Column(name = "ly_do", length = 255)
    private String lyDo;

    @Column(name = "nguoi_ghi", nullable = false, length = 50)
    private String nguoiGhi;

    @Column(name = "thoi_diem_ghi", nullable = false)
    private LocalDateTime thoiDiemGhi;

    /** Ngày ngừng hiệu lực do chuyển đi hoặc kết thúc sớm, giữ nguyên khoảng đăng ký để tra lịch sử. */
    @Column(name = "ngay_dung")
    private LocalDate ngayNgungHieuLuc;

    public LocalDate getNgayNgungHieuLuc() { return ngayNgungHieuLuc; }

    protected TamTruTamVang() {
    }

    public TamTruTamVang(NhanKhau nhanKhau, LoaiTamTru loai, LocalDate tuNgay, LocalDate denNgay, String diaDiem,
                         String lyDo, String nguoiGhi, LocalDateTime thoiDiemGhi) {
        this.nhanKhau = nhanKhau;
        this.ho = nhanKhau.getHo();
        this.loai = loai;
        this.tuNgay = tuNgay;
        this.denNgay = denNgay;
        this.diaDiem = diaDiem;
        this.lyDo = lyDo;
        this.nguoiGhi = nguoiGhi;
        this.thoiDiemGhi = thoiDiemGhi;
    }

    public Long getId() { return id; }
    public NhanKhau getNhanKhau() { return nhanKhau; }
    public Ho getHo() { return ho; }
    public LoaiTamTru getLoai() { return loai; }
    public LocalDate getTuNgay() { return tuNgay; }
    public LocalDate getDenNgay() { return denNgay; }
    public String getDiaDiem() { return diaDiem; }
    public String getLyDo() { return lyDo; }
    public String getNguoiGhi() { return nguoiGhi; }
    public LocalDateTime getThoiDiemGhi() { return thoiDiemGhi; }

    /** Kết thúc sớm. Đợt chưa bắt đầu thì chỉ hủy được cả đợt; không dừng ở ngày chưa tới. */
    public void ketThuc(LocalDate ngay, LocalDate homNay) {
        if (ngayNgungHieuLuc != null) throw new NghiepVuException("chung", "Đợt này đã dừng trước đó");
        LocalDate treNhat = tuNgay.isAfter(homNay) ? tuNgay : denNgay.isBefore(homNay) ? denNgay : homNay;
        if (ngay.isBefore(tuNgay) || ngay.isAfter(treNhat)) {
            throw new NghiepVuException("ngayDung", "Ngày dừng phải từ " + tuNgay.format(NgayThang.HIEN_THI)
                    + " đến " + treNhat.format(NgayThang.HIEN_THI));
        }
        this.ngayNgungHieuLuc = ngay;
    }

    public boolean baoGom(LocalDate ngay) {
        return (ngayNgungHieuLuc == null || ngay.isBefore(ngayNgungHieuLuc)) && !ngay.isBefore(tuNgay) && !ngay.isAfter(denNgay);
    }
}
