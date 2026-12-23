package vn.edu.hust.bluemoon.taikhoan.entity;

import jakarta.persistence.*;
import vn.edu.hust.bluemoon.cauhinh.baomat.QuyenChuoi;
import vn.edu.hust.bluemoon.chung.CoPhienBan;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.TenGoi;

/**
 * Vai trò RBAC động lưu trong CSDL.
 * Chuỗi quyền có định dạng "<bang>:<r|w|e>" ngăn cách bằng dấu phẩy, ví dụ: "can_ho:rw,nhan_khau:rwe" hoặc "*:rwe".
 */
@Entity
@TenGoi("vai trò")
@Table(name = "vai_tro")
public class VaiTroEntity implements CoPhienBan {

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

    /** Vai trò quản trị tối cao không bị hạ quyền, kể cả bởi chính nó. */
    public void capNhat(String tenVaiTro, String quyenChuoi) {
        if (VaiTro.QUAN_TRI.name().equalsIgnoreCase(maVaiTro) && !QuyenChuoi.TOAN_QUYEN.equals(quyenChuoi)) {
            throw new NghiepVuException("quyenChuoi", "Vai trò quản trị tối cao (QUAN_TRI) luôn giữ toàn quyền *:rwe");
        }
        this.tenVaiTro = tenVaiTro;
        this.quyenChuoi = quyenChuoi;
    }
}
