package vn.edu.hust.bluemoon.cudan.dto;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import vn.edu.hust.bluemoon.chung.rangbuoc.NgayHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;

public class TamTruForm {

    @NotNull(message = "Chưa chọn nhân khẩu")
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
    public void setTuNgay(String tuNgay) { this.tuNgay = tuNgay; }
    public String getDenNgay() { return denNgay; }
    public void setDenNgay(String denNgay) { this.denNgay = denNgay; }
    public String getDiaDiem() { return diaDiem; }
    public void setDiaDiem(String diaDiem) { this.diaDiem = diaDiem; }
    public String getLyDo() { return lyDo; }
    public void setLyDo(String lyDo) { this.lyDo = lyDo; }
}
