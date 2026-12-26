package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.hibernate.Hibernate;
import org.hibernate.Session;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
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
 * Lớp này giữ vòng đời: khi nào nhớ, khi nào so. Dòng đã đọc ở {@link DongDaDoc}, cổng ở {@link CongDangGiu}.
 * Cổng lấy sau mọi khóa dòng của {@link DbGateway#lay} và chỉ giữ tới lúc commit.
 */
final class KiemTraCuoi implements TransactionSynchronization {

    private static final Object CHO_GIU = new Object();
    /** Quá số này thì giữ cổng của bảng, rẻ hơn khóa từng dòng. */
    static final int SO_DONG_TOI_DA = 500;
    /** Câu hỏi đọc những bảng nào, biết được từ lần hỏi đầu tiên. */
    private static final Map<Class<?>, Set<String>> BANG_CUA_CAU_HOI = new ConcurrentHashMap<>();

    private record DaHoi(CauHoi<?> cauHoi, Object traLoi, Supplier<?> hoiLai) {}

    private record HoiSauGhi(Set<String> bang, int sauLenhGhi) {}

    private final EntityManager em;
    private final ThuTuKhoa thuTu;
    private final CongDangGiu congDangGiu;
    private final DongDaDoc dongDaDoc;
    private final ChuanTraLoi chuanTraLoi;
    private final List<DaHoi> daHoi = new ArrayList<>();
    private final List<HoiSauGhi> hoiSauGhi = new ArrayList<>();
    private final Set<String> bangDaHoi = new TreeSet<>();
    private final Set<String> bangDaGhi = new TreeSet<>();
    private Set<String> dangNghe;
    private boolean trongLay;
    private boolean trongLenh;
    private boolean daXacNhan;
    private boolean daDongCong;
    private int soLenhGhi;

    private KiemTraCuoi(EntityManager em, ThuTuKhoa thuTu) {
        this.em = em;
        this.thuTu = thuTu;
        this.congDangGiu = new CongDangGiu(em);
        this.dongDaDoc = new DongDaDoc(em, thuTu, congDangGiu);
        this.chuanTraLoi = new ChuanTraLoi(em);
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
        SeTroToi troToi = loai.isAnnotationPresent(SeTroToi.class) && !congDangGiu.laH2() ? loai.getAnnotation(SeTroToi.class) : null; // H2 không khóa dòng cha khi chèn
        if (!trongLay && !daXacNhan) {
            Set<String> giuTruoc = new TreeSet<>(ThuTuKhoa.bangTungXungDot());
            if (troToi != null) giuTruoc.remove(BangEntity.tenBang(troToi.value())); // còn phải khóa dòng của bảng này
            congDangGiu.giu(CongDangGiu.rieng(giuTruoc));
        }
        if (loai.isAnnotationPresent(KhongCanHoiLai.class)) {
            // Chỉ miễn hỏi lại. Dòng nạp lên mà chưa khóa thật vẫn bị so: MySQL khóa "of ho" thì dòng can_ho nối kèm không được khóa.
            int moc = dongDaDoc.mocHienTai();
            T kq = chay.get();
            if (!trongLay) dongDaDoc.vuaGiu(moc, daXacNhan);
            return kq;
        }
        // Có hàm service bao ngoài thì chạy lại được, nên cứ hỏi trước rồi xét ở beforeCommit; không có thì giữ cổng ngay.
        boolean giuNgay = daXacNhan && ThuTuKhoa.kinhNghiem() == null;
        if (giuNgay) giuThem(BANG_CUA_CAU_HOI.getOrDefault(loai, Set.of()));
        else if (daXacNhan && em.unwrap(Session.class).isDirty()) em.flush();
        Set<String> bang = new TreeSet<>();
        int truocKhiHoi = dongDaDoc.mocHienTai();
        T kq = nghe(bang, chay);
        if (troToi != null) {
            // Có khi phải chờ người khác sửa xong mới khóa được, nên hỏi lại: câu trả lời đầu chỉ để biết khóa dòng nào.
            Set<Long> daKhoa = khoaDongCha(troToi.value(), (Collection<?>) kq, Set.of());
            kq = nghe(bang, chay);
            khoaDongCha(troToi.value(), (Collection<?>) kq, daKhoa);
        }
        if (!trongLay) dongDaDoc.vuaGiu(truocKhiHoi, daXacNhan);
        BANG_CUA_CAU_HOI.merge(loai, Set.copyOf(bang), (a, b) -> Stream.concat(a.stream(), b.stream()).collect(Collectors.toUnmodifiableSet()));
        if (!daXacNhan) {
            bangDaHoi.addAll(bang);
            daHoi.add(new DaHoi(cauHoi, chuanTraLoi.chuan(kq), chay));
            return kq;
        }
        if (giuNgay) return giuThem(bang) ? chay.get() : kq;
        bang.removeIf(congDangGiu::giuRieng);
        if (!bang.isEmpty()) hoiSauGhi.add(new HoiSauGhi(bang, soLenhGhi));
        return kq;
    }

    /** Chỉ lấy ID, không nạp entity. Trả về các ID vừa khóa. */
    private Set<Long> khoaDongCha(Class<? extends ThucThe> loai, Collection<?> cacDongCon, Set<Long> daKhoa) {
        String bang = BangEntity.tenBang(loai);
        Set<Long> idCanKhoa = cacDongCon.stream().map(d -> ((CoId) d).id()).collect(Collectors.toCollection(TreeSet::new));
        idCanKhoa.removeAll(daKhoa);
        List<Long> ids = List.copyOf(idCanKhoa);
        if (!ids.isEmpty()) thuTu.sapKhoa(bang);
        for (int i = 0; i < ids.size(); i += SO_DONG_TOI_DA) {
            em.createNativeQuery("select id from " + bang + " where id in (:ids) order by id for share")
                    .setParameter("ids", ids.subList(i, Math.min(ids.size(), i + SO_DONG_TOI_DA))).setFlushMode(FlushModeType.COMMIT).getResultList();
        }
        return idCanKhoa;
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
        return congDangGiu.giu(CongDangGiu.rieng(bang));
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

    /** Hibernate vừa nạp một dòng. */
    void daNap(ThucThe dongDuLieu, Long id, Object[] giaTri, String[] ten) {
        dongDaDoc.them(dongDuLieu, id, giaTri, ten, soLenhGhi);
    }

    void coiNhuGiu(Class<? extends ThucThe> loai, Long id) {
        dongDaDoc.coiNhuGiu(loai, id);
    }

    /**
     * Trả về mốc để {@link #layXong} phân biệt dòng thao tác đã xem từ trước với dòng db.lay tự nạp để biết phải khóa gì.
     * Câu hỏi mà db.lay tự đặt ở giữa cũng chưa phải lúc để so.
     */
    int batDauLay() {
        truocKhiDoc();
        trongLay = true;
        return dongDaDoc.mocHienTai();
    }

    void layXong(int moc) {
        trongLay = false;
        dongDaDoc.vuaGiu(moc, daXacNhan);
    }

    // ---- Kiểm tra lại ----

    /** Câu đọc có thể đẩy những thay đổi đang chờ xuống CSDL, nên phải xác nhận trước nếu đang có thay đổi. */
    void truocKhiDoc() {
        if (!daXacNhan && em.unwrap(Session.class).isDirty()) xacNhan();
    }

    private boolean conCho() {
        return !daHoi.isEmpty() || dongDaDoc.conCho();
    }

    /** Gọi trước lệnh ghi đầu tiên; từ sau đó tới lúc commit những gì đã đọc không đổi nữa. */
    void xacNhan() {
        if (daXacNhan) return;
        FlushModeType cu = em.getFlushMode();
        em.setFlushMode(FlushModeType.COMMIT);
        try {
            Map<Class<? extends ThucThe>, TreeMap<Long, DongDaDoc.DaNap>> theoCong = dongDaDoc.kiem(daXacNhan, soLenhGhi);
            dongDaDoc.soDongXemTruocKhiGiu();
            Map<String, Boolean> congCanGiu = CongDangGiu.rieng(bangDaHoi);
            theoCong.keySet().forEach(loai -> congCanGiu.put(BangEntity.tenBang(loai), true));
            if (ThuTuKhoa.kinhNghiem() != null) ThuTuKhoa.kinhNghiem().hoiSauKhiGhi().forEach(b -> congCanGiu.put(b, true));
            if (!congCanGiu.isEmpty()) {
                // Gộp chung cổng của theoCong, bangDaHoi và bảng sắp ghi thành MỘT lần xin theo đúng thứ tự chữ cái.
                ThuTuKhoa.bangSeGhi().forEach(b -> congCanGiu.putIfAbsent(b, false));
                congDangGiu.giu(congCanGiu);
            }
            theoCong.forEach(dongDaDoc::soVoiHienTai);
            for (DaHoi h : List.copyOf(daHoi)) {
                if (!Objects.equals(chuanTraLoi.chuan(h.hoiLai().get()), h.traLoi())) {
                    throw new XungDotException(h.cauHoi() + " đã có câu trả lời khác", bangDaHoi);
                }
            }
            daHoi.clear();
            dongDaDoc.quenDongXemTruocKhiGiu();
        } finally {
            em.setFlushMode(cu);
        }
        daXacNhan = true;
    }

    /** Chỉ những dòng nạp trước một lệnh ghi nào đó mới có thể ảnh hưởng tới việc ghi. */
    private void kiemTraDongDaDoc() {
        Map<Class<? extends ThucThe>, TreeMap<Long, DongDaDoc.DaNap>> theoCong = dongDaDoc.kiem(daXacNhan, soLenhGhi);
        congDangGiu.giu(CongDangGiu.rieng(theoCong.keySet().stream().map(BangEntity::tenBang).toList()));
        theoCong.forEach(dongDaDoc::soVoiHienTai);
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

    void sapChay(CongGhi.CauLenh cauLenh) {
        List<String> bang = cauLenh.tu().stream().filter(thuTu::coBang).toList();
        if (bang.isEmpty()) return;
        if (!cauLenh.ghi()) {
            if (dangNghe != null) dangNghe.addAll(bang);
            return;
        }
        if (!daXacNhan) {
            if (conCho()) throw new IllegalStateException("Có lệnh ghi không đi qua DbGateway: " + bang.getFirst());
            daXacNhan = true;
        }
        String bangDich = bang.getFirst();
        if (daDongCong && !congDangGiu.dangGiu(bangDich)) throw new IllegalStateException("Ghi bảng " + bangDich + " khi giao dịch đã khép lại");
        soLenhGhi++;
        bangDaGhi.add(bangDich);
        if (!trongLenh) return;
        trongLenh = false; // câu khóa cổng dưới đây cũng đi qua hàm này
        giuThem(cauLenh.kieu().equals("insert") ? bang.subList(1, bang.size()) : bang);
        trongLenh = true;
    }

    // ---- Vòng đời giao dịch ----

    @Override
    public void beforeCommit(boolean chiDoc) {
        if (!daXacNhan && !em.unwrap(Session.class).isDirty()) return;
        xacNhan();
        em.flush();
        xetHoiSauGhi();
        kiemTraDongDaDoc();
        Map<String, Boolean> congCanGiu = new TreeMap<>();
        bangDaGhi.forEach(b -> congCanGiu.put(b, false));
        congDangGiu.giu(congCanGiu);
        daDongCong = true;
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
}
