package vn.edu.hust.bluemoon.thuphi.dto;

import vn.edu.hust.bluemoon.chung.rangbuoc.NgayHopLe;

public class KyThuForm {

    private Integer thang;
    private Integer nam;
    @NgayHopLe
    private String hanNop;

    public Integer getThang() { return thang; }
    public void setThang(Integer thang) { this.thang = thang; }
    public Integer getNam() { return nam; }
    public void setNam(Integer nam) { this.nam = nam; }
    public String getHanNop() { return hanNop; }
    public void setHanNop(String hanNop) { this.hanNop = hanNop; }
}
