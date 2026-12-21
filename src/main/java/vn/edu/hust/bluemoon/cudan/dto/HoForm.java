package vn.edu.hust.bluemoon.cudan.dto;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.rangbuoc.SoDienThoaiHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.cudan.entity.Ho;

public class HoForm {

    @NotBlank(groups = KiemTra.TaoMoi.class, message = "Chưa nhập mã hộ")
    @ToiDaTrim(groups = KiemTra.TaoMoi.class, entity = Ho.class, field = "maHo", tenHienThi = "Mã hộ")
    private String maHo;

    @NotNull(groups = KiemTra.TaoMoi.class, message = "Chưa chọn căn hộ")
    private Long canHoId;

    @NotBlank(message = "Chưa nhập người đại diện")
    @ToiDaTrim(entity = Ho.class, field = "nguoiDaiDien", tenHienThi = "Tên người đại diện")
    private String nguoiDaiDien;

    @SoDienThoaiHopLe
    private String soDienThoai;

    private Long phienBan;

    public String getMaHo() { return maHo; }
    public void setMaHo(String maHo) { this.maHo = maHo; }
    public Long getCanHoId() { return canHoId; }
    public void setCanHoId(Long canHoId) { this.canHoId = canHoId; }
    public String getNguoiDaiDien() { return nguoiDaiDien; }
    public void setNguoiDaiDien(String nguoiDaiDien) { this.nguoiDaiDien = nguoiDaiDien; }
    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String soDienThoai) { this.soDienThoai = soDienThoai; }
    public Long getPhienBan() { return phienBan; }
    public void setPhienBan(Long phienBan) { this.phienBan = phienBan; }
}
