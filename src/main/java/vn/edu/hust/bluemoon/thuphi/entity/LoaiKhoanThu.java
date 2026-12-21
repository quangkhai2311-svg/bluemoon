package vn.edu.hust.bluemoon.thuphi.entity;


public enum LoaiKhoanThu {
    BAT_BUOC("Bắt buộc"), TU_NGUYEN("Tự nguyện");

    private final String ten;

    LoaiKhoanThu(String ten) { this.ten = ten; }

    public String getTen() { return ten; }
}
