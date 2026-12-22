package vn.edu.hust.bluemoon.cudan.dto;

import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;

/** Cả hộ chuyển đi: mọi người còn ở được ghi chuyển đi cùng ngày. */
public class DongHoForm {

    private String ngayDong;

    @ToiDaTrim(entity = BienDong.class, field = "diaDiem", tenHienThi = "Nơi chuyển đến")
    private String noiChuyenDen;

    private Long phienBan;

    public String getNgayDong() { return ngayDong; }
    public void setNgayDong(String ngayDong) { this.ngayDong = ngayDong; }
    public String getNoiChuyenDen() { return noiChuyenDen; }
    public void setNoiChuyenDen(String noiChuyenDen) { this.noiChuyenDen = noiChuyenDen; }
    public Long getPhienBan() { return phienBan; }
    public void setPhienBan(Long phienBan) { this.phienBan = phienBan; }
}
