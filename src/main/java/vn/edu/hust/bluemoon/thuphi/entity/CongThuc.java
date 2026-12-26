package vn.edu.hust.bluemoon.thuphi.entity;

import java.math.BigDecimal;

/** Công thức tính số phải thu của một hộ (mẫu Strategy): mỗi {@link CachTinh} mang một công thức, nơi lập kỳ không cần biết là cách nào. */
@FunctionalInterface
public interface CongThuc {

    /** Trả về null khi chưa đủ dữ liệu để tính, ví dụ căn hộ chưa có diện tích. */
    BigDecimal tinh(BigDecimal donGia, BigDecimal dienTich);
}
