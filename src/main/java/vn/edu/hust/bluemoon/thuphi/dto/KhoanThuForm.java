package vn.edu.hust.bluemoon.thuphi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import vn.edu.hust.bluemoon.cauhinh.db.KhongTrung;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.SoTienHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.MaKhoanThuDaCo;

@DuCachTinhGia
public class KhoanThuForm {

    @NotBlank(message = "Chưa nhập mã khoản thu")
    @ToiDaTrim(entity = KhoanThu.class, field = "maKhoanThu", tenHienThi = "Mã khoản thu")
    @KhongTrung(value = MaKhoanThuDaCo.class, message = "Mã khoản thu đã tồn tại")
    private String maKhoanThu;

    @NotBlank(message = "Chưa nhập tên khoản thu")
    @ToiDaTrim(entity = KhoanThu.class, field = "tenKhoanThu", tenHienThi = "Tên khoản thu")
    private String tenKhoanThu;

    @NotNull(message = "Chưa chọn loại khoản thu")
    private LoaiKhoanThu loai;

    private CachTinh cachTinh;

    /** Nhận dạng chuỗi để đọc được kiểu gõ 7.000 hay 7,000. */
    @SoTienHopLe(ten = "Đơn giá", batBuoc = false, duocBang0 = true)
    private String donGia;

    @ToiDaTrim(entity = KhoanThu.class, field = "ghiChu", tenHienThi = "Ghi chú")
    private String ghiChu;

    public String getMaKhoanThu() { return maKhoanThu; }
    public void setMaKhoanThu(String maKhoanThu) { this.maKhoanThu = Chuoi.ma(maKhoanThu); }
    public String getTenKhoanThu() { return tenKhoanThu; }
    public void setTenKhoanThu(String tenKhoanThu) { this.tenKhoanThu = Chuoi.chuanHoa(tenKhoanThu); }
    public LoaiKhoanThu getLoai() { return loai; }
    public void setLoai(LoaiKhoanThu loai) { this.loai = loai; }
    public CachTinh getCachTinh() { return cachTinh; }
    public void setCachTinh(CachTinh cachTinh) { this.cachTinh = cachTinh; }
    public String getDonGia() { return donGia; }
    public void setDonGia(String donGia) { this.donGia = Chuoi.chuanHoa(donGia); }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = Chuoi.chuanHoa(ghiChu); }
}
