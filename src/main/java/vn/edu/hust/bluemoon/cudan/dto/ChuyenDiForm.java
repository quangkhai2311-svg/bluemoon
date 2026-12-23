package vn.edu.hust.bluemoon.cudan.dto;

import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.NgayHieuLuc;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.cudan.entity.BienDong;

public class ChuyenDiForm {

    @NgayHieuLuc
    private String ngayChuyenDi;

    @ToiDaTrim(entity = BienDong.class, field = "diaDiem", tenHienThi = "Nơi chuyển đến")
    private String noiChuyenDen;

    public String getNgayChuyenDi() { return ngayChuyenDi; }
    public void setNgayChuyenDi(String ngayChuyenDi) { this.ngayChuyenDi = Chuoi.chuanHoa(ngayChuyenDi); }
    public String getNoiChuyenDen() { return noiChuyenDen; }
    public void setNoiChuyenDen(String noiChuyenDen) { this.noiChuyenDen = Chuoi.chuanHoa(noiChuyenDen); }
}
