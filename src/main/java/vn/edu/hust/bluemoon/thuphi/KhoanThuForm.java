package vn.edu.hust.bluemoon.thuphi;

public class KhoanThuForm {

    private String maKhoanThu;
    private String tenKhoanThu;
    private LoaiKhoanThu loai;
    private CachTinh cachTinh;
    /** Nhận dạng chuỗi để đọc được kiểu gõ 7.000 hay 7,000. */
    private String donGia;
    private String ghiChu;

    public String getMaKhoanThu() { return maKhoanThu; }
    public void setMaKhoanThu(String maKhoanThu) { this.maKhoanThu = maKhoanThu; }
    public String getTenKhoanThu() { return tenKhoanThu; }
    public void setTenKhoanThu(String tenKhoanThu) { this.tenKhoanThu = tenKhoanThu; }
    public LoaiKhoanThu getLoai() { return loai; }
    public void setLoai(LoaiKhoanThu loai) { this.loai = loai; }
    public CachTinh getCachTinh() { return cachTinh; }
    public void setCachTinh(CachTinh cachTinh) { this.cachTinh = cachTinh; }
    public String getDonGia() { return donGia; }
    public void setDonGia(String donGia) { this.donGia = donGia; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
}
