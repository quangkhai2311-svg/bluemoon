package vn.edu.hust.bluemoon.taikhoan;

/** Quyền chi tiết; URL nào cần quyền nào được khai báo ở SecurityConfig. */
public enum Quyen {
    XEM_CU_DAN, SUA_CU_DAN, QUAN_TRI_TAI_KHOAN,
    /** Xem khoản thu, kỳ thu, số phải thu, lịch sử nộp tiền. */
    XEM_THU_PHI,
    /** Tạo khoản thu, mở đợt đóng góp, lập kỳ thu (US-008, US-009). */
    QUAN_LY_KHOAN_THU,
    /** Ghi lần hộ nộp tiền (US-010, US-011). */
    GHI_NOP_TIEN
}
