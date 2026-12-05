package vn.edu.hust.bluemoon.chung;

import java.math.BigDecimal;
import org.springframework.stereotype.Component;

/** Dùng trong giao diện: ${@dinhDang.tien(x)} → "528.500 đ". */
@Component("dinhDang")
public class DinhDang {

    public String tien(BigDecimal x) {
        return SoTien.hienThi(x);
    }

    /** Số không có đơn vị, VD đơn giá "7.000". */
    public String so(BigDecimal x) {
        return x == null ? "–" : SoTien.hienThi(x).replace(" đ", "");
    }
}
