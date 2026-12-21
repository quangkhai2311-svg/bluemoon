package vn.edu.hust.bluemoon.thuphi.entity;


/** Cách tính số phải thu của khoản bắt buộc (RAW-018: phí dịch vụ, phí quản lý tính theo diện tích). */
public enum CachTinh {
    THEO_DIEN_TICH("Theo diện tích (đ/m²)", "đ/m²"),
    THEO_HO("Cố định theo hộ (đ/hộ)", "đ/hộ");

    private final String ten;
    private final String donVi;

    CachTinh(String ten, String donVi) {
        this.ten = ten;
        this.donVi = donVi;
    }

    public String getTen() { return ten; }
    public String getDonVi() { return donVi; }
}
