package vn.edu.hust.bluemoon.cudan.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import vn.edu.hust.bluemoon.chung.CoPhienBan;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.TenGoi;

@Entity
@TenGoi("hộ")
@Table(name = "ho",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_ho_can_ho_dang_o", columnNames = "can_ho_dang_o_id"),
                @UniqueConstraint(name = "uk_ho_chu_ho", columnNames = "chu_ho_id")},
        indexes = @Index(name = "ix_ho_nguoi_dai_dien", columnList = "nguoi_dai_dien"))
public class Ho implements CoPhienBan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_ho", nullable = false, unique = true, length = 20)
    private String maHo;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "can_ho_id", nullable = false)
    private CanHo canHo;

    /** Căn hộ đang chiếm, null khi hộ đã đóng; UNIQUE trên cột này bảo đảm mỗi căn một hộ đang ở. */
    @Column(name = "can_ho_dang_o_id")
    private Long canHoDangOId;

    /** Nhân khẩu đứng chủ hộ; null khi hộ vừa lập, chưa có nhân khẩu. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chu_ho_id")
    private NhanKhau chuHo;

    /** Tên để hiện và tìm kiếm. Đã gắn {@link #chuHo} thì luôn là họ tên của người đó. */
    @Column(name = "nguoi_dai_dien", nullable = false, length = 100)
    private String nguoiDaiDien;

    @Column(name = "so_dien_thoai", length = 20)
    private String soDienThoai;

    @Column(name = "ngay_lap", nullable = false)
    private LocalDate ngayLap;

    @Column(name = "ngay_dong")
    private LocalDate ngayNgungHoatDong;

    @Version
    @Column(name = "phien_ban", nullable = false, columnDefinition = "bigint default 0")
    private Long phienBan = 0L;

    protected Ho() {
    }

    public Ho(String maHo, CanHo canHo, String nguoiDaiDien, String soDienThoai, LocalDate ngayLap) {
        this.maHo = maHo;
        this.canHo = canHo;
        this.canHoDangOId = canHo.getId();
        this.nguoiDaiDien = nguoiDaiDien;
        this.soDienThoai = soDienThoai;
        this.ngayLap = ngayLap;
    }

    public Long getId() { return id; }
    public String getMaHo() { return maHo; }
    public CanHo getCanHo() { return canHo; }
    public String getNguoiDaiDien() { return nguoiDaiDien; }
    public String getSoDienThoai() { return soDienThoai; }
    public LocalDate getNgayLap() { return ngayLap; }
    @Override
    public Long getPhienBan() { return phienBan; }
    public LocalDate getNgayNgungHoatDong() { return ngayNgungHoatDong; }
    public Long getChuHoId() { return chuHo == null ? null : chuHo.getId(); }

    public boolean daNgungHoatDong() { return ngayNgungHoatDong != null; }

    /** Hộ đã đóng chỉ còn để tra cứu. Null khi hộ đang hoạt động. */
    public String lyDoDaNgungHoatDong() {
        return ngayNgungHoatDong == null ? null : "Hộ " + maHo + " đã đóng từ " + ngayNgungHoatDong.format(NgayThang.HIEN_THI) + ", không sửa được nữa";
    }

    public void doiChuHo(NhanKhau chuHoMoi) {
        this.chuHo = chuHoMoi;
        this.nguoiDaiDien = chuHoMoi.getHoTen();
    }

    /** Người cuối cùng (cũng là chủ hộ) rời đi: giữ tên để còn liên hệ thu nợ. */
    public void boChuHo() {
        this.chuHo = null;
    }

    public void ngungHoatDong(LocalDate ngay) {
        this.ngayNgungHoatDong = ngay;
        this.canHoDangOId = null;
        this.chuHo = null;
    }

    /** US-003: mã hộ và căn hộ không sửa vì các kỳ thu đã lập tham chiếu tới. */
    public void capNhat(String nguoiDaiDien, String soDienThoai) {
        if (ngayNgungHoatDong != null) throw new NghiepVuException("chung", lyDoDaNgungHoatDong());
        if (chuHo != null && !this.nguoiDaiDien.equals(nguoiDaiDien)) {
            throw new NghiepVuException("nguoiDaiDien", "Chủ hộ là một nhân khẩu trong hộ, hãy dùng Đổi chủ hộ");
        }
        this.nguoiDaiDien = nguoiDaiDien;
        this.soDienThoai = soDienThoai;
    }
}
