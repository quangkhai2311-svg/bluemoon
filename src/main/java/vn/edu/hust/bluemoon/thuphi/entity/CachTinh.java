package vn.edu.hust.bluemoon.thuphi.entity;

import java.math.BigDecimal;

import vn.edu.hust.bluemoon.chung.SoTien;

/** Cách tính số phải thu của khoản bắt buộc (RAW-018: phí dịch vụ, phí quản lý tính theo diện tích). */
public enum CachTinh {
    THEO_DIEN_TICH("Theo diện tích (đ/m²)", "đ/m²", true,
            (donGia, dienTich) -> dienTich == null || dienTich.signum() <= 0 ? null : dienTich.multiply(donGia)),
    THEO_HO("Cố định theo hộ (đ/hộ)", "đ/hộ", false, (donGia, dienTich) -> donGia);

    private final String ten;
    private final String donVi;
    private final boolean theoDienTich;
    private final CongThuc congThuc;

    CachTinh(String ten, String donVi, boolean theoDienTich, CongThuc congThuc) {
        this.ten = ten;
        this.donVi = donVi;
        this.theoDienTich = theoDienTich;
        this.congThuc = congThuc;
    }

    public String getTen() { return ten; }
    public String getDonVi() { return donVi; }

    /** Số phải thu, làm tròn đến đồng; null khi chưa đủ dữ liệu để tính. */
    public BigDecimal soPhaiThu(BigDecimal donGia, BigDecimal dienTich) {
        BigDecimal tien = congThuc.tinh(donGia, dienTich);
        return tien == null ? null : SoTien.lamTron(tien);
    }

    /** Diện tích ghi lại cùng khoản phải thu; null nếu cách tính này không dùng tới. */
    public BigDecimal dienTichApDung(BigDecimal dienTich) { return theoDienTich ? dienTich : null; }
}
