package vn.edu.hust.bluemoon.thuphi.dto;

import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.NamHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.NgayHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ThangHopLe;

public class KyThuForm {

    @ThangHopLe
    private Integer thang;
    @NamHopLe
    private Integer nam;
    @NgayHopLe
    private String hanNop;

    public Integer getThang() { return thang; }
    public void setThang(Integer thang) { this.thang = thang; }
    public Integer getNam() { return nam; }
    public void setNam(Integer nam) { this.nam = nam; }
    public String getHanNop() { return hanNop; }
    public void setHanNop(String hanNop) { this.hanNop = Chuoi.chuanHoa(hanNop); }
}
