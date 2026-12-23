package vn.edu.hust.bluemoon.thuphi.dto;

import jakarta.validation.constraints.NotBlank;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.chung.rangbuoc.SoTienHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.thuphi.entity.HinhThucThanhToan;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;

/** Form điều chỉnh số tiền phiếu thu đã ghi (tự động hủy phiếu cũ + sinh phiếu mới nguyên tử trong cùng 1 giao dịch). */
public class DieuChinhGiaoDichForm {

    @SoTienHopLe
    private String soTienMoi;
    /** Trống thì giữ hình thức của phiếu cũ. */
    @HinhThucHopLe
    private String hinhThuc;

    @NotBlank(message = "Chưa nhập lý do điều chỉnh")
    @ToiDaTrim(entity = LanNop.class, field = "lyDoHuy", tenHienThi = "Lý do điều chỉnh")
    private String lyDo;

    public DieuChinhGiaoDichForm() {
    }

    public DieuChinhGiaoDichForm(String soTienMoi, String lyDo) {
        setSoTienMoi(soTienMoi);
        setLyDo(lyDo);
    }

    public String getSoTienMoi() { return soTienMoi; }
    public void setSoTienMoi(String soTienMoi) { this.soTienMoi = Chuoi.chuanHoa(soTienMoi); }
    public String getHinhThuc() { return hinhThuc; }
    public void setHinhThuc(String hinhThuc) { this.hinhThuc = Chuoi.chuanHoa(hinhThuc); }
    public String getLyDo() { return lyDo; }
    public void setLyDo(String lyDo) { this.lyDo = Chuoi.chuanHoa(lyDo); }

    public HinhThucThanhToan hinhThucMoi(HinhThucThanhToan cu) {
        return hinhThuc == null ? cu : HinhThucThanhToan.tuChuoi(hinhThuc);
    }

    public String lyDoHuyPhieuCu() {
        return "Điều chỉnh sang " + SoTien.hienThi(SoTien.doc(soTienMoi)) + ": " + lyDo;
    }

    public String ghiChuPhieuMoi(String maPhieuCu) {
        return "Điều chỉnh từ " + maPhieuCu + ": " + lyDo;
    }
}
