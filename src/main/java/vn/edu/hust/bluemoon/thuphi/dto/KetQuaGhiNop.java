package vn.edu.hust.bluemoon.thuphi.dto;

import vn.edu.hust.bluemoon.thuphi.entity.LanNop;

/** ghiTrung = true: lần nộp này đã được lưu trước đó, lần lưu vừa rồi không ghi thêm (US-011 AC1). */
public record KetQuaGhiNop(LanNop lanNop, boolean ghiTrung) {
}
