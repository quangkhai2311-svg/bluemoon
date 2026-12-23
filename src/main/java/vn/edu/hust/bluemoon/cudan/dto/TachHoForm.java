package vn.edu.hust.bluemoon.cudan.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import vn.edu.hust.bluemoon.cauhinh.db.KhongTrung;
import vn.edu.hust.bluemoon.cauhinh.db.PhaiCo;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.NgayHieuLuc;
import vn.edu.hust.bluemoon.chung.rangbuoc.SoDienThoaiHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.CanHoCoThat;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.CanHoDangCoHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.MaHoDaCo;

/** Tách một số người sang hộ mới ở căn hộ khác; mã hộ và căn hộ kiểm tra như khi thêm hộ. */
public class TachHoForm {

    @NotBlank(message = "Chưa nhập mã hộ")
    @ToiDaTrim(entity = Ho.class, field = "maHo", tenHienThi = "Mã hộ")
    @KhongTrung(value = MaHoDaCo.class, message = "Mã hộ đã tồn tại")
    private String maHo;

    @NotNull(message = "Chưa chọn căn hộ")
    @PhaiCo(value = CanHoCoThat.class, message = "Căn hộ không có trong danh mục")
    @KhongTrung(value = CanHoDangCoHo.class, message = "Căn hộ này đã có hộ")
    private Long canHoId;

    @SoDienThoaiHopLe
    private String soDienThoai;

    @NgayHieuLuc
    private String ngayTach;

    @NotNull(message = "Chưa chọn chủ hộ của hộ mới")
    private Long chuHoId;

    @NotEmpty(message = "Chưa chọn người tách đi")
    @Valid
    private List<@NotNull(message = "Danh sách thành viên có dòng trống") QuanHeForm> thanhVien;

    private Long phienBan;

    public String getMaHo() { return maHo; }
    public void setMaHo(String maHo) { this.maHo = Chuoi.ma(maHo); }
    public Long getCanHoId() { return canHoId; }
    public void setCanHoId(Long canHoId) { this.canHoId = canHoId; }
    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String soDienThoai) { this.soDienThoai = Chuoi.chuanHoa(soDienThoai); }
    public String getNgayTach() { return ngayTach; }
    public void setNgayTach(String ngayTach) { this.ngayTach = Chuoi.chuanHoa(ngayTach); }
    public Long getChuHoId() { return chuHoId; }
    public void setChuHoId(Long chuHoId) { this.chuHoId = chuHoId; }
    public List<QuanHeForm> getThanhVien() { return thanhVien; }
    public void setThanhVien(List<QuanHeForm> thanhVien) { this.thanhVien = thanhVien; }
    public Long getPhienBan() { return phienBan; }
    public void setPhienBan(Long phienBan) { this.phienBan = phienBan; }
}
