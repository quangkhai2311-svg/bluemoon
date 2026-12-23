package vn.edu.hust.bluemoon.chung;

import java.sql.SQLException;

/** Nhận diện lỗi CSDL theo mã SQL gốc, vì JPA và JDBC bọc cùng một lỗi trong các lớp khác nhau. */
public final class LoiCsdl {

    private LoiCsdl() {
    }

    /** Vi phạm UNIQUE: H2 báo SQLState 23505, MySQL báo mã 1062. */
    public static boolean trungKhoa(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && ("23505".equals(sql.getSQLState()) || sql.getErrorCode() == 1062)) return true;
        }
        return false;
    }
}
