package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.LockModeType;
import java.sql.Connection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.hibernate.Hibernate;
import org.hibernate.LockMode;
import org.hibernate.Session;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.chung.ThucThe;

/** Khóa và đọc lại dòng trong CSDL. Khóa dòng nào, theo thứ tự nào là việc của {@link LayDong}. */
@Component
class KhoaDong {

    private static final Map<String, Object> TUY_CHON_KHOA = Map.of("jakarta.persistence.lock.timeout", 3000);
    static final int CO_LO_KHOA = 500;

    private final EntityManager entityManager;

    KhoaDong(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /** Kiểm tra connection thực, kể cả khi tham gia giao dịch ngoài dùng isolation mặc định. */
    boolean dungSnapshotGiaoDich() {
        int isolation = entityManager.unwrap(Session.class)
                .doReturningWork(Connection::getTransactionIsolation);
        return isolation >= Connection.TRANSACTION_REPEATABLE_READ;
    }

    /** Khóa theo khóa chính, ID tăng dần. Tên bảng lấy từ khai báo Entity, không phải dữ liệu người dùng. */
    void khoaCaNhom(String bang, List<Long> ids) {
        for (int i = 0; i < ids.size(); i += CO_LO_KHOA) {
            entityManager.createNativeQuery("select id from " + bang + " where id in (:ids) order by id for update")
                    .setParameter("ids", ids.subList(i, Math.min(ids.size(), i + CO_LO_KHOA))).getResultList();
        }
    }

    Long idCua(Object dongDuLieu) {
        return (Long) entityManager.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(dongDuLieu);
    }

    /** Lấy trạng thái mới nhất đã commit mà không khóa. Dòng đang giữ khóa thì đã mới và có thể đang sửa dở. */
    void docLai(Class<? extends ThucThe> loai, Object dongDuLieu) {
        boolean daNap = entityManager.getEntityManagerFactory().getPersistenceUnitUtil().isLoaded(dongDuLieu);
        Object hienTai = entityManager.find(loai, idCua(dongDuLieu));
        if (daNap && !dangGiuKhoa(hienTai, LockMode.PESSIMISTIC_READ)) {
            entityManager.flush();
            entityManager.refresh(hienTai);
        }
        KiemTraCuoi cuoi = KiemTraCuoi.hienTai();
        if (cuoi != null) cuoi.coiNhuGiu(loai, idCua(dongDuLieu));
    }

    /**
     * Dòng chưa nạp thì đọc và khóa trong một câu lệnh, luôn thấy bản mới nhất; người khác vừa xóa thì là không có.
     * Dòng đã nạp thì khóa rồi đọc lại, vì find() khi đó chỉ nâng khóa mà giữ nguyên dữ liệu cũ.
     * PESSIMISTIC_READ cho nhiều người cùng giữ; H2 không có loại này nên dùng khóa ghi.
     * Chỉ dùng JPA và API công khai của Hibernate: không dùng gói spi/internal, KienTrucTest chặn.
     */
    @SuppressWarnings("unchecked")
    <T extends ThucThe> Optional<T> timVaKhoa(Class<T> type, Object id, LockModeType kieu) {
        T dongDuLieu = entityManager.getReference(type, id);
        if (!entityManager.getEntityManagerFactory().getPersistenceUnitUtil().isLoaded(dongDuLieu)) {
            return Optional.ofNullable((T) Hibernate.unproxy(entityManager.find(type, id, kieu, TUY_CHON_KHOA)));
        }
        if (dangGiuKhoa(dongDuLieu, kieu == LockModeType.PESSIMISTIC_WRITE ? LockMode.PESSIMISTIC_WRITE : LockMode.PESSIMISTIC_READ)) {
            return Optional.of((T) Hibernate.unproxy(dongDuLieu));
        }
        // refresh bỏ thay đổi đang chờ, nên đẩy xuống trước. ChanSuaChuaKhoa từ chối nếu có dòng bị sửa khi chưa khóa.
        entityManager.flush();
        try {
            entityManager.refresh(dongDuLieu, kieu, TUY_CHON_KHOA);
        } catch (EntityNotFoundException e) {
            // JPA đã đánh dấu giao dịch phải rollback, nên phải báo lỗi chứ không coi như rỗng để làm tiếp.
            throw DaLay.khongTimThay(type);
        }
        return Optional.of((T) Hibernate.unproxy(dongDuLieu));
    }

    /** WRITE: giao dịch này đã INSERT/UPDATE dòng, CSDL đã giữ khóa ghi. */
    private boolean dangGiuKhoa(Object dongDuLieu, LockMode can) {
        return duKhoa(entityManager.unwrap(Session.class).getCurrentLockMode(dongDuLieu), can);
    }

    static boolean duKhoa(LockMode khoa, LockMode can) {
        return khoa == LockMode.WRITE || !khoa.lessThan(can);
    }
}
