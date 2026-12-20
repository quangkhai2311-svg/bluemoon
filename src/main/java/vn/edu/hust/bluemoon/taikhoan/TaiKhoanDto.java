package vn.edu.hust.bluemoon.taikhoan;

/** CQRS Read DTO cho tài khoản: nạp trực tiếp từ SQL Projection, không bao giờ đọc cột mat_khau vào RAM. */
public record TaiKhoanDto(Long id, String tenDangNhap, String hoTen, String vaiTro,
                          String tenVaiTro, boolean hoatDong, String soDienThoai) {
    public static TaiKhoanDto tu(TaiKhoan tk) {
        String tenVt = tk.getVaiTro() != null ? tk.getVaiTro().getTen() : tk.getMaVaiTro();
        return new TaiKhoanDto(tk.getId(), tk.getTenDangNhap(), tk.getHoTen(),
                tk.getMaVaiTro(), tenVt, tk.isHoatDong(), tk.getSoDienThoai());
    }
}
