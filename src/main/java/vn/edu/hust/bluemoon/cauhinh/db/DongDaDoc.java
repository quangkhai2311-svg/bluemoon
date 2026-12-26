package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import jakarta.persistence.LockModeType;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.hibernate.Hibernate;
import org.hibernate.LockMode;
import org.hibernate.Session;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.KhoaCung;
import vn.edu.hust.bluemoon.chung.ThucThe;

/** Những dòng một giao dịch đã nạp mà chưa giữ, và cách so chúng với CSDL hiện tại. Khi nào so là việc của {@link KiemTraCuoi}. */
final class DongDaDoc {

    private static final Map<Class<?>, List<String>> TRUONG = new ConcurrentHashMap<>();

    record DaNap(ThucThe dongDuLieu, Map<String, Object> giaTri, int sauLenhGhi, int thuTu) {}

    private final EntityManager em;
    private final ThuTuKhoa thuTu;
    private final CongDangGiu congDangGiu;
    private final Map<Class<? extends ThucThe>, TreeMap<Long, DaNap>> daNap = new HashMap<>();
    private final Map<Class<? extends ThucThe>, TreeMap<Long, DaNap>> xemTruocKhiGiu = new HashMap<>();
    private final Map<Class<? extends ThucThe>, TreeSet<Long>> coiNhuGiu = new HashMap<>();
    private int soDaNap;

    DongDaDoc(EntityManager em, ThuTuKhoa thuTu, CongDangGiu congDangGiu) {
        this.em = em;
        this.thuTu = thuTu;
        this.congDangGiu = congDangGiu;
    }

    /** Mốc để {@link #vuaGiu} phân biệt dòng nạp trước và sau lúc này. */
    int mocHienTai() {
        return soDaNap;
    }

    boolean conCho() {
        return !xemTruocKhiGiu.isEmpty() || daNap.values().stream().anyMatch(m -> !m.isEmpty());
    }

