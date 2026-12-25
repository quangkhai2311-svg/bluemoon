package vn.edu.hust.bluemoon.thuphi.dto;

import vn.edu.hust.bluemoon.thuphi.entity.TrangThaiPhaiThu;

/** Khoản phải thu đã có trong kỳ, đủ để biết có phải tính lại không. Không nạp cả dòng, vì số đã thu đổi lúc nào cũng được. */
public record KhoanTrongKy(Long id, Long hoId, TrangThaiPhaiThu trangThai) {
    public boolean daLap() {
        return trangThai == TrangThaiPhaiThu.DA_LAP;
    }
}
