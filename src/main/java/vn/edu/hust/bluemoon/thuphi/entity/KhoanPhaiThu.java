package vn.edu.hust.bluemoon.thuphi.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import vn.edu.hust.bluemoon.chung.KhoaCung;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.chung.TenGoi;
import vn.edu.hust.bluemoon.chung.CoPhienBan;
import vn.edu.hust.bluemoon.cudan.entity.Ho;

/**
 * Số một hộ phải nộp trong một kỳ. Mỗi hộ chỉ có một dòng trong mỗi kỳ (US-009 AC2).
 * Diện tích được chụp lại lúc lập, nên sửa diện tích căn hộ sau đó không làm đổi kỳ đã lập (US-001 AC3).
 */
@Entity
@TenGoi("khoản phải thu")
@Table(name = "khoan_phai_thu",
        uniqueConstraints = @UniqueConstraint(name = "uk_phai_thu_ky_ho", columnNames = {"ky_thu_id", "ho_id"}),
        indexes = {
                @Index(name = "ix_phai_thu_ho", columnList = "ho_id"),
                @Index(name = "ix_phai_thu_ky_tt", columnList = "ky_thu_id, trang_thai, so_da_thu, so_phai_thu")
        })
public class KhoanPhaiThu implements CoPhienBan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Kỳ đã chốt thì không được sửa khoản của kỳ, nên khóa khoản phải kèm trạng thái mới nhất của kỳ. */
    @KhoaCung
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "ky_thu_id", nullable = false, updatable = false)
    private KyThu kyThu;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "ho_id", nullable = false, updatable = false)
    private Ho ho;

    @Column(name = "dien_tich", precision = 8, scale = 2)
    private BigDecimal dienTich;

    /** Null khi chưa lập được (US-009 AC3: không ghi 0 đ). */
    @Column(name = "so_phai_thu", precision = 15)
    private BigDecimal soPhaiThu;

    @Column(name = "so_da_thu", nullable = false, precision = 15)
    private BigDecimal soDaThu = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private TrangThaiPhaiThu trangThai;

    @Column(name = "ly_do", length = 255)
    private String lyDoChuaLap;

    /** Số hệ thống tính ra trước lần sửa tay đầu tiên; null khi chưa sửa. */
    @Column(name = "so_tinh_ban_dau", precision = 15)
    private BigDecimal soTinhBanDau;

    @Column(name = "ly_do_dieu_chinh", length = 255)
    private String lyDoDieuChinh;

    @Version
    @Column(name = "phien_ban", nullable = false, columnDefinition = "bigint default 0")
    private Long phienBan = 0L;

    protected KhoanPhaiThu() {
    }

    public Long getId() { return id; }
    public KyThu getKyThu() { return kyThu; }
    public Ho getHo() { return ho; }
    public BigDecimal getDienTich() { return dienTich; }
    public BigDecimal getSoPhaiThu() { return soPhaiThu; }
    public BigDecimal getSoDaThu() { return soDaThu; }
    public TrangThaiPhaiThu getTrangThai() { return trangThai; }
    public String getLyDoChuaLap() { return lyDoChuaLap; }
    public BigDecimal getSoTinhBanDau() { return soTinhBanDau; }
    public String getLyDoDieuChinh() { return lyDoDieuChinh; }

    public boolean isDaLap() { return trangThai == TrangThaiPhaiThu.DA_LAP; }

    /** Null khi chưa lập được. */
    public BigDecimal getSoConThieu() {
        return conThieu(soPhaiThu, soDaThu);
    }

    public static BigDecimal conThieu(BigDecimal phaiThu, BigDecimal daThu) {
        return phaiThu == null ? null : phaiThu.subtract(daThu);
    }

    public static boolean quaHan(java.time.LocalDate hanNop, java.time.LocalDate homNay, BigDecimal conThieu) {
        return hanNop != null && homNay != null && hanNop.isBefore(homNay) && conThieu != null && conThieu.signum() > 0;
    }

    public static String lyDoChanNop(boolean kyDaChot, TrangThaiPhaiThu trangThai, BigDecimal conThieu) {
        if (kyDaChot) return "Kỳ thu này đã chốt sổ, không thể ghi thêm giao dịch";
        if (trangThai != TrangThaiPhaiThu.DA_LAP || conThieu == null)
            return "Kỳ này chưa lập được số phải thu cho hộ, chưa ghi nộp được";
        if (conThieu.signum() <= 0) return "Hộ đã nộp đủ khoản này";
        return null;
    }

    public boolean isDaNopDu() {
        return isDaLap() && getSoConThieu().signum() <= 0;
    }

    /** Kết quả tính cho một hộ trong kỳ, chưa phải entity để lập kỳ không phải nạp hộ và căn hộ. */
    public record KetQuaTinh(Long kyId, Long hoId, BigDecimal dienTich, BigDecimal soPhaiThu, TrangThaiPhaiThu trangThai, String lyDoChuaLap) {
        public boolean daLap() { return trangThai == TrangThaiPhaiThu.DA_LAP; }
    }

    /** soPhaiThu null là căn hộ chưa có diện tích để tính. */
    public static KetQuaTinh tinhChoHo(Long kyId, Long hoId, String maCanHo, BigDecimal dienTich, BigDecimal soPhaiThu) {
        if (soPhaiThu == null) {
            return new KetQuaTinh(kyId, hoId, null, null, TrangThaiPhaiThu.CHUA_LAP_DUOC, "Căn hộ " + maCanHo + " chưa có diện tích");
        }
        if (soPhaiThu.compareTo(SoTien.TOI_DA_CSDL) > 0) {
            throw new NghiepVuException("donGia", "Số phải thu vượt giới hạn 15 chữ số tại căn " + maCanHo);
        }
        return new KetQuaTinh(kyId, hoId, dienTich, soPhaiThu, TrangThaiPhaiThu.DA_LAP, null);
    }

    /** Khoản trước đây thiếu diện tích, nay tính được. */
    public void capNhatKetQuaTinh(KetQuaTinh d) {
        this.dienTich = d.dienTich();
        this.soPhaiThu = d.soPhaiThu();
        this.trangThai = d.trangThai();
        this.lyDoChuaLap = d.lyDoChuaLap();
    }

    /** Miễn giảm hoặc sửa số tính sai; giữ lại số ban đầu và lý do. */
    public void dieuChinh(BigDecimal soMoi, String lyDo) {
        if (kyThu.isDaChot()) throw new NghiepVuException("chung", kyThu.lyDoDaChot("điều chỉnh"));
        if (!isDaLap()) {
            throw new NghiepVuException("chung", "Hộ này chưa lập được số phải thu, hãy bổ sung diện tích rồi lập lại kỳ");
        }
        if (soMoi.compareTo(soPhaiThu) == 0) throw new NghiepVuException("soPhaiThuMoi", "Số mới trùng số đang phải thu");
        if (soMoi.compareTo(soDaThu) < 0) {
            throw new NghiepVuException("soPhaiThuMoi", "Hộ đã nộp " + SoTien.hienThi(soDaThu) + ", số phải thu không thể thấp hơn");
        }
        if (soTinhBanDau == null) soTinhBanDau = soPhaiThu;
        this.soPhaiThu = soMoi;
        this.lyDoDieuChinh = lyDo;
    }

    /** Hộ nộp thêm: kỳ còn mở, còn thiếu, và không nộp quá số còn thiếu. */
    public void nopThem(BigDecimal soTien) {
        String lyDoChan = lyDoChanNop(kyThu.isDaChot(), trangThai, getSoConThieu());
        if (lyDoChan != null) throw new NghiepVuException("soTien", lyDoChan);
        if (soTien.compareTo(getSoConThieu()) > 0) {
            throw new NghiepVuException("soTien", "Số tiền vượt số còn thiếu (" + SoTien.hienThi(getSoConThieu()) + ")");
        }
        congSoDaThu(soTien);
    }

    public void congSoDaThu(BigDecimal soTien) {
        this.soDaThu = this.soDaThu.add(soTien);
    }

    /** Trừ lại số đã thu khi hủy một phiếu thu ghi nhầm; fail-fast nếu dữ liệu bị âm để không che giấu lệch sổ. */
    public void truSoDaThu(BigDecimal soTien) {
        BigDecimal moi = this.soDaThu.subtract(soTien);
        if (moi.signum() < 0) {
            throw new IllegalStateException(
                    "Dữ liệu bất thường: số đã thu sau khi hủy bị âm (" + moi + ") tại khoản phải thu #" + id);
        }
        this.soDaThu = moi;
    }

    @Override
    public Long getPhienBan() { return phienBan; }
}
