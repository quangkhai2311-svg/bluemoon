package vn.edu.hust.bluemoon.cauhinh.db;

/**
 * Một câu hỏi đọc dữ liệu, viết bằng một {@code record} chỉ có dữ liệu, đặt trong gói {@code truyvan} của module.
 * Service hỏi {@code db.hoi(new MaHoDaCo("H001"))} và nhận {@code T}; hàm nào trả lời, ở repository nào, chỉ DbGateway biết
 * nhờ {@link TraLoi}.
 */
public interface CauHoi<T> {
}
