package vn.edu.hust.bluemoon.taikhoan.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.ChiThem;

/** Bản ghi nhật ký kiểm toán bất biến (append-only, không có setter). */
@Entity
@Table(name = "nhat_ky_kiem_toan")
public class NhatKyKiemToan implements ChiThem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "thoi_diem", nullable = false)
    private LocalDateTime thoiDiem;

    @Column(name = "nguoi_thuc_hien", nullable = false, length = 50)
    private String nguoiThucHien;

    @Column(name = "hanh_dong", nullable = false, length = 40)
    private String hanhDong;

    @Column(name = "doi_tuong", nullable = false, length = 100)
    private String doiTuong;

    @Column(name = "chi_tiet", length = 255)
    private String chiTiet;

    protected NhatKyKiemToan() {}

    public NhatKyKiemToan(LocalDateTime luc, String nguoi, String hanhDong, String doiTuong, String chiTiet) {
        this.thoiDiem = luc;
        this.nguoiThucHien = nguoi;
        this.hanhDong = hanhDong;
        this.doiTuong = doiTuong;
        int max = BangEntity.doDaiCot(NhatKyKiemToan.class, "chiTiet");
        if (chiTiet != null && chiTiet.length() > max) {
            int viTriCat = Character.isHighSurrogate(chiTiet.charAt(max - 1)) ? max - 1 : max;
            this.chiTiet = chiTiet.substring(0, viTriCat);
        } else {
            this.chiTiet = chiTiet;
        }
    }

    public Long getId() { return id; }
    public LocalDateTime getThoiDiem() { return thoiDiem; }
    public String getNguoiThucHien() { return nguoiThucHien; }
    public String getHanhDong() { return hanhDong; }
    public String getDoiTuong() { return doiTuong; }
    public String getChiTiet() { return chiTiet; }
}
