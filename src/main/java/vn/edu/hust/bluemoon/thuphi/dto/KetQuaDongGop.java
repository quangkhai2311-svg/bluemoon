package vn.edu.hust.bluemoon.thuphi.dto;

import vn.edu.hust.bluemoon.thuphi.entity.DongGop;

/** ghiTrung = true: lần đóng góp này đã được lưu trước đó, lần lưu vừa rồi không ghi thêm. */
public record KetQuaDongGop(DongGop dongGop, boolean ghiTrung) {
}
