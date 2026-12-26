package vn.edu.hust.bluemoon.chung;

/** Nơi nhận từng dòng khi duyệt dữ liệu theo lô, được phép ném lỗi riêng như IOException. */
@FunctionalInterface
public interface NhanTungDong<T, E extends Exception> {
    void nhan(T dongDuLieu) throws E;
}
