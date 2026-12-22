package vn.edu.hust.bluemoon.chung;

/** Nơi nhận từng dòng khi duyệt dữ liệu theo lô, được phép ném lỗi riêng như IOException. */
@FunctionalInterface
public interface NhanDong<T, E extends Exception> {
    void nhan(T dong) throws E;
}
