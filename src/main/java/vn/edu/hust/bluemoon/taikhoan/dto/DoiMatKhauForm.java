package vn.edu.hust.bluemoon.taikhoan.dto;

import jakarta.validation.constraints.NotBlank;
import vn.edu.hust.bluemoon.chung.rangbuoc.TrungKhop;

@TrungKhop(truong = "nhapLai", voi = "matKhauMoi", message = "Nhập lại không khớp với mật khẩu mới")
public class DoiMatKhauForm {

    @NotBlank(message = "Chưa nhập mật khẩu hiện tại")
    private String matKhauCu;
    @NotBlank(message = "Chưa nhập mật khẩu mới")
    @MatKhauHopLe
    private String matKhauMoi;
    @NotBlank(message = "Chưa nhập lại mật khẩu mới")
    private String nhapLai;

    public String getMatKhauCu() { return matKhauCu; }
    public void setMatKhauCu(String matKhauCu) { this.matKhauCu = matKhauCu; }
    public String getMatKhauMoi() { return matKhauMoi; }
    public void setMatKhauMoi(String matKhauMoi) { this.matKhauMoi = matKhauMoi; }
    public String getNhapLai() { return nhapLai; }
    public void setNhapLai(String nhapLai) { this.nhapLai = nhapLai; }
}
