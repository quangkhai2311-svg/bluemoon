package vn.edu.hust.bluemoon.taikhoan.dto;

import jakarta.validation.constraints.NotBlank;

public record CapLaiMatKhauRequest(@NotBlank(message = "Chưa nhập mật khẩu mới") @MatKhauHopLe String matKhauMoi) {

    /** Không để mật khẩu lọt vào log khi in đối tượng. */
    @Override
    public String toString() {
        return "CapLaiMatKhauRequest";
    }
}
