package vn.edu.hust.bluemoon.thuphi.dto;

import java.time.Clock;
import java.time.LocalDate;
import vn.edu.hust.bluemoon.chung.KiemTra;

public record ThangNam(int thang, int nam) {
    public ThangNam {
        kiemTra(new KiemTra(), thang, nam).nemNeuCoLoi();
    }

    public static ThangNam tu(Integer thang, Integer nam, Clock clock) {
        LocalDate nay = LocalDate.now(clock);
        return new ThangNam(thang == null ? nay.getMonthValue() : thang, nam == null ? nay.getYear() : nam);
    }

    public static KiemTra kiemTra(KiemTra kt, Integer thang, Integer nam) {
        return kt.batBuoc("thang", thang, "tháng").batBuoc("nam", nam, "năm")
                .neu(thang != null && (thang < 1 || thang > 12), "thang", "Tháng phải từ 1 đến 12")
                .neu(nam != null && (nam < 2000 || nam > 2100), "nam", "Năm không hợp lệ");
    }
}
