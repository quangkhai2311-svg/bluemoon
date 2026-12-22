package vn.edu.hust.bluemoon.cudan.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Tách một số người sang hộ mới ở căn hộ khác; mã hộ và căn hộ kiểm tra như khi thêm hộ. */
public class TachHoForm {

    private String maHo;

    private Long canHoId;

    private String soDienThoai;

    private String ngayTach;

    @NotNull(message = "Chưa chọn chủ hộ của hộ mới")
    private Long chuHoId;

    @NotEmpty(message = "Chưa chọn người tách đi")
    @Valid
    private List<@NotNull QuanHeForm> thanhVien;

    private Long phienBan;

    public String getMaHo() { return maHo; }
    public void setMaHo(String maHo) { this.maHo = maHo; }
    public Long getCanHoId() { return canHoId; }
    public void setCanHoId(Long canHoId) { this.canHoId = canHoId; }
    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String soDienThoai) { this.soDienThoai = soDienThoai; }
    public String getNgayTach() { return ngayTach; }
    public void setNgayTach(String ngayTach) { this.ngayTach = ngayTach; }
    public Long getChuHoId() { return chuHoId; }
    public void setChuHoId(Long chuHoId) { this.chuHoId = chuHoId; }
    public List<@NotNull QuanHeForm> getThanhVien() { return thanhVien; }
    public void setThanhVien(List<@NotNull QuanHeForm> thanhVien) { this.thanhVien = thanhVien; }
    public Long getPhienBan() { return phienBan; }
    public void setPhienBan(Long phienBan) { this.phienBan = phienBan; }
}
