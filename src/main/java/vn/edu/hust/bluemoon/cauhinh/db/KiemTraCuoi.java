package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import jakarta.persistence.LockModeType;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.hibernate.Hibernate;
import org.hibernate.LockMode;
import org.hibernate.Session;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Slice;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.ReflectionUtils;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.CoId;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Mọi thứ một thao tác ghi đã đọc phải còn đúng tới lúc commit, dù nằm ở bảng nào và không ai phải khai báo.
 * <ul>
 *   <li>Đã đọc gì: {@link DbGateway} ghi lại từng câu hỏi, Hibernate báo từng dòng được nạp, {@link CongGhi.NgheSql} báo từng câu SQL.</li>
 *   <li>Ngay trước lệnh ghi đầu tiên ({@link #xacNhan}): khóa đọc những dòng đã đọc mà chưa giữ, giữ RIÊNG cổng của các bảng đã hỏi,
 *       rồi đọc và hỏi lại. Khác lần trước thì rollback. Lúc này thao tác chưa đổi gì nên khác là do người khác.</li>
 *   <li>Trước khi commit: giữ CHUNG cổng của các bảng đã ghi. Các bên chỉ ghi không cản nhau, nhưng không ai ghi được vào bảng
 *       mà người khác vừa hỏi xong và chưa commit.</li>
 * </ul>
 * Cổng lấy sau mọi khóa dòng của {@link DbGateway#lay} và chỉ giữ tới lúc commit.
 */
final class KiemTraCuoi implements TransactionSynchronization {

    private static final Object CHO_GIU = new Object();
    /** Quá số này thì giữ cổng của bảng, rẻ hơn khóa từng dòng. */
    static final int SO_DONG_TOI_DA = 500;
    /** Câu hỏi đọc những bảng nào, biết được từ lần hỏi đầu tiên. */
    private static final Map<Class<?>, Set<String>> BANG_CUA_CAU_HOI = new ConcurrentHashMap<>();
    private static final Map<Class<?>, List<String>> TRUONG = new ConcurrentHashMap<>();

    private record DaHoi(CauHoi<?> cauHoi, Object traLoi, Supplier<?> hoiLai) {}

    private record DaNap(ThucThe dong, Map<String, Object> giaTri, int sauLenhGhi, int thuTu) {}

    private record HoiSauGhi(Set<String> bang, int sauLenhGhi) {}

    private final EntityManager em;
    private final ThuTuKhoa thuTu;
    /** true là giữ riêng. */
    private final Map<String, Boolean> cong = new HashMap<>();
    private final List<DaHoi> daHoi = new ArrayList<>();
    private final List<HoiSauGhi> hoiSauGhi = new ArrayList<>();
    private final Set<String> bangDaHoi = new TreeSet<>();
    private final Map<Class<? extends ThucThe>, TreeMap<Long, DaNap>> daNap = new HashMap<>();
    private final Map<Class<? extends ThucThe>, TreeMap<Long, DaNap>> xemTruocKhiGiu = new HashMap<>();
    private final Map<Class<? extends ThucThe>, TreeSet<Long>> coiNhuGiu = new HashMap<>();
    private final Set<String> bangDaGhi = new TreeSet<>();
    private Set<String> dangNghe;
    private int soDaNap;
    private boolean trongLay;
    private boolean trongLenh;
    private boolean daXacNhan;
    private boolean dongCong;
    private int soLenhGhi;

    private KiemTraCuoi(EntityManager em, ThuTuKhoa thuTu) {
        this.em = em;
        this.thuTu = thuTu;
    }

    /** Null khi không ở trong giao dịch ghi. */
    static KiemTraCuoi cuaGiaoDich(EntityManager em, ThuTuKhoa thuTu) {
        if (!TransactionSynchronizationManager.isActualTransactionActive() || !TransactionSynchronizationManager.isSynchronizationActive()
                || TransactionSynchronizationManager.isCurrentTransactionReadOnly()) return null;
        KiemTraCuoi k = hienTai();
        if (k == null) {
            k = new KiemTraCuoi(em, thuTu);
            TransactionSynchronizationManager.bindResource(CHO_GIU, k);
            TransactionSynchronizationManager.registerSynchronization(k);
        }
        return k;
    }

    static KiemTraCuoi hienTai() {
        return (KiemTraCuoi) TransactionSynchronizationManager.getResource(CHO_GIU);
    }

    // ---- Ghi lại những gì đã đọc ----

    /** Hỏi và nhớ để hỏi lại. Đã qua {@link #xacNhan} thì giữ cổng rồi mới hỏi, câu trả lời đúng luôn tới lúc commit. */
    <T> T hoi(CauHoi<T> cauHoi, Supplier<T> chay) {
        truocKhiDoc();
        // Lần trước đã bị chen ngang ở những bảng này: giữ cổng rồi mới đọc, để lần này không ai ghi vào giữa lúc đọc và lúc ghi nữa.
        Class<?> loai = cauHoi.getClass();
        SeTroToi troToi = loai.isAnnotationPresent(SeTroToi.class) && !laH2() ? loai.getAnnotation(SeTroToi.class) : null; // H2 không khóa dòng cha khi chèn
        if (!trongLay && !daXacNhan) {
            Set<String> giuTruoc = new TreeSet<>(ThuTuKhoa.bangTungXungDot());
            if (troToi != null) giuTruoc.remove(BangEntity.tenBang(troToi.value())); // còn phải khóa dòng của bảng này
            giuCong(rieng(giuTruoc));
        }
        if (loai.isAnnotationPresent(KhongCanHoiLai.class)) {
            // Chỉ miễn hỏi lại. Dòng nạp lên mà chưa khóa thật vẫn bị so: MySQL khóa "of ho" thì dòng can_ho nối kèm không được khóa.
            int moc = soDaNap;
            T kq = chay.get();
            if (!trongLay) vuaGiu(moc);
            return kq;
        }
        // Có hàm service bao ngoài thì chạy lại được, nên cứ hỏi trước rồi xét ở beforeCommit; không có thì giữ cổng ngay.
        boolean giuNgay = daXacNhan && ThuTuKhoa.kinhNghiem() == null;
        if (giuNgay) giuThem(BANG_CUA_CAU_HOI.getOrDefault(loai, Set.of()));
        else if (daXacNhan && em.unwrap(Session.class).isDirty()) em.flush();
        Set<String> bang = new TreeSet<>();
        int truocKhiHoi = soDaNap;
        T kq = nghe(bang, chay);
        if (troToi != null) {
            // Có khi phải chờ người khác sửa xong mới khóa được, nên hỏi lại: câu trả lời đầu chỉ để biết khóa dòng nào.
            Set<Long> daKhoa = khoaDongCha(troToi.value(), (Collection<?>) kq, Set.of());
            kq = nghe(bang, chay);
            khoaDongCha(troToi.value(), (Collection<?>) kq, daKhoa);
        }
        if (!trongLay) vuaGiu(truocKhiHoi);
        BANG_CUA_CAU_HOI.merge(loai, Set.copyOf(bang), (a, b) -> Stream.concat(a.stream(), b.stream()).collect(Collectors.toUnmodifiableSet()));
        if (!daXacNhan) {
            bangDaHoi.addAll(bang);
            daHoi.add(new DaHoi(cauHoi, chuan(kq), chay));
            return kq;
        }
        if (giuNgay) return giuThem(bang) ? chay.get() : kq;
        bang.removeIf(b -> cong.getOrDefault(b, false));
        if (!bang.isEmpty()) hoiSauGhi.add(new HoiSauGhi(bang, soLenhGhi));
        return kq;
    }

    /** Chỉ lấy ID, không nạp entity. Trả về các ID vừa khóa. */
    private Set<Long> khoaDongCha(Class<? extends ThucThe> loai, Collection<?> dong, Set<Long> daKhoa) {
        String bang = BangEntity.tenBang(loai);
        Set<Long> can = dong.stream().map(d -> ((CoId) d).id()).collect(Collectors.toCollection(TreeSet::new));
        can.removeAll(daKhoa);
        List<Long> ids = List.copyOf(can);
        if (!ids.isEmpty()) thuTu.sapKhoa(bang);
        for (int i = 0; i < ids.size(); i += SO_DONG_TOI_DA) {
            em.createNativeQuery("select id from " + bang + " where id in (:ids) order by id for share")
                    .setParameter("ids", ids.subList(i, Math.min(ids.size(), i + SO_DONG_TOI_DA))).setFlushMode(FlushModeType.COMMIT).getResultList();
        }
        return can;
    }

    /** Ghi xong mới hỏi, thường là để trả kết quả cho màn hình. Chỉ đáng lo khi sau đó còn ghi tiếp dựa vào câu trả lời. */
    private void xetHoiSauGhi() {
        Set<String> bang = new TreeSet<>();
        for (HoiSauGhi h : hoiSauGhi) if (h.sauLenhGhi() < soLenhGhi) bang.addAll(h.bang());
        if (bang.isEmpty()) return;
        ThuTuKhoa.kinhNghiem().hoiSauKhiGhi().addAll(bang);
        throw new XungDotException("Còn ghi tiếp sau khi hỏi " + bang + ", từ nay giữ cổng các bảng này từ đầu", bang);
    }

    private boolean giuThem(Collection<String> bang) {
        if (ThuTuKhoa.kinhNghiem() != null) ThuTuKhoa.kinhNghiem().hoiSauKhiGhi().addAll(bang);
        return giuCong(rieng(bang));
    }

    private <T> T nghe(Set<String> bang, Supplier<T> chay) {
        Set<String> ngoai = dangNghe;
        dangNghe = bang;
        try {
            return chay.get();
        } finally {
            dangNghe = ngoai;
        }
    }

    /** Hibernate vừa nạp một dòng. Giữ lại giá trị lúc nạp để so, vì bảng không phải lúc nào cũng có cột phiên bản. */
    void daNap(ThucThe dong, Long id, Object[] giaTri, String[] ten) {
        Class<? extends ThucThe> loai = Hibernate.getClass(dong).asSubclass(ThucThe.class);
        if (ThuTuKhoa.dangGiu(BangEntity.tenBang(loai), id)) return;
        List<String> truong = truongCua(loai);
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < ten.length; i++) if (truong.contains(ten[i])) m.put(ten[i], giaTriTruong(giaTri[i]));
        daNap.computeIfAbsent(loai, k -> new TreeMap<>()).putIfAbsent(id, new DaNap(dong, m, soLenhGhi, soDaNap++));
    }

    /**
     * Trả về mốc để {@link #layXong} phân biệt dòng thao tác đã xem từ trước với dòng db.lay tự nạp để biết phải khóa gì.
     * Câu hỏi mà db.lay tự đặt ở giữa cũng chưa phải lúc để so.
     */
    int batDauLay() {
        truocKhiDoc();
        trongLay = true;
        return soDaNap;
    }

    void layXong(int moc) {
        trongLay = false;
        vuaGiu(moc);
    }

    /**
     * Dòng cha được bảo vệ bằng {@link KhoaCung} thì cũng như đang giữ: người muốn đổi nó phải khóa dòng con đang giữ.
     */
    void coiNhuGiu(Class<? extends ThucThe> loai, Long id) {
        coiNhuGiu.computeIfAbsent(loai, k -> new TreeSet<>()).add(id);
    }

    /**
     * Vừa khóa thêm một số dòng và chưa ai kịp sửa chúng. Dòng nào thao tác đã xem từ trước mốc thì phải còn y như lúc xem,
     * nếu không nó sẽ quyết định dựa trên hai giá trị khác nhau của cùng một dòng. Đợi tới {@link #xacNhan} mới so, để nếu dữ liệu
     * mới đã phạm luật thì người dùng nhận đúng câu báo của luật.
     */
    private void vuaGiu(int moc) {
        daNap.forEach((loai, m) -> {
            TreeMap<Long, DaNap> daXem = new TreeMap<>();
            m.entrySet().removeIf(d -> {
                if (!dangGiu(loai, d.getKey(), d.getValue().dong())) return false;
                if (d.getValue().thuTu() < moc) daXem.put(d.getKey(), d.getValue());
                return true;
            });
            if (daXem.isEmpty()) return;
            if (daXacNhan) soVoiHienTai(loai, daXem);
            else xemTruocKhiGiu.computeIfAbsent(loai, k -> new TreeMap<>()).putAll(daXem);
        });
    }

    private boolean dangGiu(Class<? extends ThucThe> loai, Long id, Object dong) {
        if (ThuTuKhoa.dangGiu(BangEntity.tenBang(loai), id) || coiNhuGiu.getOrDefault(loai, new TreeSet<>()).contains(id)) return true;
        Session s = em.unwrap(Session.class);
        return s.contains(dong) && DbGateway.duKhoa(s.getCurrentLockMode(dong), LockMode.PESSIMISTIC_READ);
    }

    // ---- Kiểm tra lại ----

    /** Câu đọc có thể đẩy những thay đổi đang chờ xuống CSDL, nên phải xác nhận trước nếu đang có thay đổi. */
    void truocKhiDoc() {
        if (!daXacNhan && em.unwrap(Session.class).isDirty()) xacNhan();
    }

    private boolean conCho() {
        return !daHoi.isEmpty() || !xemTruocKhiGiu.isEmpty() || daNap.values().stream().anyMatch(m -> !m.isEmpty());
    }

    /** Gọi trước lệnh ghi đầu tiên; từ sau đó tới lúc commit những gì đã đọc không đổi nữa. */
    void xacNhan() {
        if (daXacNhan) return;
        FlushModeType cu = em.getFlushMode();
        em.setFlushMode(FlushModeType.COMMIT);
        try {
            Map<Class<? extends ThucThe>, TreeMap<Long, DaNap>> theoCong = kiemDongKhongGiuCong();
            xemTruocKhiGiu.forEach(this::soVoiHienTai);
            Map<String, Boolean> can = rieng(bangDaHoi);
            theoCong.keySet().forEach(loai -> can.put(BangEntity.tenBang(loai), true));
            if (ThuTuKhoa.kinhNghiem() != null) ThuTuKhoa.kinhNghiem().hoiSauKhiGhi().forEach(b -> can.put(b, true));
            if (!can.isEmpty()) {
                // Gộp chung cổng của theoCong, bangDaHoi và bảng sắp ghi thành MỘT lần xin theo đúng thứ tự chữ cái.
                ThuTuKhoa.bangSeGhi().forEach(b -> can.putIfAbsent(b, false));
                giuCong(can);
            }
            theoCong.forEach(this::soVoiHienTai);
            for (DaHoi h : List.copyOf(daHoi)) {
                if (!Objects.equals(chuan(h.hoiLai().get()), h.traLoi())) {
                    throw new XungDotException(h.cauHoi() + " đã có câu trả lời khác", bangDaHoi);
                }
            }
            daHoi.clear();
            xemTruocKhiGiu.clear();
        } finally {
            em.setFlushMode(cu);
        }
        daXacNhan = true;
    }

    /** Chỉ những dòng nạp trước một lệnh ghi nào đó mới có thể ảnh hưởng tới việc ghi. */
    private void kiemDong() {
        Map<Class<? extends ThucThe>, TreeMap<Long, DaNap>> theoCong = kiemDongKhongGiuCong();
        giuCong(rieng(theoCong.keySet().stream().map(BangEntity::tenBang).toList()));
        theoCong.forEach(this::soVoiHienTai);
    }

    private Map<Class<? extends ThucThe>, TreeMap<Long, DaNap>> kiemDongKhongGiuCong() {
        vuaGiu(0); // còn sót thì là dòng nạp khi đã giữ, không cần so
        var can = new TreeMap<Class<? extends ThucThe>, TreeMap<Long, DaNap>>(thuTu);
        daNap.forEach((loai, m) -> {
            if (daXacNhan) m.values().removeIf(d -> d.sauLenhGhi() == soLenhGhi);
            if (!m.isEmpty()) can.put(loai, new TreeMap<>(m));
        });
        daNap.clear();
        if (ThuTuKhoa.kinhNghiem() != null) ThuTuKhoa.kinhNghiem().docKhongGiu(can.keySet());
        Map<Class<? extends ThucThe>, TreeMap<Long, DaNap>> theoCong = new LinkedHashMap<>();
        can.forEach((loai, m) -> {
            if (m.size() > SO_DONG_TOI_DA || cong.getOrDefault(BangEntity.tenBang(loai), false)) theoCong.put(loai, m);
            else soVoiHienTai(loai, m, true);
        });
        return theoCong;
    }

    private void soVoiHienTai(Class<? extends ThucThe> loai, TreeMap<Long, DaNap> cu) {
        soVoiHienTai(loai, cu, false);
    }

    /** @param khoa khóa đọc các dòng ngay trong câu đọc lại, để từ đó tới lúc commit không ai đổi chúng được nữa */
    private void soVoiHienTai(Class<? extends ThucThe> loai, TreeMap<Long, DaNap> cu, boolean khoa) {
        List<String> truong = truongCua(loai);
        var kieu = em.getMetamodel().entity(loai);
        // Viết ".id" thì Hibernate lấy thẳng cột khóa ngoại; viết trống thì nó nối bảng và làm mất dòng có quan hệ null.
        String cot = truong.stream().map(t -> ", d." + t + (kieu.getSingularAttribute(t).isAssociation() ? ".id" : "")).collect(Collectors.joining());
        List<Long> ids = List.copyOf(cu.keySet());
        for (int i = 0; i < ids.size(); i += SO_DONG_TOI_DA) {
            List<Long> lo = ids.subList(i, Math.min(ids.size(), i + SO_DONG_TOI_DA));
            Map<Long, Object[]> moi = em.createQuery("select d.id" + cot + " from " + loai.getSimpleName() + " d where d.id in :ids order by d.id", Object[].class)
                    .setLockMode(khoa ? LockModeType.PESSIMISTIC_READ : LockModeType.NONE).setParameter("ids", lo).setFlushMode(FlushModeType.COMMIT).getResultStream()
                    .collect(Collectors.toMap(d -> (Long) d[0], d -> d));
            for (Long id : lo) {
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

    // ---- Cổng ----

    private static Map<String, Boolean> rieng(Collection<String> bang) {
        Map<String, Boolean> m = new TreeMap<>();
        bang.forEach(b -> m.put(b, true));
        return m;
    }

    /** Trả về false nếu đã giữ đủ từ trước. Luôn xin theo thứ tự tên. */
    private boolean giuCong(Map<String, Boolean> can) {
        List<Map.Entry<String, Boolean>> thieu = new TreeMap<>(can).entrySet().stream()
                .filter(c -> !cong.containsKey(c.getKey()) || c.getValue() && !cong.get(c.getKey())).toList();
        for (int i = 0; i < thieu.size(); ) {
            boolean giuRieng = thieu.get(i).getValue();
            List<String> ten = new ArrayList<>();
            for (; i < thieu.size() && thieu.get(i).getValue() == giuRieng; i++) ten.add(thieu.get(i).getKey());
            int so = em.createNativeQuery("select ten from cong_ghi where ten in (:ten) order by ten" + kieuKhoa(giuRieng))
                    .setParameter("ten", ten).setFlushMode(FlushModeType.COMMIT).getResultList().size();
            if (so != ten.size()) throw new IllegalStateException("cong_ghi thiếu dòng cho " + ten);
            ten.forEach(t -> cong.put(t, giuRieng));
        }
        return !thieu.isEmpty();
    }

    /** H2 không có khóa đọc nên mọi khóa đều là khóa ghi. */
    private String kieuKhoa(boolean ghi) {
        return ghi || laH2() ? " for update" : " for share";
    }

    private boolean laH2() {
        return em.unwrap(Session.class).<Boolean>doReturningWork(c -> "H2".equals(c.getMetaData().getDatabaseProductName()));
    }

    // ---- Nghe SQL ----

    /** Lệnh hàng loạt: điều kiện where cũng là một lần đọc, nên giữ riêng cổng trước khi chạy. */
    <T> T chayLenh(Supplier<T> lenh) {
        xacNhan();
        em.flush(); // những dòng sửa từ trước không phải là lệnh hàng loạt
        trongLenh = true;
        try {
            return lenh.get();
        } finally {
            trongLenh = false;
        }
    }

    void sapChay(CongGhi.CauLenh cau) {
        List<String> bang = cau.tu().stream().filter(thuTu::coBang).toList();
        if (bang.isEmpty()) return;
        if (!cau.ghi()) {
            if (dangNghe != null) dangNghe.addAll(bang);
            return;
        }
        if (!daXacNhan) {
            if (conCho()) throw new IllegalStateException("Có lệnh ghi không đi qua DbGateway: " + bang.getFirst());
            daXacNhan = true;
        }
        String dich = bang.getFirst();
        if (dongCong && !cong.containsKey(dich)) throw new IllegalStateException("Ghi bảng " + dich + " khi giao dịch đã khép lại");
        soLenhGhi++;
        bangDaGhi.add(dich);
        if (!trongLenh) return;
        trongLenh = false; // câu khóa cổng dưới đây cũng đi qua hàm này
        giuThem(cau.kieu().equals("insert") ? bang.subList(1, bang.size()) : bang);
        trongLenh = true;
    }

    // ---- Vòng đời giao dịch ----

    @Override
    public void beforeCommit(boolean chiDoc) {
        if (!daXacNhan && !em.unwrap(Session.class).isDirty()) return;
        xacNhan();
        em.flush();
        xetHoiSauGhi();
        kiemDong();
        Map<String, Boolean> can = new TreeMap<>();
        bangDaGhi.forEach(b -> can.put(b, false));
        giuCong(can);
        dongCong = true;
    }

    @Override
    public void suspend() {
        TransactionSynchronizationManager.unbindResourceIfPossible(CHO_GIU);
    }

    @Override
    public void resume() {
        TransactionSynchronizationManager.bindResource(CHO_GIU, this);
    }

    @Override
    public void afterCompletion(int ketQua) {
        TransactionSynchronizationManager.unbindResourceIfPossible(CHO_GIU);
    }

    // ---- So hai câu trả lời ----

    /** Entity rút còn loại và ID, vì nội dung của nó đã được {@link #kiemDong} so riêng. */
    private Object chuan(Object o) {
        return switch (o) {
            case null -> null;
            case ThucThe e -> Hibernate.getClassLazy(e).getSimpleName() + "#" + em.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(e);
            case Optional<?> x -> x.map(this::chuan);
            case Page<?> p -> List.of(chuan(p.getContent()), p.getTotalElements());
            case Slice<?> s -> List.of(chuan(s.getContent()), s.hasNext());
            case Set<?> s -> s.stream().map(this::chuan).collect(Collectors.toCollection(LinkedHashSet::new));
            case Collection<?> c -> c.stream().map(this::chuan).collect(Collectors.toCollection(ArrayList::new));
            case Object[] a -> chuan(List.of(Stream.of(a).map(Optional::ofNullable).toArray()));
            default -> cuaDuAn(o) ? tungTruong(o) : o;
        };
    }

    private static boolean cuaDuAn(Object o) {
        return !(o instanceof Enum) && o.getClass().getName().startsWith("vn.edu.hust.bluemoon.");
    }

    private Object tungTruong(Object o) {
        Map<String, Object> m = new LinkedHashMap<>();
        ReflectionUtils.doWithFields(o.getClass(), f -> {
            ReflectionUtils.makeAccessible(f);
            m.put(f.getName(), chuan(f.get(o)));
        }, f -> !Modifier.isStatic(f.getModifiers()));
        return m;
    }
}
