package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.metamodel.Attribute.PersistentAttributeType;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.SingularAttribute;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.KhoaCung;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Thứ tự khóa, tính một lần lúc khởi động từ quan hệ giữa các Entity: bảng cha bậc thấp, bảng con bậc cao hơn.
 * Mọi thao tác khóa từ bậc thấp lên cao thì không thể chờ vòng giữa hai bậc.
 * - Chỉ quan hệ bắt buộc ({@code optional = false}) mới tính là cha con. Quan hệ tùy chọn như chủ hộ của hộ trỏ ngược
 *   xuống bảng con nên bỏ qua.
 * - Không kiểm tra được: hai bảng khác nhau cùng bậc, và nhiều dòng trong một bảng (service khóa theo ID tăng dần).
 */
@Component
public class ThuTuKhoa {

    private static final Logger log = LoggerFactory.getLogger(ThuTuKhoa.class);
    private static final ThreadLocal<ThaoTac> DANG_CHAY = new ThreadLocal<>();

    private final Map<String, Integer> bac = new HashMap<>();
    private final Map<Class<?>, List<Cha>> khoaCung = new HashMap<>();
    private final boolean nghiemNgat;

    /** Dòng cha phải lo cùng khi khóa dòng con. */
    record Cha(Class<? extends ThucThe> loai, Field truong, boolean ghi) {
        Object cua(Object dongCon) {
            try {
                return truong.get(dongCon);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    public ThuTuKhoa(EntityManagerFactory emf, @Value("${bluemoon.khoa.nghiem-ngat:false}") boolean nghiemNgat) {
        this.nghiemNgat = nghiemNgat;
        Map<Class<?>, Set<Class<?>>> cha = new HashMap<>();
        for (EntityType<?> e : emf.getMetamodel().getEntities()) {
            Set<Class<?>> cuaBang = cha.computeIfAbsent(e.getJavaType(), k -> new LinkedHashSet<>());
            for (SingularAttribute<?, ?> a : e.getSingularAttributes()) {
                if (a.getPersistentAttributeType() != PersistentAttributeType.MANY_TO_ONE) continue;
                if (!a.isOptional()) cuaBang.add(a.getJavaType());
                if (a.getJavaMember() instanceof Field f && f.isAnnotationPresent(KhoaCung.class)) {
                    khoaCung.computeIfAbsent(e.getJavaType(), k -> new ArrayList<>()).add(docKhoaCung(f));
                }
            }
        }
        for (Class<?> loai : cha.keySet()) tinhBac(loai, cha, new LinkedHashSet<>());
        log.info("Thứ tự khóa theo quan hệ giữa các bảng: {}", bac);
    }

    static Cha docKhoaCung(Field f) {
        JoinColumn cot = f.getAnnotation(JoinColumn.class);
        if (cot == null || cot.updatable()) {
            throw new IllegalStateException("@KhoaCung cần @JoinColumn(updatable = false): " + f);
        }
        f.setAccessible(true);
        return new Cha(f.getType().asSubclass(ThucThe.class), f, f.getAnnotation(KhoaCung.class).ghi());
    }

    private int tinhBac(Class<?> loai, Map<Class<?>, Set<Class<?>>> cha, Set<Class<?>> dangXet) {
        String bang = BangEntity.tenBang(loai.asSubclass(ThucThe.class));
        Integer daCo = bac.get(bang);
        if (daCo != null) return daCo;
        if (!dangXet.add(loai)) {
            throw new IllegalStateException("Quan hệ bắt buộc bị vòng, không xếp được thứ tự khóa: " + dangXet);
        }
        int cao = 0;
        for (Class<?> c : cha.getOrDefault(loai, Set.of())) cao = Math.max(cao, tinhBac(c, cha, dangXet) + 1);
        dangXet.remove(loai);
        bac.put(bang, cao);
        return cao;
    }

    public int bac(Class<? extends ThucThe> loai) {
        return bac.get(BangEntity.tenBang(loai));
    }

    List<Cha> khoaCung(Class<?> loai) {
        return khoaCung.getOrDefault(loai, List.of());
    }

    /** Các khóa đã lấy trong một thao tác nghiệp vụ, tính từ hàm service ngoài cùng. */
    static final class ThaoTac implements AutoCloseable {
        private final Set<String> bang = new HashSet<>();
        private final Set<String> dongChiDoc = new HashSet<>();
        private int bacCaoNhat = -1;
        private String bangCaoNhat;

        @Override
        public void close() {
            DANG_CHAY.remove();
        }
    }

    /** Trả null khi đang ở trong một thao tác khác: khóa của hàm trong tính chung cho hàm ngoài. */
    static ThaoTac batDau() {
        if (DANG_CHAY.get() != null) return null;
        ThaoTac moi = new ThaoTac();
        DANG_CHAY.set(moi);
        return moi;
    }

    /** Gọi trước khi khóa. Bảng đã khóa trong thao tác này thì không xét lại. */
    void sapKhoa(String bang) {
        ThaoTac t = DANG_CHAY.get();
        if (t == null || !t.bang.add(bang)) return;
        int b = bac.getOrDefault(bang, 0);
        if (b < t.bacCaoNhat) {
            baoLoi("Khóa '" + bang + "' sau '" + t.bangCaoNhat + "' là ngược thứ tự cha trước, con sau");
        } else {
            t.bacCaoNhat = b;
            t.bangCaoNhat = bang;
        }
    }

    /** Hai người cùng giữ khóa đọc rồi cùng xin khóa ghi thì chờ nhau mãi, nên phải xin khóa ghi ngay từ đầu. */
    void sapKhoaDong(String bang, Object id, boolean ghi) {
        sapKhoa(bang);
        ThaoTac t = DANG_CHAY.get();
        if (t == null) return;
        String dong = bang + "#" + id;
        if (!ghi) {
            t.dongChiDoc.add(dong);
        } else if (t.dongChiDoc.contains(dong)) {
            baoLoi("Nâng khóa đọc lên khóa ghi trên '" + bang + "', hãy khóa ghi ngay từ đầu");
        }
    }

    /** Khi chạy thật chỉ ghi log: deadlock hiếm và tự chạy lại được, không đáng để chặn người dùng. Test thì báo lỗi. */
    private void baoLoi(String loi) {
        if (nghiemNgat) throw new IllegalStateException(loi);
        log.error("{}", loi, new IllegalStateException(loi));
    }
}
