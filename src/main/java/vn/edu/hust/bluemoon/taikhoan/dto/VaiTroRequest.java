package vn.edu.hust.bluemoon.taikhoan.dto;

import jakarta.validation.constraints.NotBlank;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.taikhoan.entity.VaiTroEntity;

public record VaiTroRequest(
        @NotBlank(groups = KiemTra.TaoMoi.class, message = "Chưa nhập mã vai trò")
        @ToiDaTrim(entity = VaiTroEntity.class, field = "maVaiTro", tenHienThi = "Mã vai trò") String maVaiTro,
        @NotBlank(message = "Chưa nhập tên vai trò")
        @ToiDaTrim(entity = VaiTroEntity.class, field = "tenVaiTro", tenHienThi = "Tên vai trò") String tenVaiTro,
        String quyenChuoi,
        Long phienBan) {}
