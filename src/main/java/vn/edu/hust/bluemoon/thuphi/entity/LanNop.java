package vn.edu.hust.bluemoon.thuphi.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import vn.edu.hust.bluemoon.chung.KhoaCung;
import vn.edu.hust.bluemoon.chung.MaGiaoDich;
import vn.edu.hust.bluemoon.chung.TenGoi;

/**
 * US-010: một lần hộ nộp tiền; chỉ thêm, không sửa, không xóa.
 * maPhien sinh ra khi mở form ghi nộp; lưu lại cùng form đó không tạo lần nộp mới (US-011).
 */
@Entity
@TenGoi("lần nộp")
@Table(name = "lan_nop", indexes = {
        @Index(name = "ix_lan_nop_thoi_diem", columnList = "thoi_diem"),
        @Index(name = "ix_lan_nop_phai_thu", columnList = "khoan_phai_thu_id, thoi_diem")
})
public class LanNop extends GiaoDichThu {

    /** Hủy hay sửa phiếu đều đổi số đã thu của khoản. */
    @KhoaCung(ghi = true)
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "khoan_phai_thu_id", nullable = false, updatable = false)
    private KhoanPhaiThu khoanPhaiThu;

    @Column(name = "nguoi_nop", length = 100)
    private String nguoiNop;

    protected LanNop() {
    }

    public LanNop(String maPhien, KhoanPhaiThu khoanPhaiThu, BigDecimal soTien, String nguoiNop, String nguoiThu,
           LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu) {
        this(maPhien, khoanPhaiThu, soTien, nguoiNop, nguoiThu, thoiDiem, ghiChu, tenNguoiThu, HinhThucThanhToan.TIEN_MAT);
    }

    public LanNop(String maPhien, KhoanPhaiThu khoanPhaiThu, BigDecimal soTien, String nguoiNop, String nguoiThu,
           LocalDateTime thoiDiem, String ghiChu, String tenNguoiThu, HinhThucThanhToan hinhThuc) {
        super(maPhien, khoanPhaiThu.getHo(), soTien, nguoiThu, thoiDiem, ghiChu, tenNguoiThu, hinhThuc);
        this.khoanPhaiThu = khoanPhaiThu;
        this.nguoiNop = nguoiNop;
    }

    /**
     * Phiếu thay thế khi điều chỉnh: giữ ngày thu, người thu, người nộp và chủ hộ của phiếu gốc, vì tiền đã thu từ lúc đó.
     * Nhờ vậy doanh thu không bị chuyển sang tháng sửa phiếu. Ai sửa, sửa lúc nào nằm ở phần hủy của phiếu gốc.
     */
    public LanNop thayThe(String maPhien, BigDecimal soTienMoi, HinhThucThanhToan hinhThucMoi, String ghiChuMoi) {
        LanNop moi = new LanNop(maPhien, khoanPhaiThu, soTienMoi, nguoiNop, getNguoiThu(), getThoiDiem(), ghiChuMoi, getTenNguoiThu(), hinhThucMoi);
        moi.chuHoLucThu = chuHoLucThu;
        return moi;
    }

    public KhoanPhaiThu getKhoanPhaiThu() { return khoanPhaiThu; }
    public String getNguoiNop() { return nguoiNop; }

    /** US-011: gửi lại cùng một phiên thì trả phiếu đã lưu, miễn là mọi thông tin khớp và phiếu đó chưa bị hủy. */
    public LanNop guiLai(LanNop moi) {
        xetGuiLai(khoanPhaiThu.getId().equals(moi.khoanPhaiThu.getId()) && Objects.equals(nguoiNop, moi.nguoiNop), moi);
        return this;
    }

    /** US-013: mã giao dịch in trên giấy xác nhận. */
    public String getMaGiaoDich() { return MaGiaoDich.nopTien(getId()); }
}
