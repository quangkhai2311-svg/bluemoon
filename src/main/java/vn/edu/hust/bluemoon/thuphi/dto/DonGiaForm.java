package vn.edu.hust.bluemoon.thuphi.dto;

import vn.edu.hust.bluemoon.chung.Chuoi;
import vn.edu.hust.bluemoon.chung.rangbuoc.NamHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.SoTienHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ThangHopLe;

/** Đơn giá mới áp dụng cho các kỳ từ tháng này trở đi. */
public record DonGiaForm(@ThangHopLe Integer thang, @NamHopLe Integer nam, @SoTienHopLe(ten = "Đơn giá") String donGia,
                         Long phienBan) {
    public DonGiaForm {
        donGia = Chuoi.chuanHoa(donGia);
    }
}
