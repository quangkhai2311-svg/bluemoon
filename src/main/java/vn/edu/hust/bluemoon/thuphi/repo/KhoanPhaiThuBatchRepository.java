package vn.edu.hust.bluemoon.thuphi.repo;

import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;

/**
 * Thao tác ghi lô tốc độ cao và quản lý Persistence Context cho bảng {@code khoan_phai_thu},
 * tách khỏi {@code KyThuService} để tầng Service chỉ chứa logic nghiệp vụ thuần túy.
 */
@Repository
public class KhoanPhaiThuBatchRepository {

    private static final String SQL_THEM_LO = """
            insert into khoan_phai_thu
                (ky_thu_id, ho_id, dien_tich, so_phai_thu, so_da_thu, trang_thai, ly_do)
            values (?, ?, ?, ?, 0, ?, ?)
            """;

    private final JdbcTemplate jdbc;
    private final EntityManager entityManager;

    public KhoanPhaiThuBatchRepository(JdbcTemplate jdbc, EntityManager entityManager) {
        this.jdbc = jdbc;
        this.entityManager = entityManager;
    }

    public KyThu thamChieuKyThu(Long kyThuId) {
        return entityManager.getReference(KyThu.class, kyThuId);
    }

    public void themLo(List<Object[]> dsDong) {
        if (!dsDong.isEmpty()) {
            jdbc.batchUpdate(SQL_THEM_LO, dsDong);
        }
    }

    public void donBoNhoPhien() {
        entityManager.clear();
    }
}
