package vn.edu.hust.bluemoon.thuphi;

/** ghiTrung = true: lần nộp này đã được lưu trước đó, lần lưu vừa rồi không ghi thêm (US-011 AC1). */
public record KetQuaGhiNop(LanNop lanNop, boolean ghiTrung) {
}
