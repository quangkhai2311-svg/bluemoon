package vn.edu.hust.bluemoon.taikhoan.dto;

/** CQRS Read DTO cho tài khoản: nạp trực tiếp từ SQL Projection, không bao giờ đọc cột mat_khau vào RAM. */
public record TaiKhoanDto(Long id, String tenDangNhap, String hoTen, String vaiTro,
                          String tenVaiTro, boolean hoatDong, String soDienThoai) {
}
