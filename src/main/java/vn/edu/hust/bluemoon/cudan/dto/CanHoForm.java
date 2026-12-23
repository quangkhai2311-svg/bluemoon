package vn.edu.hust.bluemoon.cudan.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import vn.edu.hust.bluemoon.cauhinh.db.KhongTrung;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.TaoMoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.MaCanHoDaCo;

public class CanHoForm {

    @NotBlank(groups = TaoMoi.class, message = "Chưa nhập mã căn hộ")
    @ToiDaTrim(groups = TaoMoi.class, entity = CanHo.class, field = "maCanHo", tenHienThi = "Mã căn hộ")
    @KhongTrung(groups = TaoMoi.class, value = MaCanHoDaCo.class, message = "Mã căn hộ đã tồn tại")
    private String maCanHo;

    private Integer tang;

    @NotNull(message = "Chưa nhập diện tích")
    @DecimalMin(value = "0.01", message = "Diện tích phải lớn hơn 0")
    @Digits(integer = 6, fraction = 2, message = "Diện tích vượt giới hạn cho phép (tối đa 999999.99)")
    private BigDecimal dienTich;

    @ToiDaTrim(entity = CanHo.class, field = "ghiChu", tenHienThi = "Ghi chú")
    private String ghiChu;

    private Long phienBan;

    public static CanHoForm tu(CanHo c) {
        CanHoForm f = new CanHoForm();
        f.maCanHo = c.getMaCanHo();
        f.tang = c.getTang();
        f.dienTich = c.getDienTich();
        f.ghiChu = c.getGhiChu();
        f.phienBan = c.getPhienBan();
        return f;
    }

    public String getMaCanHo() { return maCanHo; }
    public void setMaCanHo(String maCanHo) { this.maCanHo = Chuoi.ma(maCanHo); }
    public Integer getTang() { return tang; }
    public void setTang(Integer tang) { this.tang = tang; }
    public BigDecimal getDienTich() { return dienTich; }
    public void setDienTich(BigDecimal dienTich) { this.dienTich = dienTich; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = Chuoi.chuanHoa(ghiChu); }
    public Long getPhienBan() { return phienBan; }
    public void setPhienBan(Long phienBan) { this.phienBan = phienBan; }
}
