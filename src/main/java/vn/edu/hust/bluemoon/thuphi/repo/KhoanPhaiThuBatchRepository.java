package vn.edu.hust.bluemoon.thuphi.repo;

import vn.edu.hust.bluemoon.cauhinh.db.TraLoi;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.*;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.hust.bluemoon.cauhinh.db.BangJdbc;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu.KetQuaTinh;

/**
 * Thao tác ghi lô tốc độ cao và quản lý Persistence Context cho bảng {@code khoan_phai_thu},
 * tách khỏi {@code KyThuService} để tầng Service chỉ chứa logic nghiệp vụ thuần túy.
 */
@Repository
@BangJdbc(KhoanPhaiThu.class)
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

    /** Đồng bộ các dòng cũ trước INSERT JDBC. Kỳ chỉ cần khóa chính, kể cả sau clear(). */
    @TraLoi(ThemLoKhoan.class)
    public int ghiLo(List<KetQuaTinh> moi) {
        entityManager.flush();
        if (!moi.isEmpty()) {
            List<Object[]> cacDongMoi = moi.stream().map(p -> new Object[]{
                    p.kyId(), p.hoId(), p.dienTich(), p.soPhaiThu(), p.trangThai().name(), p.lyDoChuaLap()
            }).toList();
            jdbc.batchUpdate(SQL_THEM_LO, cacDongMoi);
        }
        entityManager.clear();
        return moi.size();
    }
}
