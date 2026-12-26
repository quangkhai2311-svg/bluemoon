package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.metamodel.Attribute.PersistentAttributeType;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.SingularAttribute;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.KhoaCung;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Một thứ tự khóa duy nhất cho mọi bảng, tính một lần lúc khởi động từ quan hệ giữa các Entity: cha trước, con sau.
 * Mọi thao tác xin khóa theo cùng thứ tự (bảng, rồi ID) thì không thể chờ vòng, tức là không deadlock với nhau.
 * - Chỉ quan hệ bắt buộc ({@code optional = false}) mới tính là cha con. Quan hệ tùy chọn như chủ hộ của hộ trỏ ngược
 *   xuống bảng con nên bỏ qua.
 * - Hai bảng cùng bậc xếp theo tên, từ Z về A. Chiều nào cũng đúng miễn là cố định; chọn chiều này vì lập kỳ thu
 *   khóa {@code ky_thu} rồi mới duyệt từng lô {@code ho}.
 * - Mỗi thao tác chỉ xin mỗi bảng một lần. Sai thì ném lỗi ngay, dù lúc đó chỉ có một người dùng.
 */
@Component
public class ThuTuKhoa implements Comparator<Class<? extends ThucThe>> {

    private static final Logger log = LoggerFactory.getLogger(ThuTuKhoa.class);
    private static final ThreadLocal<ThaoTac> DANG_CHAY = new ThreadLocal<>();

    private final Map<String, Integer> bacTheoBang = new HashMap<>();
    private final Map<Class<?>, List<Cha>> khoaCung = new HashMap<>();
    private final Map<String, Integer> viTri = new HashMap<>();
    private final Map<Class<?>, List<Cha>> moiCha = new HashMap<>();
    private final Map<Class<?>, List<Cha>> chaDungTruoc = new ConcurrentHashMap<>();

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

    public ThuTuKhoa(EntityManagerFactory emf) {
        Map<Class<?>, Set<Class<?>>> cha = new HashMap<>();
        for (EntityType<?> e : emf.getMetamodel().getEntities()) {
            Set<Class<?>> cuaBang = cha.computeIfAbsent(e.getJavaType(), k -> new LinkedHashSet<>());
            for (SingularAttribute<?, ?> a : e.getSingularAttributes()) {
                if (a.getPersistentAttributeType() != PersistentAttributeType.MANY_TO_ONE) continue;
                if (!a.isOptional()) cuaBang.add(a.getJavaType());
                if (a.getJavaMember() instanceof Field f) {
                    f.setAccessible(true);
                    moiCha.computeIfAbsent(e.getJavaType(), k -> new ArrayList<>()).add(new Cha(a.getJavaType().asSubclass(ThucThe.class), f, false));
                }
                if (a.getJavaMember() instanceof Field f && f.isAnnotationPresent(KhoaCung.class)) {
                    khoaCung.computeIfAbsent(e.getJavaType(), k -> new ArrayList<>()).add(docKhoaCung(f));
                }
            }
        }
        for (Class<?> loai : cha.keySet()) tinhBac(loai, cha, new LinkedHashSet<>());
        List<String> thuTu = bacTheoBang.keySet().stream()
                .sorted(Comparator.<String>comparingInt(bacTheoBang::get).thenComparing(Comparator.reverseOrder())).toList();
        for (String bang : thuTu) viTri.put(bang, viTri.size());
        log.info("Thứ tự khóa: {}", thuTu);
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
        Integer daCo = bacTheoBang.get(bang);
        if (daCo != null) return daCo;
        if (!dangXet.add(loai)) {
            throw new IllegalStateException("Quan hệ bắt buộc bị vòng, không xếp được thứ tự khóa: " + dangXet);
        }
        int bacCaoNhat = 0;
        for (Class<?> c : cha.getOrDefault(loai, Set.of())) bacCaoNhat = Math.max(bacCaoNhat, tinhBac(c, cha, dangXet) + 1);
        dangXet.remove(loai);
        bacTheoBang.put(bang, bacCaoNhat);
        return bacCaoNhat;
    }

    public int bacCuaBang(Class<? extends ThucThe> loai) {
        return bacTheoBang.get(BangEntity.tenBang(loai));
    }

    @Override
    public int compare(Class<? extends ThucThe> a, Class<? extends ThucThe> b) {
        return Integer.compare(viTri(BangEntity.tenBang(a)), viTri(BangEntity.tenBang(b)));
    }

    private int viTri(String bang) {
        Integer v = viTri.get(bang);
        if (v == null) throw new IllegalStateException("Bảng '" + bang + "' không có trong thứ tự khóa");
        return v;
    }

    boolean coBang(String ten) {
        return viTri.containsKey(ten);
    }

    static boolean chuaKhoaGi() {
        ThaoTac t = DANG_CHAY.get();
        return t != null && t.bang.isEmpty();
    }

    /** Null khi không ở trong hàm service có khai bảng ghi. */
    static KinhNghiem kinhNghiem() {
        ThaoTac t = DANG_CHAY.get();
        return t == null ? null : t.kinhNghiem;
    }

