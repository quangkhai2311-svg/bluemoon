package vn.edu.hust.bluemoon.cudan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import vn.edu.hust.bluemoon.cauhinh.db.KhongTrung;
import vn.edu.hust.bluemoon.cauhinh.db.PhaiCo;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.SoDienThoaiHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.TaoMoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.CanHoCoThat;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.CanHoDangCoHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.MaHoDaCo;

public class HoForm {

    @NotBlank(groups = TaoMoi.class, message = "Chưa nhập mã hộ")
    @ToiDaTrim(groups = TaoMoi.class, entity = Ho.class, field = "maHo", tenHienThi = "Mã hộ")
    @KhongTrung(groups = TaoMoi.class, value = MaHoDaCo.class, message = "Mã hộ đã tồn tại")
    private String maHo;

    @NotNull(groups = TaoMoi.class, message = "Chưa chọn căn hộ")
    @PhaiCo(groups = TaoMoi.class, value = CanHoCoThat.class, message = "Căn hộ không có trong danh mục")
    @KhongTrung(groups = TaoMoi.class, value = CanHoDangCoHo.class, message = "Căn hộ này đã có hộ")
    private Long canHoId;

    @NotBlank(message = "Chưa nhập người đại diện")
    @ToiDaTrim(entity = Ho.class, field = "nguoiDaiDien", tenHienThi = "Tên người đại diện")
    private String nguoiDaiDien;

    @SoDienThoaiHopLe
    private String soDienThoai;

    private Long phienBan;

    public String getMaHo() { return maHo; }
    public void setMaHo(String maHo) { this.maHo = Chuoi.ma(maHo); }
    public Long getCanHoId() { return canHoId; }
    public void setCanHoId(Long canHoId) { this.canHoId = canHoId; }
    public String getNguoiDaiDien() { return nguoiDaiDien; }
    public void setNguoiDaiDien(String nguoiDaiDien) { this.nguoiDaiDien = Chuoi.chuanHoa(nguoiDaiDien); }
    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String soDienThoai) { this.soDienThoai = Chuoi.chuanHoa(soDienThoai); }
    public Long getPhienBan() { return phienBan; }
    public void setPhienBan(Long phienBan) { this.phienBan = phienBan; }
}
