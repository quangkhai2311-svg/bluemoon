package vn.edu.hust.bluemoon.thuphi;

/** ghiTrung = true: lần đóng góp này đã được lưu trước đó, lần lưu vừa rồi không ghi thêm. */
public record KetQuaDongGop(DongGop dongGop, boolean ghiTrung) {
}
