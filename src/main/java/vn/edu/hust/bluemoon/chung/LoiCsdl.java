package vn.edu.hust.bluemoon.chung;

import java.sql.SQLException;

import jakarta.persistence.EntityNotFoundException;

/** Nhận diện lỗi CSDL theo mã SQL gốc, vì JPA và JDBC bọc cùng một lỗi trong các lớp khác nhau. */
public final class LoiCsdl {

    /** Driver MySQL gắn cùng SQLState với deadlock. Không thử lại, nếu không người dùng phải chờ gấp ba. */
    private static final int MYSQL_HET_GIO_CHO_KHOA = 1205;

    private LoiCsdl() {
    }

    /** Vi phạm UNIQUE: H2 báo SQLState 23505, MySQL báo mã 1062. */
    public static boolean trungKhoa(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && ("23505".equals(sql.getSQLState()) || sql.getErrorCode() == 1062)) return true;
        }
        return false;
    }

    /**
     * CSDL đã hủy giao dịch vì deadlock, chạy lại được. H2 2.4.240 có lúc báo sai: hai luồng cùng thấy một vòng chờ và cùng đánh dấu
     * giao dịch bị hủy, luồng tới sau nhận "General error" (50000) về trạng thái ROLLING_BACK thay vì mã deadlock. Rollback xong thì dùng tiếp được.
     */
    public static boolean deadlock(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (!(t instanceof SQLException sql)) continue;
            if ("40001".equals(sql.getSQLState()) && sql.getErrorCode() != MYSQL_HET_GIO_CHO_KHOA) return true;
            if (sql.getErrorCode() == 50000 && String.valueOf(sql.getMessage()).contains("ROLLING_BACK")) return true;
        }
        return false;
    }

    /**
     * Đọc dòng con xong mới đọc dòng cha thì dòng cha đã bị người khác xóa. Khóa ngoại không cho con trỏ tới cha không có thật,
     * nên đây luôn là hai lần đọc ở hai thời điểm, và chạy lại là đúng.
     */
    public static boolean dongVuaBiXoa(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) if (t instanceof EntityNotFoundException) return true;
        return false;
    }

    public static boolean hetGioChoKhoa(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && (sql.getErrorCode() == MYSQL_HET_GIO_CHO_KHOA
                    || sql.getErrorCode() == 50200)) return true; // H2 LOCK_TIMEOUT
        }
        return false;
    }
}
