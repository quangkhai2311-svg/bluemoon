package vn.edu.hust.bluemoon.taikhoan.dto;

import jakarta.validation.constraints.NotBlank;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;

public record DangKyRequest(
        @NotBlank(message = "Chưa nhập tên đăng nhập")
        @ToiDaTrim(entity = TaiKhoan.class, field = "tenDangNhap", tenHienThi = "Tên đăng nhập") String tenDangNhap,
        @NotBlank(message = "Chưa nhập họ tên")
        @ToiDaTrim(entity = TaiKhoan.class, field = "hoTen", tenHienThi = "Họ tên") String hoTen,
        @NotBlank(message = "Chưa nhập mật khẩu") String matKhau,
        @NotBlank(message = "Chưa nhập vai trò")
        @ToiDaTrim(entity = TaiKhoan.class, field = "maVaiTro", tenHienThi = "Vai trò") String vaiTro) {}
