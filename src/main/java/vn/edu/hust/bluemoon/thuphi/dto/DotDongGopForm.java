package vn.edu.hust.bluemoon.thuphi.dto;

import jakarta.validation.constraints.NotBlank;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.NgayHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ThuTuNgay;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;

@ThuTuNgay(tu = "ngayBatDau", den = "ngayKetThuc")
public class DotDongGopForm {

    @NotBlank(message = "Chưa nhập tên đợt")
    @ToiDaTrim(entity = DotDongGop.class, field = "tenDot", tenHienThi = "Tên đợt")
    private String tenDot;

    @NotBlank(message = "Chưa nhập ngày bắt đầu")
    @NgayHopLe
    private String ngayBatDau;

    @NotBlank(message = "Chưa nhập ngày kết thúc")
    @NgayHopLe
    private String ngayKetThuc;

    public String getTenDot() { return tenDot; }
    public void setTenDot(String tenDot) { this.tenDot = Chuoi.chuanHoa(tenDot); }
    public String getNgayBatDau() { return ngayBatDau; }
    public void setNgayBatDau(String ngayBatDau) { this.ngayBatDau = Chuoi.chuanHoa(ngayBatDau); }
    public String getNgayKetThuc() { return ngayKetThuc; }
    public void setNgayKetThuc(String ngayKetThuc) { this.ngayKetThuc = Chuoi.chuanHoa(ngayKetThuc); }
}
