package vn.edu.hust.bluemoon.cudan.dto;

import jakarta.validation.constraints.NotNull;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;

/** Quan hệ của một nhân khẩu với chủ hộ mới. */
public class QuanHeForm {

    @NotNull(message = "Chưa chọn nhân khẩu")
    private Long nhanKhauId;

    @ToiDaTrim(entity = NhanKhau.class, field = "quanHeChuHo", tenHienThi = "Quan hệ với chủ hộ")
    private String quanHe;

    public Long getNhanKhauId() { return nhanKhauId; }
    public void setNhanKhauId(Long nhanKhauId) { this.nhanKhauId = nhanKhauId; }
    public String getQuanHe() { return quanHe; }
    public void setQuanHe(String quanHe) { this.quanHe = quanHe; }
}
