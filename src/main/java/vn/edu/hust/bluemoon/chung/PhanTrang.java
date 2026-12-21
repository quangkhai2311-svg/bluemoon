package vn.edu.hust.bluemoon.chung;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * Chuẩn phân trang & kích thước lô dùng chung (Single Source of Truth) cho mọi Controller và Service.
 */
public final class PhanTrang {

    public static final int TOI_DA = 200;
    public static final int KICH_THUOC_LO = 200;

    private PhanTrang() {
    }

    public static Pageable tao(int page, int size) {
        return PageRequest.of(Math.max(0, page), Math.clamp(size, 1, TOI_DA));
    }
}
