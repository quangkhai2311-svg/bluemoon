package vn.edu.hust.bluemoon.taikhoan.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;

/** Tài khoản quản trị tối cao khai trong cấu hình; hệ thống luôn còn nó để vào được. */
@Component
class QuanTriGoc {

    private final String tenDangNhap;

    QuanTriGoc(@Value("${bluemoon.quan-tri.ten-dang-nhap:admin}") String tenDangNhap) {
        this.tenDangNhap = tenDangNhap;
    }

    boolean laTaiKhoanGoc(TaiKhoan taiKhoan) {
        return taiKhoan.getTenDangNhap().equalsIgnoreCase(tenDangNhap);
    }
}
