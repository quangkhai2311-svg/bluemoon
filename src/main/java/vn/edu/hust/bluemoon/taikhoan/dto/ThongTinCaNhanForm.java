package vn.edu.hust.bluemoon.taikhoan.dto;

import jakarta.validation.constraints.NotBlank;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.SoDienThoaiHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;

public class ThongTinCaNhanForm {

    @NotBlank(message = "Chưa nhập họ tên")
    @ToiDaTrim(entity = TaiKhoan.class, field = "hoTen", tenHienThi = "Họ tên")
    private String hoTen;

    @SoDienThoaiHopLe
    private String soDienThoai;

    public String getHoTen() { return hoTen; }
    public void setHoTen(String hoTen) { this.hoTen = Chuoi.chuanHoa(hoTen); }
    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String soDienThoai) { this.soDienThoai = Chuoi.chuanHoa(soDienThoai); }
}
