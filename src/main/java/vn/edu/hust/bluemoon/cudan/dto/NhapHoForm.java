package vn.edu.hust.bluemoon.cudan.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.NgayHieuLuc;

/** Nội dung gửi lên khi nhập một hộ vào hộ khác. */
public class NhapHoForm {

    @NotNull(message = "Phải chọn hộ nhận")
    private Long hoDichId;

    @NgayHieuLuc
    private String ngayNhap;

    /** Quan hệ của từng người bên hộ cũ với chủ hộ của hộ nhận. */
    @Valid
    @NotEmpty(message = "Phải khai quan hệ của từng người được chuyển")
    private List<@NotNull(message = "Danh sách thành viên có dòng trống") QuanHeForm> thanhVien;

    /** Phiên bản hộ cũ mà người dùng đang xem, có thể trống. */
    private Long phienBan;

    public Long getHoDichId() {
        return hoDichId;
    }

    public void setHoDichId(Long hoDichId) {
        this.hoDichId = hoDichId;
    }

    public String getNgayNhap() {
        return ngayNhap;
    }

    public void setNgayNhap(String ngayNhap) {
        this.ngayNhap = Chuoi.chuanHoa(ngayNhap);
    }

    public List<QuanHeForm> getThanhVien() {
        return thanhVien;
    }

    public void setThanhVien(List<QuanHeForm> thanhVien) {
        this.thanhVien = thanhVien;
    }

    public Long getPhienBan() {
        return phienBan;
    }

    public void setPhienBan(Long phienBan) {
        this.phienBan = phienBan;
    }
}
