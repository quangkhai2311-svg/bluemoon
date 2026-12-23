package vn.edu.hust.bluemoon.thuphi.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import vn.edu.hust.bluemoon.chung.NgayThang;
import vn.edu.hust.bluemoon.chung.NghiepVuException;

/** Khoảng ngày của báo cáo, tính cả hai đầu; không tạo được khoảng ngược. */
public record KhoangNgay(LocalDate tu, LocalDate den) {

    public KhoangNgay {
        if (den.isBefore(tu)) throw new NghiepVuException("denNgay", "Đến ngày phải từ ngày bắt đầu trở đi");
    }

    /** Bỏ trống ngày nào thì lấy từ đầu tháng này, hoặc đến hôm nay. */
    public static KhoangNgay doc(String tuNgay, String denNgay, LocalDate homNay) {
        LocalDate tu = NgayThang.doc(tuNgay);
        LocalDate den = NgayThang.doc(denNgay);
        return new KhoangNgay(tu == null ? homNay.withDayOfMonth(1) : tu, den == null ? homNay : den);
    }

    public LocalDateTime tuLuc() {
        return tu.atStartOfDay();
    }

    /** Không tính thời điểm này. */
    public LocalDateTime truocLuc() {
        return den.plusDays(1).atStartOfDay();
    }
}
