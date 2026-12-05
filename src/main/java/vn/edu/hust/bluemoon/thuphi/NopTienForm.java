package vn.edu.hust.bluemoon.thuphi;

public class NopTienForm {

    private Long khoanPhaiThuId;
    /** Sinh khi mở form; gửi lại cùng mã này nghĩa là lưu lại cùng một lần nộp (US-011). */
    private String maPhien;
    private String soTien;
    private String nguoiNop;
    private String ghiChu;

    public Long getKhoanPhaiThuId() { return khoanPhaiThuId; }
    public void setKhoanPhaiThuId(Long khoanPhaiThuId) { this.khoanPhaiThuId = khoanPhaiThuId; }
    public String getMaPhien() { return maPhien; }
    public void setMaPhien(String maPhien) { this.maPhien = maPhien; }
    public String getSoTien() { return soTien; }
    public void setSoTien(String soTien) { this.soTien = soTien; }
    public String getNguoiNop() { return nguoiNop; }
    public void setNguoiNop(String nguoiNop) { this.nguoiNop = nguoiNop; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
}
