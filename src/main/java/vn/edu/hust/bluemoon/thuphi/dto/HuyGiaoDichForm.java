package vn.edu.hust.bluemoon.thuphi.dto;

import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;

/** Form hủy phiếu thu hoặc phiếu đóng góp ghi nhầm (bắt buộc nhập lý do, không xóa cứng). */
public class HuyGiaoDichForm {

    @ToiDaTrim(entity = LanNop.class, field = "lyDoHuy", tenHienThi = "Lý do hủy")
    private String lyDo;

    public HuyGiaoDichForm() {
    }

    public HuyGiaoDichForm(String lyDo) {
        this.lyDo = lyDo;
    }

    public String getLyDo() {
        return lyDo;
    }

    public void setLyDo(String lyDo) {
        this.lyDo = lyDo;
    }
}
