package vn.edu.hust.bluemoon.cudan.dto;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.chung.rangbuoc.NgayHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.cudan.entity.GioiTinh;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;

/** Dùng cho thêm nhân khẩu (US-004), chuyển đến (US-005) và sửa; mã nhân khẩu chỉ cần khi tạo mới. */
public class NhanKhauForm {

    @NotBlank(groups = KiemTra.TaoMoi.class, message = "Chưa nhập mã nhân khẩu")
    @ToiDaTrim(groups = KiemTra.TaoMoi.class, entity = NhanKhau.class, field = "maNhanKhau", tenHienThi = "Mã nhân khẩu")
    private String maNhanKhau;

    @NotBlank(message = "Chưa nhập họ tên")
    @ToiDaTrim(entity = NhanKhau.class, field = "hoTen", tenHienThi = "Họ tên")
    private String hoTen;

    @NotBlank(message = "Chưa nhập ngày sinh")
    @NgayHopLe(khongTuongLai = true, message = "Ngày sinh không tồn tại", messageTuongLai = "Ngày sinh không được ở tương lai")
    private String ngaySinh;

    private GioiTinh gioiTinh;

    @Pattern(regexp = "\\s*(\\d{12}|\\d{9})?\\s*", message = "Số CCCD gồm 12 chữ số (CMND cũ 9 chữ số)")
    private String soCccd;

    @ToiDaTrim(entity = NhanKhau.class, field = "quanHeChuHo", tenHienThi = "Quan hệ với chủ hộ")
    private String quanHeChuHo;

    /** Chỉ dùng khi chuyển đến. */
    private String ngayChuyenDen;

    @ToiDaTrim(entity = BienDong.class, field = "diaDiem", tenHienThi = "Nơi chuyển từ")
    private String noiChuyenTu;

    /** Chỉ dùng khi sửa: phiên bản hồ sơ người dùng đang xem. */
    private Long phienBan;

    public Long getPhienBan() { return phienBan; }
    public void setPhienBan(Long phienBan) { this.phienBan = phienBan; }
    public String getMaNhanKhau() { return maNhanKhau; }
    public void setMaNhanKhau(String maNhanKhau) { this.maNhanKhau = maNhanKhau; }
    public String getHoTen() { return hoTen; }
    public void setHoTen(String hoTen) { this.hoTen = hoTen; }
    public String getNgaySinh() { return ngaySinh; }
    public void setNgaySinh(String ngaySinh) { this.ngaySinh = ngaySinh; }
    public GioiTinh getGioiTinh() { return gioiTinh; }
    public void setGioiTinh(GioiTinh gioiTinh) { this.gioiTinh = gioiTinh; }
    public String getSoCccd() { return soCccd; }
    public void setSoCccd(String soCccd) { this.soCccd = soCccd; }
    public String getQuanHeChuHo() { return quanHeChuHo; }
    public void setQuanHeChuHo(String quanHeChuHo) { this.quanHeChuHo = quanHeChuHo; }
    public String getNgayChuyenDen() { return ngayChuyenDen; }
    public void setNgayChuyenDen(String ngayChuyenDen) { this.ngayChuyenDen = ngayChuyenDen; }
    public String getNoiChuyenTu() { return noiChuyenTu; }
    public void setNoiChuyenTu(String noiChuyenTu) { this.noiChuyenTu = noiChuyenTu; }
}
