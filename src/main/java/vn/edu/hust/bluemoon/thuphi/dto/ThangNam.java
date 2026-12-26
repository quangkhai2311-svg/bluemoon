package vn.edu.hust.bluemoon.thuphi.dto;

import java.time.Clock;
import java.time.LocalDate;
import vn.edu.hust.bluemoon.chung.rangbuoc.NamHopLe;
import vn.edu.hust.bluemoon.chung.rangbuoc.ThangHopLe;

/** Một tháng thu. Hàm service nhận kiểu này phải gắn {@code @Valid} trên tham số. */
public record ThangNam(@ThangHopLe int thang, @NamHopLe int nam) {

    /** Bỏ trống thì lấy tháng, năm hiện tại. */
    public static ThangNam tu(Integer thang, Integer nam, Clock clock) {
        LocalDate homNay = LocalDate.now(clock);
        return new ThangNam(thang == null ? homNay.getMonthValue() : thang, nam == null ? homNay.getYear() : nam);
    }

    public LocalDate dauThang() {
        return LocalDate.of(nam, thang, 1);
    }
}
