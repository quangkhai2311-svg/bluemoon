package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManager;
import org.hibernate.Hibernate;
import org.hibernate.Interceptor;
import org.hibernate.LockMode;
import org.hibernate.Session;
import org.hibernate.type.Type;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Chặn hai kiểu khóa mà CSDL tự lấy sau lưng {@link DbGateway#lay}:
 * - Sửa dòng chưa khóa. Hibernate tự lưu mọi entity bị sửa lúc commit, kể cả entity chỉ lấy ra để đọc. Lần lưu đó không
 *   qua kiểm tra quyền ghi và có thể đè dữ liệu người khác vừa ghi.
 * - Trỏ tới dòng chưa khóa. Khi INSERT hoặc đổi khóa ngoại, MySQL tự khóa đọc dòng được trỏ tới. Ví dụ ghi tạm trú chỉ
 *   giữ nhân khẩu, lúc INSERT mới xin hộ, trong khi tách hộ giữ hộ rồi xin nhân khẩu: hai bên chờ nhau.
 */
@Configuration
class ChanSuaChuaKhoa {

    @Bean
    HibernatePropertiesCustomizer chanDongChuaKhoa(ObjectProvider<EntityManager> em) {
        return thuocTinh -> thuocTinh.put("hibernate.session_factory.interceptor", new Interceptor() {
            @Override
            public boolean onLoad(Object dongDuLieu, Object id, Object[] giaTri, String[] ten, Type[] kieu) {
                KiemTraCuoi cuoi = KiemTraCuoi.hienTai();
                if (cuoi != null && dongDuLieu instanceof ThucThe t && id instanceof Long so) cuoi.daNap(t, so, giaTri, ten);
                return false;
            }

            @Override
            public boolean onPersist(Object dongDuLieu, Object id, Object[] giaTri, String[] ten, Type[] kieu) {
                for (Object o : giaTri) kiemTraThamChieu(dongDuLieu, o);
                return false;
            }

            @Override
            public boolean onFlushDirty(Object dongDuLieu, Object id, Object[] moi, Object[] cu, String[] ten, Type[] kieu) {
                if (!dangGiu(dongDuLieu, LockMode.PESSIMISTIC_WRITE)) {
                    throw new IllegalStateException("Sửa " + dongDuLieu.getClass().getSimpleName() + " " + id
                            + " khi chưa khóa, hãy lấy dòng này bằng db.lay(canSua(...))");
                }
                for (int i = 0; i < moi.length; i++) {
                    if (cu == null || moi[i] != cu[i]) kiemTraThamChieu(dongDuLieu, moi[i]);
                }
                return false;
            }

            private void kiemTraThamChieu(Object dongDuLieu, Object toi) {
                if (!(toi instanceof ThucThe cha) || !ThuTuKhoa.dangTrongThaoTac()) return;
                Class<? extends ThucThe> loai = Hibernate.getClassLazy(cha).asSubclass(ThucThe.class);
                Object id = em.getObject().getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(cha);
                if (ThuTuKhoa.dangGiu(BangEntity.tenBang(loai), id) || dangGiu(cha, LockMode.PESSIMISTIC_READ)) return;
                throw new IllegalStateException(dongDuLieu.getClass().getSimpleName() + " trỏ tới " + loai.getSimpleName() + " " + id
                        + " chưa khóa, hãy thêm canDua(" + loai.getSimpleName() + ".class, ...) vào db.lay(...)");
            }

            private boolean dangGiu(Object dongDuLieu, LockMode can) {
                Session s = em.getObject().unwrap(Session.class);
                return s.contains(dongDuLieu) && KhoaDong.duKhoa(s.getCurrentLockMode(dongDuLieu), can);
            }
        });
    }
}