    /** Quan hệ trỏ tới bảng đứng trước trong thứ tự khóa. */
    List<Cha> chaDungTruoc(Class<? extends ThucThe> loai) {
        return chaDungTruoc.computeIfAbsent(loai, k -> moiCha.getOrDefault(loai, List.of()).stream()
                .filter(c -> c.loai() != loai && compare(c.loai(), loai) < 0).toList());
    }

    /** Các bảng mà thao tác đang chạy khai là sẽ ghi. */
    static List<String> bangSeGhi() {
        ThaoTac t = DANG_CHAY.get();
        return t == null ? List.of() : t.bangSeGhi;
    }

    /** Các bảng đã làm những lần chạy trước của chính thao tác này phải bỏ dở. */
    static Set<String> bangTungXungDot() {
        ThaoTac t = DANG_CHAY.get();
        return t == null ? Set.of() : t.bangTungXungDot;
    }

    List<Cha> khoaCung(Class<?> loai) {
        return khoaCung.getOrDefault(loai, List.of());
    }

    /** Các khóa đã lấy trong một thao tác nghiệp vụ, tính từ hàm service ngoài cùng. */
    static final class ThaoTac implements AutoCloseable {
        private final Set<String> bang = new HashSet<>();
        // Lưu ID theo từng bảng, tránh tạo chuỗi "bảng#id" cho từng dòng.
        private final Map<String, Map<Long, Boolean>> dongDangGiu = new HashMap<>();
        private int soDongDaKhoa;
        private String bangCuoi;
        private boolean khoaBoSung;
        private List<String> bangSeGhi = List.of();
        private KinhNghiem kinhNghiem;
        private Set<String> bangTungXungDot = Set.of();

        void tungXungDot(Set<String> bang) {
            bangTungXungDot = bang;
        }

        void theo(List<String> bangSeGhi, KinhNghiem kinhNghiem) {
            this.bangSeGhi = bangSeGhi;
            this.kinhNghiem = kinhNghiem;
        }

        /** Lần chạy này vừa hỏng vì giẫm lên người khác. */
        void ghiNhanHong() {
            if (kinhNghiem != null) kinhNghiem.ghiNhanHong();
        }

        void batKhoaBoSung() {
            khoaBoSung = true;
        }

        int soDongDaKhoa() {
            return soDongDaKhoa;
        }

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

    static boolean khoaBoSung() {
        ThaoTac t = DANG_CHAY.get();
        return t != null && t.khoaBoSung;
    }

    static boolean dangTrongThaoTac() {
        return DANG_CHAY.get() != null;
    }

    /** Đang giữ khóa dòng này, đọc hay ghi, kể cả khi Hibernate đã quên nó sau clear(). */
    static boolean dangGiu(String tenBang, Object id) {
        ThaoTac t = DANG_CHAY.get();
        if (t == null || !(id instanceof Long)) return false;
        var nhom = t.dongDangGiu.get(tenBang);
        return nhom != null && nhom.containsKey(id);
    }

    /**
     * Gọi trước khi khóa các dòng của một bảng; giá trị true là khóa ghi. Xin lại dòng đang giữ đủ mức thì bỏ qua.
     * Xin thêm dòng khác của bảng đã khóa, hoặc nâng khóa đọc lên khóa ghi, luôn bị từ chối: hai người cùng làm vậy có
     * thể chờ nhau mãi.
     */
    void xinKhoa(String tenBang, Map<Long, Boolean> mucKhoaTheoId) {
        ThaoTac t = DANG_CHAY.get();
        if (t == null) throw new IllegalStateException("db.lay(...) phải nằm trong hàm service có @YeuCauQuyen(ghi = ...)");
        var daGiu = t.dongDangGiu.get(tenBang);
        boolean dangGiuDu = daGiu != null && !mucKhoaTheoId.isEmpty() && mucKhoaTheoId.entrySet().stream().allMatch(d -> {
            Boolean dangGiu = daGiu.get(d.getKey());
            return dangGiu != null && (dangGiu || !d.getValue());
        });
        if (dangGiuDu) return;
        if (t.bang.contains(tenBang)) {
            throw new IllegalStateException("Thao tác này đã khóa bảng '" + tenBang
                    + "' rồi, hãy gộp mọi dòng cần dùng vào một lần db.lay(...)");
        }
        sapKhoa(tenBang);
        // Chụp bất biến để việc thay đổi map đầu vào không thể giả lập một khóa mới.
        t.dongDangGiu.put(tenBang, Map.copyOf(mucKhoaTheoId));
        t.soDongDaKhoa += mucKhoaTheoId.size();
    }

    /** Câu lệnh trong repository tự khóa cả nhóm dòng (duyệt lô, sửa hoặc xóa hàng loạt). Chỉ xét thứ tự giữa các bảng. */
    void sapKhoa(String tenBang) {
        ThaoTac t = DANG_CHAY.get();
        if (t == null || !t.bang.add(tenBang)) return;
        if (t.bangCuoi != null && viTri(tenBang) < viTri(t.bangCuoi)) {
            throw new IllegalStateException("Khóa '" + tenBang + "' sau '" + t.bangCuoi
                    + "' là ngược thứ tự, hãy gộp vào một lần db.lay(...)");
        }
        t.bangCuoi = tenBang;
    }
}
