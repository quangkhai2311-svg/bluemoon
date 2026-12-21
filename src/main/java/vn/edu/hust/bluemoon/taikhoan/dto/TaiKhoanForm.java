package vn.edu.hust.bluemoon.taikhoan.dto;

import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTro;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;

public class TaiKhoanForm {

    @ToiDaTrim(entity = TaiKhoan.class, field = "tenDangNhap", tenHienThi = "Tên đăng nhập")
    private String tenDangNhap;

    @ToiDaTrim(entity = TaiKhoan.class, field = "hoTen", tenHienThi = "Họ tên")
    private String hoTen;

    private String matKhau;
    private VaiTro vaiTro;

    public String getTenDangNhap() { return tenDangNhap; }
    public void setTenDangNhap(String tenDangNhap) { this.tenDangNhap = tenDangNhap; }
    public String getHoTen() { return hoTen; }
    public void setHoTen(String hoTen) { this.hoTen = hoTen; }
    public String getMatKhau() { return matKhau; }
    public void setMatKhau(String matKhau) { this.matKhau = matKhau; }
    public VaiTro getVaiTro() { return vaiTro; }
    public void setVaiTro(VaiTro vaiTro) { this.vaiTro = vaiTro; }
}
