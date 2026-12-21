package vn.edu.hust.bluemoon.thuphi.dto;

import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;

/** Form điều chỉnh số tiền phiếu thu đã ghi (tự động hủy phiếu cũ + sinh phiếu mới nguyên tử trong cùng 1 giao dịch). */
public class DieuChinhGiaoDichForm {

    private String soTienMoi;
    private String hinhThuc;

    @ToiDaTrim(entity = LanNop.class, field = "lyDoHuy", tenHienThi = "Lý do điều chỉnh")
    private String lyDo;

    public DieuChinhGiaoDichForm() {
    }

    public DieuChinhGiaoDichForm(String soTienMoi, String lyDo) {
        this.soTienMoi = soTienMoi;
        this.lyDo = lyDo;
    }

    public String getSoTienMoi() { return soTienMoi; }
    public void setSoTienMoi(String soTienMoi) { this.soTienMoi = soTienMoi; }
    public String getHinhThuc() { return hinhThuc; }
    public void setHinhThuc(String hinhThuc) { this.hinhThuc = hinhThuc; }
    public String getLyDo() { return lyDo; }
    public void setLyDo(String lyDo) { this.lyDo = lyDo; }
}