    /** Hibernate vừa nạp một dòng. Giữ lại giá trị lúc nạp để so, vì bảng không phải lúc nào cũng có cột phiên bản. */
    void them(ThucThe dongDuLieu, Long id, Object[] giaTri, String[] ten, int soLenhGhi) {
        Class<? extends ThucThe> loai = Hibernate.getClass(dongDuLieu).asSubclass(ThucThe.class);
        if (ThuTuKhoa.dangGiu(BangEntity.tenBang(loai), id)) return;
        List<String> truong = truongCua(loai);
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < ten.length; i++) if (truong.contains(ten[i])) m.put(ten[i], giaTriTruong(giaTri[i]));
        daNap.computeIfAbsent(loai, k -> new TreeMap<>()).putIfAbsent(id, new DaNap(dongDuLieu, m, soLenhGhi, soDaNap++));
    }

    /**
     * Dòng cha được bảo vệ bằng {@link KhoaCung} thì cũng như đang giữ: người muốn đổi nó phải khóa dòng con đang giữ.
     */
    void coiNhuGiu(Class<? extends ThucThe> loai, Long id) {
        coiNhuGiu.computeIfAbsent(loai, k -> new TreeSet<>()).add(id);
    }

    /**
     * Vừa khóa thêm một số dòng và chưa ai kịp sửa chúng. Dòng nào thao tác đã xem từ trước mốc thì phải còn y như lúc xem,
     * nếu không nó sẽ quyết định dựa trên hai giá trị khác nhau của cùng một dòng. Đợi tới {@link KiemTraCuoi#xacNhan} mới so, để nếu dữ liệu
     * mới đã phạm luật thì người dùng nhận đúng câu báo của luật.
     */
    void vuaGiu(int moc, boolean daXacNhan) {
        daNap.forEach((loai, m) -> {
            TreeMap<Long, DaNap> daXem = new TreeMap<>();
            m.entrySet().removeIf(d -> {
                if (!dangGiu(loai, d.getKey(), d.getValue().dongDuLieu())) return false;
                if (d.getValue().thuTu() < moc) daXem.put(d.getKey(), d.getValue());
                return true;
            });
            if (daXem.isEmpty()) return;
            if (daXacNhan) soVoiHienTai(loai, daXem);
            else xemTruocKhiGiu.computeIfAbsent(loai, k -> new TreeMap<>()).putAll(daXem);
        });
    }

    private boolean dangGiu(Class<? extends ThucThe> loai, Long id, Object dongDuLieu) {
        if (ThuTuKhoa.dangGiu(BangEntity.tenBang(loai), id) || coiNhuGiu.getOrDefault(loai, new TreeSet<>()).contains(id)) return true;
        Session s = em.unwrap(Session.class);
        return s.contains(dongDuLieu) && KhoaDong.duKhoa(s.getCurrentLockMode(dongDuLieu), LockMode.PESSIMISTIC_READ);
    }

    /** So những dòng đã xem trước khi được giữ. */
    void soDongXemTruocKhiGiu() {
        xemTruocKhiGiu.forEach(this::soVoiHienTai);
    }

    void quenDongXemTruocKhiGiu() {
        xemTruocKhiGiu.clear();
    }

    /**
     * So và khóa đọc từng dòng đã đọc mà chưa giữ. Bảng có quá nhiều dòng, hoặc đã giữ riêng cổng, thì trả về để nơi gọi
     * giữ cổng rồi mới {@link #soVoiHienTai}.
     */
    Map<Class<? extends ThucThe>, TreeMap<Long, DaNap>> kiem(boolean daXacNhan, int soLenhGhi) {
        vuaGiu(0, daXacNhan); // còn sót thì là dòng nạp khi đã giữ, không cần so
        var dongCanXet = new TreeMap<Class<? extends ThucThe>, TreeMap<Long, DaNap>>(thuTu);
        daNap.forEach((loai, m) -> {
            if (daXacNhan) m.values().removeIf(d -> d.sauLenhGhi() == soLenhGhi);
            if (!m.isEmpty()) dongCanXet.put(loai, new TreeMap<>(m));
        });
        daNap.clear();
        if (ThuTuKhoa.kinhNghiem() != null) ThuTuKhoa.kinhNghiem().docKhongGiu(dongCanXet.keySet());
        Map<Class<? extends ThucThe>, TreeMap<Long, DaNap>> theoCong = new LinkedHashMap<>();
        dongCanXet.forEach((loai, m) -> {
            if (m.size() > KiemTraCuoi.SO_DONG_TOI_DA || congDangGiu.giuRieng(BangEntity.tenBang(loai))) theoCong.put(loai, m);
            else soVoiHienTai(loai, m, true);
        });
        return theoCong;
    }

    void soVoiHienTai(Class<? extends ThucThe> loai, TreeMap<Long, DaNap> cu) {
        soVoiHienTai(loai, cu, false);
    }

    /** @param khoa khóa đọc các dòng ngay trong câu đọc lại, để từ đó tới lúc commit không ai đổi chúng được nữa */
    private void soVoiHienTai(Class<? extends ThucThe> loai, TreeMap<Long, DaNap> cu, boolean khoa) {
        List<String> truong = truongCua(loai);
        var kieu = em.getMetamodel().entity(loai);
        // Viết ".id" thì Hibernate lấy thẳng cột khóa ngoại; viết trống thì nó nối bảng và làm mất dòng có quan hệ null.
        String cot = truong.stream().map(t -> ", d." + t + (kieu.getSingularAttribute(t).isAssociation() ? ".id" : "")).collect(Collectors.joining());
        List<Long> ids = List.copyOf(cu.keySet());
        for (int i = 0; i < ids.size(); i += KiemTraCuoi.SO_DONG_TOI_DA) {
            List<Long> motLo = ids.subList(i, Math.min(ids.size(), i + KiemTraCuoi.SO_DONG_TOI_DA));
            Map<Long, Object[]> moi = em.createQuery("select d.id" + cot + " from " + loai.getSimpleName() + " d where d.id in :ids order by d.id", Object[].class)
                    .setLockMode(khoa ? LockModeType.PESSIMISTIC_READ : LockModeType.NONE).setParameter("ids", motLo).setFlushMode(FlushModeType.COMMIT).getResultStream()
                    .collect(Collectors.toMap(d -> (Long) d[0], d -> d));
            for (Long id : motLo) {
                Object[] d = moi.get(id);
                if (d == null) throw biDoi(loai, id, "đã bị xóa");
                for (int j = 0; j < truong.size(); j++) {
                    if (!Objects.equals(giaTriTruong(d[j + 1]), cu.get(id).giaTri().get(truong.get(j)))) throw biDoi(loai, id, truong.get(j) + " vừa bị đổi");
                }
            }
        }
    }

    private static XungDotException biDoi(Class<? extends ThucThe> loai, Long id, String moTa) {
        return new XungDotException(loai.getSimpleName() + " " + id + " " + moTa, List.of(BangEntity.tenBang(loai)));
    }

    /** Quan hệ chỉ so ID: Hibernate có lúc đưa entity, có lúc đưa thẳng ID. */
    private Object giaTriTruong(Object o) {
        return o instanceof ThucThe ? em.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(o) : o;
    }

    /** Trường thường lấy nguyên giá trị, quan hệ chỉ lấy ID của dòng được trỏ tới, khỏi phải nối bảng. */
    private List<String> truongCua(Class<? extends ThucThe> loai) {
        return TRUONG.computeIfAbsent(loai, k -> em.getMetamodel().entity(loai).getSingularAttributes().stream()
                .filter(a -> !a.isId()).map(a -> a.getName()).sorted().toList());
    }
}
