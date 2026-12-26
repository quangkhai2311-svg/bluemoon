package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

/** Mọi câu hỏi đều đi qua đây, để {@link KiemTraCuoi} biết thao tác ghi đã dựa vào những gì. */
@Component
class ChayCauHoi {

    private final EntityManager entityManager;
    private final ThuTuKhoa thuTuKhoa;

    ChayCauHoi(EntityManager entityManager, ThuTuKhoa thuTuKhoa) {
        this.entityManager = entityManager;
        this.thuTuKhoa = thuTuKhoa;
    }

    Object chay(DanhBaTruyVan.CachTraLoi c, CauHoi<?> cauHoi) {
        KiemTraCuoi cuoi = KiemTraCuoi.cuaGiaoDich(entityManager, thuTuKhoa);
        if (cuoi == null) return c.chay(cauHoi);
        String phamVi = PhamViDb.ten(c.bang(), HanhDongDb.R);
        @SuppressWarnings("unchecked")
        CauHoi<Object> hoi = (CauHoi<Object>) cauHoi;
        return cuoi.hoi(hoi, () -> PhamViDb.trong(phamVi, () -> c.chay(cauHoi)));
    }
}
