package vn.edu.hust.bluemoon.cudan.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Đổi chủ hộ: kèm quan hệ của MỌI người còn lại với chủ hộ mới, vì quan hệ với chủ hộ cũ không còn đúng. */
public class DoiChuHoForm {

    @NotNull(message = "Chưa chọn chủ hộ mới")
    private Long nhanKhauId;

    @NotNull(message = "Chưa gửi danh sách nhân khẩu")
    @Valid
    private List<@NotNull(message = "Danh sách thành viên có dòng trống") QuanHeForm> thanhVien;

    private Long phienBan;

    public Long getNhanKhauId() { return nhanKhauId; }
    public void setNhanKhauId(Long nhanKhauId) { this.nhanKhauId = nhanKhauId; }
    public List<QuanHeForm> getThanhVien() { return thanhVien; }
    public void setThanhVien(List<QuanHeForm> thanhVien) { this.thanhVien = thanhVien; }
    public Long getPhienBan() { return phienBan; }
    public void setPhienBan(Long phienBan) { this.phienBan = phienBan; }
}
