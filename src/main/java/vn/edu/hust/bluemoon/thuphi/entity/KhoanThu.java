package vn.edu.hust.bluemoon.thuphi.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.TenGoi;
import vn.edu.hust.bluemoon.chung.CoPhienBan;

/** US-008: khoản thu bắt buộc (lập kỳ, tính số phải thu) hoặc tự nguyện (mở đợt đóng góp). */
@Entity
@TenGoi("khoản thu")
@Table(name = "khoan_thu")
public class KhoanThu implements CoPhienBan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_khoan_thu", nullable = false, unique = true, length = 20)
    private String maKhoanThu;

    @Column(name = "ten_khoan_thu", nullable = false, length = 100)
    private String tenKhoanThu;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoaiKhoanThu loai;

    /** Chỉ dùng cho khoản bắt buộc. */
    @Enumerated(EnumType.STRING)
    @Column(name = "cach_tinh", length = 20)
    private CachTinh cachTinh;

    /** Khoản bắt buộc: đơn giá ban đầu, xem {@link #donGiaTai}. Khoản tự nguyện: mức gợi ý, có thể để trống. */
    @Column(name = "don_gia", precision = 15, scale = 2)
    private BigDecimal donGia;

    @Column(name = "ghi_chu", length = 255)
    private String ghiChu;

    @Column(name = "nguoi_tao", nullable = false, length = 50)
    private String nguoiTao;

    @Column(name = "thoi_diem_tao", nullable = false)
    private LocalDateTime thoiDiemTao;

    /** Ngừng thì không lập kỳ hay mở đợt mới; kỳ đã lập vẫn thu tiếp. */
    @Column(name = "ngung_ap_dung", nullable = false)
    private boolean ngungApDung;

    /** Các lần đổi giá, khóa là ngày đầu của tháng bắt đầu áp dụng. */
    @ElementCollection
    @CollectionTable(name = "don_gia_khoan_thu", joinColumns = @JoinColumn(name = "khoan_thu_id"))
    @MapKeyColumn(name = "hieu_luc_tu")
    private Map<LocalDate, MucGia> bangGia = new HashMap<>();

    @Version
    @Column(name = "phien_ban", nullable = false, columnDefinition = "bigint default 0")
    private Long phienBan = 0L;

    protected KhoanThu() {
    }

    public KhoanThu(String maKhoanThu, String tenKhoanThu, LoaiKhoanThu loai, CachTinh cachTinh, BigDecimal donGia,
                    String ghiChu, String nguoiTao, LocalDateTime thoiDiemTao) {
        this.maKhoanThu = maKhoanThu;
        this.tenKhoanThu = tenKhoanThu;
        this.loai = loai;
        this.cachTinh = cachTinh;
        this.donGia = donGia;
        this.ghiChu = ghiChu;
        this.nguoiTao = nguoiTao;
        this.thoiDiemTao = thoiDiemTao;
    }

    public Long getId() { return id; }
    public String getMaKhoanThu() { return maKhoanThu; }
    public String getTenKhoanThu() { return tenKhoanThu; }
    public LoaiKhoanThu getLoai() { return loai; }
    public CachTinh getCachTinh() { return cachTinh; }
    public BigDecimal getDonGia() { return donGia; }
    public String getGhiChu() { return ghiChu; }
    public String getNguoiTao() { return nguoiTao; }
    public LocalDateTime getThoiDiemTao() { return thoiDiemTao; }

    public boolean isNgungApDung() { return ngungApDung; }
    public Map<LocalDate, MucGia> getBangGia() { return Collections.unmodifiableMap(bangGia); }

    public BigDecimal donGiaTai(LocalDate ngay) {
        return bangGia.entrySet().stream()
                .filter(e -> !e.getKey().isAfter(ngay))
                .max(Map.Entry.comparingByKey())
                .map(e -> e.getValue().donGia())
                .orElse(donGia);
    }

    /** Kỳ thu chỉ dành cho khoản bắt buộc, đợt đóng góp chỉ dành cho khoản tự nguyện. Null khi lập kỳ được. */
    public String lyDoKhongThuTheoKy() {
        return isBatBuoc() ? null : "Khoản tự nguyện không lập kỳ; hãy mở đợt đóng góp";
    }

    /** Null khi khoản thu còn áp dụng. */
    public String lyDoNgungApDung() {
        return ngungApDung ? "Khoản thu đã ngừng áp dụng, không lập kỳ hay mở đợt mới được" : null;
    }

    /** Đơn giá để lập kỳ của tháng này; khoản tự nguyện thì từ chối. */
    public BigDecimal donGiaLapKy(LocalDate dauThang) {
        if (!isBatBuoc()) throw new NghiepVuException("thang", lyDoKhongThuTheoKy());
        return donGiaTai(dauThang);
    }

    /** Đổi giá từ tháng này trở đi. */
    public void datDonGia(LocalDate dauThang, MucGia mucGia) {
        if (!isBatBuoc()) throw new NghiepVuException("donGia", lyDoKhongThuTheoKy());
        if (mucGia.donGia().compareTo(donGiaTai(dauThang)) == 0) {
            throw new NghiepVuException("donGia", "Tháng này đang áp dụng đúng đơn giá đó");
        }
        bangGia.put(dauThang, mucGia);
    }

    public void capNhat(String tenKhoanThu, String ghiChu, boolean ngungApDung) {
        this.tenKhoanThu = tenKhoanThu;
        this.ghiChu = ghiChu;
        this.ngungApDung = ngungApDung;
    }

    public boolean isBatBuoc() { return loai == LoaiKhoanThu.BAT_BUOC; }

    @Override
    public Long getPhienBan() { return phienBan; }
}
