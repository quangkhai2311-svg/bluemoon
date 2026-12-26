package vn.edu.hust.bluemoon.thuphi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import vn.edu.hust.bluemoon.cauhinh.db.PhaiCo;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.SoTienHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.HoCoThat;
import vn.edu.hust.bluemoon.thuphi.entity.DongGop;

public class DongGopForm {

    @NotNull(message = "Chưa chọn đợt đóng góp")
    private Long dotId;
    @NotNull(message = "Chưa chọn hộ")
    @PhaiCo(value = HoCoThat.class, message = "Hộ không có trong danh sách")
    private Long hoId;
    /** Sinh khi mở form; gửi lại cùng mã này nghĩa là lưu lại cùng một lần đóng góp. */
    @ToiDaTrim(entity = DongGop.class, field = "maPhien", tenHienThi = "Mã phiên")
    @NotBlank(message = "Phiên giao dịch không hợp lệ")
    private String maPhien;
    @SoTienHopLe
    private String soTien;

    @ToiDaTrim(entity = DongGop.class, field = "nguoiDongGop", tenHienThi = "Người đóng")
    private String nguoiDong;

    @ToiDaTrim(entity = DongGop.class, field = "ghiChu", tenHienThi = "Ghi chú")
    private String ghiChu;

    @HinhThucHopLe
    private String hinhThuc;

    public Long getDotId() { return dotId; }
    public void setDotId(Long dotId) { this.dotId = dotId; }
    public Long getHoId() { return hoId; }
    public void setHoId(Long hoId) { this.hoId = hoId; }
    public String getMaPhien() { return maPhien; }
    public void setMaPhien(String maPhien) { this.maPhien = Chuoi.chuanHoa(maPhien); }
    public String getSoTien() { return soTien; }
    public void setSoTien(String soTien) { this.soTien = Chuoi.chuanHoa(soTien); }
    public String getNguoiDong() { return nguoiDong; }
    public void setNguoiDong(String nguoiDong) { this.nguoiDong = Chuoi.chuanHoa(nguoiDong); }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = Chuoi.chuanHoa(ghiChu); }
    public String getHinhThuc() { return hinhThuc; }
    public void setHinhThuc(String hinhThuc) { this.hinhThuc = Chuoi.chuanHoa(hinhThuc); }
}
