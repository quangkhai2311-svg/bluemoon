package vn.edu.hust.bluemoon.thuphi.dto;

import jakarta.validation.constraints.NotBlank;
import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;

/** Form hủy phiếu thu hoặc phiếu đóng góp ghi nhầm (bắt buộc nhập lý do, không xóa cứng). */
public class HuyGiaoDichForm {

    @NotBlank(message = "Chưa nhập lý do hủy")
    @ToiDaTrim(entity = LanNop.class, field = "lyDoHuy", tenHienThi = "Lý do hủy")
    private String lyDo;

    public HuyGiaoDichForm() {
    }

    public HuyGiaoDichForm(String lyDo) {
        setLyDo(lyDo);
    }

    public String getLyDo() {
        return lyDo;
    }

    public void setLyDo(String lyDo) {
        this.lyDo = Chuoi.chuanHoa(lyDo);
    }
}
