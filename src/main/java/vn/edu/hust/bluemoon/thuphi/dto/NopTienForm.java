package vn.edu.hust.bluemoon.thuphi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.SoTienHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;

public class NopTienForm {

    @NotNull(message = "Chưa chọn khoản phải thu")
    private Long khoanPhaiThuId;
    private Long hoId;

    public Long getHoId() { return hoId; }
    public void setHoId(Long hoId) { this.hoId = hoId; }

    /** Sinh khi mở form; gửi lại cùng mã này nghĩa là lưu lại cùng một lần nộp (US-011). */
    @ToiDaTrim(entity = LanNop.class, field = "maPhien", tenHienThi = "Mã phiên")
    @NotBlank(message = "Phiên giao dịch không hợp lệ")
    private String maPhien;
    @SoTienHopLe
    private String soTien;

    @ToiDaTrim(entity = LanNop.class, field = "nguoiNop", tenHienThi = "Người nộp")
    private String nguoiNop;

    @ToiDaTrim(entity = LanNop.class, field = "ghiChu", tenHienThi = "Ghi chú")
    private String ghiChu;

    @HinhThucHopLe
    private String hinhThuc;

    public Long getKhoanPhaiThuId() { return khoanPhaiThuId; }
    public void setKhoanPhaiThuId(Long khoanPhaiThuId) { this.khoanPhaiThuId = khoanPhaiThuId; }
    public String getMaPhien() { return maPhien; }
    public void setMaPhien(String maPhien) { this.maPhien = Chuoi.chuanHoa(maPhien); }
    public String getSoTien() { return soTien; }
    public void setSoTien(String soTien) { this.soTien = Chuoi.chuanHoa(soTien); }
    public String getNguoiNop() { return nguoiNop; }
    public void setNguoiNop(String nguoiNop) { this.nguoiNop = Chuoi.chuanHoa(nguoiNop); }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = Chuoi.chuanHoa(ghiChu); }
    public String getHinhThuc() { return hinhThuc; }
    public void setHinhThuc(String hinhThuc) { this.hinhThuc = Chuoi.chuanHoa(hinhThuc); }
}
