package vn.edu.hust.bluemoon.thuphi;

public class DongGopForm {

    private Long dotId;
    private Long hoId;
    /** Sinh khi mở form; gửi lại cùng mã này nghĩa là lưu lại cùng một lần đóng góp. */
    private String maPhien;
    private String soTien;
    private String nguoiDong;
    private String ghiChu;

    public Long getDotId() { return dotId; }
    public void setDotId(Long dotId) { this.dotId = dotId; }
    public Long getHoId() { return hoId; }
    public void setHoId(Long hoId) { this.hoId = hoId; }
    public String getMaPhien() { return maPhien; }
    public void setMaPhien(String maPhien) { this.maPhien = maPhien; }
    public String getSoTien() { return soTien; }
    public void setSoTien(String soTien) { this.soTien = soTien; }
    public String getNguoiDong() { return nguoiDong; }
    public void setNguoiDong(String nguoiDong) { this.nguoiDong = nguoiDong; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
}
