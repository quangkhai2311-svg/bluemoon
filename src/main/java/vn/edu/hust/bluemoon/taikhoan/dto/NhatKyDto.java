package vn.edu.hust.bluemoon.taikhoan.dto;

import java.time.LocalDateTime;

public record NhatKyDto(Long id, LocalDateTime thoiDiem, String nguoiThucHien,
                        String hanhDong, String doiTuong, String chiTiet) {
}
