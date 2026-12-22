package vn.edu.hust.bluemoon.taikhoan.entity;


import jakarta.persistence.*;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Vai trò RBAC động lưu trong CSDL.
 * Chuỗi quyền có định dạng "<bang>:<r|w|e>" ngăn cách bằng dấu phẩy, ví dụ: "can_ho:rw,nhan_khau:rwe" hoặc "*:rwe".
 */
@Entity
@Table(name = "vai_tro")
public class VaiTroEntity implements ThucThe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_vai_tro", nullable = false, unique = true, length = 40)
    private String maVaiTro;

    @Column(name = "ten_vai_tro", nullable = false, length = 100)
    private String tenVaiTro;

    @Column(name = "quyen_chuoi", nullable = false, length = 1000)
    private String quyenChuoi;

    @Column(name = "mac_dinh", nullable = false)
    private boolean macDinh;

    @Version
    @Column(name = "phien_ban", nullable = false, columnDefinition = "bigint default 0")
    private Long phienBan = 0L;

    protected VaiTroEntity() {
    }

    public VaiTroEntity(String maVaiTro, String tenVaiTro, String quyenChuoi, boolean macDinh) {
        this.maVaiTro = maVaiTro;
        this.tenVaiTro = tenVaiTro;
        this.quyenChuoi = quyenChuoi;
        this.macDinh = macDinh;
    }

    public Long getId() { return id; }
    public String getMaVaiTro() { return maVaiTro; }
    public String getTenVaiTro() { return tenVaiTro; }
    public String getQuyenChuoi() { return quyenChuoi; }
    public boolean isMacDinh() { return macDinh; }
    public Long getPhienBan() { return phienBan; }

    public void capNhat(String tenVaiTro, String quyenChuoi) {
        this.tenVaiTro = tenVaiTro;
        this.quyenChuoi = quyenChuoi;
    }
}
