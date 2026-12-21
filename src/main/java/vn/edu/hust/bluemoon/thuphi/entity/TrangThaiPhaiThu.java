package vn.edu.hust.bluemoon.thuphi.entity;


public enum TrangThaiPhaiThu {
    DA_LAP("Đã lập"), CHUA_LAP_DUOC("Chưa lập được");

    private final String ten;

    TrangThaiPhaiThu(String ten) { this.ten = ten; }

    public String getTen() { return ten; }
}
