package vn.edu.hust.bluemoon.taikhoan.repo;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Ghi nối tiếp (append-only INSERT) cho bảng {@code nhat_ky_kiem_toan}, tách SQL khỏi tầng Service. */
@Repository
public class NhatKyKiemToanBatchRepository {

    private static final String SQL_THEM = """
            insert into nhat_ky_kiem_toan (thoi_diem, nguoi_thuc_hien, hanh_dong, doi_tuong, chi_tiet)
            values (?, ?, ?, ?, ?)
            """;

    private final JdbcTemplate jdbc;

    public NhatKyKiemToanBatchRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void them(LocalDateTime thoiDiem, String nguoiThucHien, String hanhDong, String doiTuong, String chiTiet) {
        jdbc.update(SQL_THEM, Timestamp.valueOf(thoiDiem), nguoiThucHien, hanhDong, doiTuong, chiTiet);
    }
}
