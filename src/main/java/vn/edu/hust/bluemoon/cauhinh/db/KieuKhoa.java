package vn.edu.hust.bluemoon.cauhinh.db;

/** Chính sách khóa có thể tùy chỉnh cho khối lệnh nguyên tử trên {@link DbGateway}. */
public enum KieuKhoa {
    /** Không khóa dòng (dùng UNIQUE constraint hoặc chỉ đọc MVCC snapshot). */
    KHONG_KHOA,
    /** Khóa bi quan cấp dòng (SELECT ... FOR UPDATE, timeout 3s). */
    KHOA_DONG
}
