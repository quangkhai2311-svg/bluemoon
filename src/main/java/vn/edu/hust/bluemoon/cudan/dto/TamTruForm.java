package vn.edu.hust.bluemoon.cudan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import vn.edu.hust.bluemoon.cauhinh.db.PhaiCo;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.NgayHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ThuTuNgay;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.NhanKhauCoThat;

@ThuTuNgay(tu = "tuNgay", den = "denNgay")
public class TamTruForm {

    @NotNull(message = "Chưa chọn nhân khẩu")
    @PhaiCo(value = NhanKhauCoThat.class, message = "Nhân khẩu không còn ở trong hộ này")
    private Long nhanKhauId;

    @NotNull(message = "Chưa chọn tạm trú hay tạm vắng")
    private LoaiTamTru loai;

    @NotBlank(message = "Chưa nhập ngày bắt đầu")
    @NgayHopLe(message = "Ngày không tồn tại")
    private String tuNgay;

    @NotBlank(message = "Chưa nhập ngày kết thúc")
    @NgayHopLe(message = "Ngày không tồn tại")
    private String denNgay;

    @ToiDaTrim(entity = TamTruTamVang.class, field = "diaDiem")
    private String diaDiem;

    @ToiDaTrim(entity = TamTruTamVang.class, field = "lyDo")
    private String lyDo;

    public Long getNhanKhauId() { return nhanKhauId; }
    public void setNhanKhauId(Long nhanKhauId) { this.nhanKhauId = nhanKhauId; }
    public LoaiTamTru getLoai() { return loai; }
    public void setLoai(LoaiTamTru loai) { this.loai = loai; }
    public String getTuNgay() { return tuNgay; }
    public void setTuNgay(String tuNgay) { this.tuNgay = Chuoi.chuanHoa(tuNgay); }
    public String getDenNgay() { return denNgay; }
    public void setDenNgay(String denNgay) { this.denNgay = Chuoi.chuanHoa(denNgay); }
    public String getDiaDiem() { return diaDiem; }
    public void setDiaDiem(String diaDiem) { this.diaDiem = Chuoi.chuanHoa(diaDiem); }
    public String getLyDo() { return lyDo; }
    public void setLyDo(String lyDo) { this.lyDo = Chuoi.chuanHoa(lyDo); }
}
