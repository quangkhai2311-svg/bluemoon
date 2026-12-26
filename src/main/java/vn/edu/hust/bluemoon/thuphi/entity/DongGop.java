package vn.edu.hust.bluemoon.thuphi.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import vn.edu.hust.bluemoon.chung.MaGiaoDich;
import vn.edu.hust.bluemoon.chung.TenGoi;
import vn.edu.hust.bluemoon.cudan.entity.Ho;

/**
 * US-012: một lần hộ đóng góp tự nguyện trong một đợt. Chỉ thêm, không sửa, không xóa.
 * Đóng góp không tạo khoản phải thu, nên hộ không tham gia không bị tính nợ (AC2).
 * Mỗi lần mở form mang một mã phiên; lưu lại cùng form không ghi thêm (như US-011).
 */
@Entity
@TenGoi("lần đóng góp")
@Table(name = "dong_gop", indexes = {
        @Index(name = "ix_dong_gop_thoi_diem", columnList = "thoi_diem"),
        @Index(name = "ix_dong_gop_dot", columnList = "dot_dong_gop_id, thoi_diem"),
        @Index(name = "ix_dong_gop_ho", columnList = "ho_id, thoi_diem")
})
public class DongGop extends GiaoDichThu {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "dot_dong_gop_id", nullable = false)
    private DotDongGop dotDongGop;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "ho_id", nullable = false)
    private Ho ho;

    @Column(name = "nguoi_dong", length = 100)
    private String nguoiDongGop;

    protected DongGop() {
    }

    public DongGop(String maPhien, DotDongGop dotDongGop, Ho ho, BigDecimal soTien, String nguoiDongGop, String nguoiThu,
            LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu) {
        this(maPhien, dotDongGop, ho, soTien, nguoiDongGop, nguoiThu, thoiDiem, ghiChu, tenNguoiThu, HinhThucThanhToan.TIEN_MAT);
    }

    public DongGop(String maPhien, DotDongGop dotDongGop, Ho ho, BigDecimal soTien, String nguoiDongGop, String nguoiThu,
            LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu, HinhThucThanhToan hinhThuc) {
        super(maPhien, ho, soTien, nguoiThu, thoiDiem, ghiChu, tenNguoiThu, hinhThuc);
        this.dotDongGop = dotDongGop;
        this.ho = ho;
        this.nguoiDongGop = nguoiDongGop;
    }

    public DotDongGop getDotDongGop() { return dotDongGop; }
    public Ho getHo() { return ho; }
    public String getNguoiDongGop() { return nguoiDongGop; }

    /** US-011: gửi lại cùng một phiên thì trả phiếu đã lưu, miễn là mọi thông tin khớp và phiếu đó chưa bị hủy. */
    public DongGop guiLai(DongGop moi) {
        xetGuiLai(dotDongGop.getId().equals(moi.dotDongGop.getId()) && ho.getId().equals(moi.ho.getId())
                && Objects.equals(nguoiDongGop, moi.nguoiDongGop), moi);
        return this;
    }

    /** US-013: mã giao dịch in trên giấy xác nhận, suy ra từ khóa chính nên xuất lại vẫn giữ nguyên. */
    public String getMaGiaoDich() { return MaGiaoDich.dongGop(getId()); }
}
