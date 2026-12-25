package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.LockModeType;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;
import org.hibernate.Hibernate;
import org.hibernate.LockMode;
import org.hibernate.Session;
import org.springframework.beans.PropertyAccessorFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.ChiThem;
import vn.edu.hust.bluemoon.chung.CoPhienBan;
import vn.edu.hust.bluemoon.chung.CuaCaNhan;
import vn.edu.hust.bluemoon.chung.KhoaCung;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.TenGoi;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Hộp đen duy nhất mà service nhìn thấy bên dưới mình. Service nói nó cần gì, còn repository nào trả lời, quyền, khóa,
 * thứ tự khóa, snapshot và xóa cache đều là việc của cổng này:
 * - {@link #hoi} đọc, {@link #tim} lấy một dòng để xem, {@link #lay} và {@link #layDeSua} giữ dòng để sửa hoặc dựa vào,
 *   {@link #them} thêm dòng, {@link #chay} lệnh hàng loạt.
 * - Câu hỏi và lệnh là {@code record} chỉ có dữ liệu ({@link CauHoi}, {@link Lenh}); {@link DanhBaTruyVan} nối chúng với
 *   hàm repository lúc khởi động, nên thêm bảng mới không phải sửa lớp này.
 */
@Component
public class DbGateway {

    private static final ThreadLocal<String> PHAM_VI_DA_DUYET = new ThreadLocal<>();
    private static final Map<String, Object> TUY_CHON_KHOA = Map.of("jakarta.persistence.lock.timeout", 3000);
    static final int CO_LO_KHOA = 500;

    /** Mọi máy phải qua CHUAN_BI trước khi chuyển giữa CASCADE và CHA, kể cả lúc hạ phiên bản. */
    enum KhoaKy { CASCADE, CHUAN_BI, CHA }

    private final KhoaKy khoaKy;
    private final BoKiemTraQuyen quyen;
    private final EntityManager entityManager;
    private final ApplicationEventPublisher events;
    private final ThuTuKhoa thuTuKhoa;
    private final DanhBaTruyVan danhBa;

    DbGateway(BoKiemTraQuyen quyen, EntityManager entityManager, ApplicationEventPublisher events, ThuTuKhoa thuTuKhoa,
              DanhBaTruyVan danhBa, @Value("${bluemoon.db.khoa-ky:CASCADE}") KhoaKy khoaKy) {
        this.khoaKy = khoaKy;
        this.thuTuKhoa = thuTuKhoa;
        this.danhBa = danhBa;
        this.events = events;
        this.quyen = quyen;
        this.entityManager = entityManager;
    }

    /** Kiểm tra connection thực, kể cả khi tham gia giao dịch ngoài dùng isolation mặc định. */
    private boolean dungSnapshotGiaoDich() {
        int isolation = entityManager.unwrap(Session.class)
                .doReturningWork(Connection::getTransactionIsolation);
        return isolation >= Connection.TRANSACTION_REPEATABLE_READ;
    }

    /** Đọc. Trong thao tác ghi thì quyết định dựa vào kết quả được: nếu ai đổi nó trước khi commit, thao tác tự chạy lại. */
    @SuppressWarnings("unchecked")
    public <T> T hoi(CauHoi<T> cauHoi) {
        var c = danhBa.cua(cauHoi);
        return (T) doc(c.bang(), () -> traLoi(c, cauHoi));
    }

    /** Mọi câu hỏi đều đi qua đây, để {@link KiemTraCuoi} biết thao tác ghi đã dựa vào những gì. */
    private Object traLoi(DanhBaTruyVan.CachTraLoi c, CauHoi<?> cauHoi) {
        KiemTraCuoi cuoi = KiemTraCuoi.cuaGiaoDich(entityManager, thuTuKhoa);
        if (cuoi == null) return c.chay(cauHoi);
        String phamVi = BangEntity.tenBang(c.bang()) + ":" + HanhDongDb.R.ma();
        @SuppressWarnings("unchecked")
        CauHoi<Object> hoi = (CauHoi<Object>) cauHoi;
        return cuoi.hoi(hoi, () -> trongPhamVi(phamVi, () -> c.chay(cauHoi)));
    }

    /** Lấy một dòng để xem; không có thì báo 404. */
    public <T extends ThucThe> T tim(Class<T> loai, Long id) {
        KiemTraCuoi.cuaGiaoDich(entityManager, thuTuKhoa);
        return doc(loai, () -> id == null ? Optional.<T>empty() : danhBa.kho(loai).findById(id)).orElseThrow(() -> khongTimThay(loai));
    }

    /** Thêm một dòng và có ID ngay. Dòng cha mà nó trỏ tới phải đang được giữ bằng {@link #lay}. */
    @SuppressWarnings("unchecked")
    public <T extends ThucThe> T them(T dong) {
        Class<T> loai = (Class<T>) dong.getClass();
        T kq = ghi(loai, () -> danhBa.kho(loai).save(dong));
        events.publishEvent(new DaGhi(loai, kq, false));
        return kq;
    }

    /** Sửa hoặc xóa hàng loạt. Entity của bảng đó đã nạp từ trước trong cùng thao tác vẫn là bản cũ, đừng dùng tiếp. */
    @SuppressWarnings("unchecked")
    public <T> T chay(Lenh<T> lenh) {
        var c = danhBa.cua(lenh);
        T kq = (T) ghi(c.bang(), () -> {
            KiemTraCuoi cuoi = KiemTraCuoi.cuaGiaoDich(entityManager, thuTuKhoa);
            return cuoi == null ? c.chay(lenh) : cuoi.chayLenh(() -> c.chay(lenh));
        });
        events.publishEvent(new DaGhi(c.bang(), kq, false));
        return kq;
    }

    /**
     * Lấy mọi dòng mà thao tác cần trong MỘT yêu cầu. DbGateway tự thêm dòng cha khai báo {@link KhoaCung}, bỏ dòng trùng,
     * sắp theo {@link ThuTuKhoa} rồi mới khóa, xét {@link TheoLuat} của hàm đang chạy, và trả về dữ liệu mới nhất.
     * Service không phải nghĩ tới thứ tự khóa, cũng không phải tự gọi bước kiểm tra nào.
     * {@code canSua} cần quyền ghi bảng, {@code canDua} cần quyền đọc; dòng cha được khóa để bảo vệ quyết định, không cần thêm quyền.
     */
    public DaLay lay(CanDong<?>... can) {
        kiemTraGhi();
        for (CanDong<?> c : can) kiemTraQuyen(c.loai(), c.ghi() ? HanhDongDb.W : HanhDongDb.R);
        return layTheoThuTu(can);
    }

    /**
     * Chỉ đổi trạng thái cha. Nếu mọi người ghi con đã giữ khóa đọc cha, khóa ghi cha đủ để
     * chờ họ commit. Xóa cả nhóm vẫn phải gọi khoaHet, kể cả ở chế độ CHA.
     */
    public <T extends ThucThe> T layDeChot(Class<T> cha, Long id, Class<? extends ThucThe> con,
                                           CauHoi<List<Long>> dsCon) {
        if (thuTuKhoa.khoaCung(con).stream().noneMatch(c -> !c.ghi() && c.loai() == cha)) {
            throw new IllegalArgumentException("Quan hệ chốt phải được bảo vệ bằng @KhoaCung");
        }
        if (khoaKy == KhoaKy.CHA) return layDeSua(cha, id);
        return lay(CanDong.canSua(cha, id), CanDong.khoaHet(con, dsCon)).mot(cha, id);
    }

    /** Cách viết ngắn của {@link #lay} khi chỉ sửa một dòng; không có thì báo 404. */
    public <T extends ThucThe> T layDeSua(Class<T> loai, Long id) {
        return lay(CanDong.canSua(loai, id)).mot(loai, id);
    }

    /** Như trên, và từ chối nếu dòng đã đổi kể từ bản người dùng đang xem. */
    public <T extends CoPhienBan> T layDeSua(Class<T> loai, Long id, Long phienBanDangXem) {
        return lay(CanDong.canSua(loai, id).phienBan(phienBanDangXem)).mot(loai, id);
    }

    static KhongTimThayException khongTimThay(Class<? extends ThucThe> loai) {
        return new KhongTimThayException("Không tìm thấy " + tenGoi(loai));
    }

    private static String tenGoi(Class<? extends ThucThe> loai) {
        TenGoi t = loai.getAnnotation(TenGoi.class);
        return t == null ? "dữ liệu" : t.value();
    }

    private static final class Nhom {
        /** ID tăng dần; true là khóa ghi. */
        final TreeMap<Long, Boolean> dong = new TreeMap<>();
        final List<CanDong<?>> tinhSau = new ArrayList<>();

        /** Hai yêu cầu cùng bảng có thể cần đối chiếu hai tập ID khác nhau. */
        final Map<CanDong<?>, List<Long>> idTheoYeuCau = new IdentityHashMap<>();

        /** Chỉ khóa cho đúng thứ tự, thao tác không xin nên không trả về. */
        final Set<Long> chiGiu = new HashSet<>();

        void them(Long id, boolean ghi) {
            chiGiu.remove(id);
            dong.merge(id, ghi, Boolean::logicalOr);
        }

        void chiGiu(Long id) {
            if (dong.putIfAbsent(id, false) == null) chiGiu.add(id);
        }
    }

    private DaLay layTheoThuTu(CanDong<?>... can) {
        KiemTraCuoi cuoi = KiemTraCuoi.cuaGiaoDich(entityManager, thuTuKhoa);
        int moc = cuoi == null ? 0 : cuoi.batDauLay();
        var nhom = new TreeMap<Class<? extends ThucThe>, Nhom>(thuTuKhoa);
        for (CanDong<?> c : can) {
            Nhom n = nhom.computeIfAbsent(c.loai(), k -> new Nhom());
            if (c.tinhSau() == null) c.ids().forEach(id -> n.them(id, c.ghi()));
            else n.tinhSau.add(c);
        }
        boolean giuCha = khoaKy != KhoaKy.CASCADE || dungSnapshotGiaoDich() || ThuTuKhoa.khoaBoSung();
        // Đi từ bảng cuối ngược lên: cha vừa thêm luôn đứng trước nên sẽ được xét ở vòng sau.
        for (var loai = nhom.lastKey(); loai != null; loai = nhom.lowerKey(loai)) {
            themDongCha(nhom, loai, giuCha);
            khoaSom(nhom, loai);
        }

        DaLay kq = new DaLay();
        nhom.forEach((loai, n) -> khoaMotBang(kq, loai, n, giuCha));
        for (CanDong<?> c : can) if (c.phienBanDangXem() != null) kiemTraPhienBan(kq, c, nhom.get(c.loai()));
        if (cuoi != null) cuoi.layXong(moc);
        ChayLuatAspect.daGiuDong(kq);
        return kq;
    }

    private static void kiemTraPhienBan(DaLay kq, CanDong<?> c, Nhom nhom) {
        for (Long id : c.tinhSau() == null ? c.ids() : nhom.idTheoYeuCau.get(c)) {
            if (kq.mot(c.loai(), id) instanceof CoPhienBan d && !c.phienBanDangXem().equals(d.getPhienBan())) {
                throw new NghiepVuException("chung", "Dữ liệu " + tenGoi(c.loai())
                        + " đã được người khác cập nhật, hãy tải lại trang trước khi lưu");
            }
        }
    }

    /** Dòng lấy để sửa có sẵn các quan hệ mà findById khai nạp kèm, vì nơi hiển thị đọc chúng sau khi giao dịch đã đóng. */
    private void napKem(Class<? extends ThucThe> loai, Object dong) {
        for (String duong : danhBa.napKemCua(loai)) {
            Object hienTai = dong;
            for (String truong : duong.split("\\.")) {
                hienTai = PropertyAccessorFactory.forDirectFieldAccess(Hibernate.unproxy(hienTai)).getPropertyValue(truong);
                if (hienTai == null) break;
                Hibernate.initialize(hienTai);
            }
        }
    }

    /** Quan hệ {@link KhoaCung} không đổi được nên ID cha đọc trước khi khóa vẫn đúng. */
    private void themDongCha(TreeMap<Class<? extends ThucThe>, Nhom> nhom, Class<? extends ThucThe> loai, boolean giuCha) {
        // Khi bên chốt vẫn khóa cả nhóm, READ_COMMITTED có thể chỉ khóa con rồi đọc lại cha, nên khỏi đọc trước dòng con để tìm cha.
        var cacCha = thuTuKhoa.khoaCung(loai).stream().filter(cha -> cha.ghi() || giuCha).toList();
        if (cacCha.isEmpty()) return;
        Nhom n = nhom.get(loai);
        for (CanDong<?> c : n.tinhSau) {
            if (c.kieu() != CanDong.Kieu.KHOA_HET) {
                throw new IllegalStateException(loai.getSimpleName() + " có @KhoaCung nên phải biết ID ngay từ đầu để khóa dòng cha trước");
            }
        }
        for (Long id : List.copyOf(n.dong.keySet())) {
            if (!n.dong.get(id)) continue;
            Object dong = entityManager.find(loai, id);
            if (dong == null) { // coi như không có, để không khóa con khi chưa khóa cha
                n.dong.remove(id);
                continue;
            }
            for (var cha : cacCha) {
                nhom.computeIfAbsent(cha.loai(), k -> new Nhom()).them(idCua(cha.cua(Hibernate.unproxy(dong))), cha.ghi());
            }
        }
    }

    /** Dòng cha mà hàm này hay hỏng vì chỉ đọc chứ không giữ, xem {@link KinhNghiem}. */
    private void khoaSom(TreeMap<Class<? extends ThucThe>, Nhom> nhom, Class<? extends ThucThe> loai) {
        KinhNghiem k = ThuTuKhoa.kinhNghiem();
        if (k == null || !k.canKhoaSom() || !ThuTuKhoa.chuaKhoaGi()) return;
        var dong = nhom.get(loai).dong.keySet();
        if (dong.size() > KiemTraCuoi.SO_DONG_TOI_DA) return;
        for (Long id : List.copyOf(dong)) khoaSomTu(nhom, k, loai, entityManager.find(loai, id));
    }

    /** Đi hết các đời cha, vì dòng cần giữ có thể là cha của cha (khoản phải thu, kỳ thu, khoản thu). */
    private void khoaSomTu(TreeMap<Class<? extends ThucThe>, Nhom> nhom, KinhNghiem k, Class<? extends ThucThe> loai, Object dong) {
        if (dong == null) return;
        for (var cha : thuTuKhoa.chaDungTruoc(loai)) {
            Object toi = cha.cua(Hibernate.unproxy(dong));
            if (toi == null) continue;
            if (k.canKhoaSom(cha.loai())) nhom.computeIfAbsent(cha.loai(), x -> new Nhom()).chiGiu(idCua(toi));
            khoaSomTu(nhom, k, cha.loai(), toi);
        }
    }

    private <T extends ThucThe> void khoaMotBang(DaLay kq, Class<T> loai, Nhom n, boolean giuCha) {
        String bang = BangEntity.tenBang(loai);
        if (n.chiGiu.size() < n.dong.size() || !n.tinhSau.isEmpty() || n.dong.isEmpty()) kq.themBang(loai);
        boolean khoaHet = false;
        for (CanDong<?> c : n.tinhSau) {
            // Các bảng đứng trước đã khóa xong, nên danh sách đọc lúc này là danh sách cuối cùng.
            var tl = danhBa.cua(c.tinhSau());
            if (!tl.bang().equals(loai)) throw new IllegalStateException(c.tinhSau() + " không hỏi về bảng " + bang);
            if (c.kieu() == CanDong.Kieu.KHOA_HET && c.phienBanDangXem() != null) {
                throw new IllegalArgumentException("khoaHet không nạp dòng để so phiên bản");
            }
            @SuppressWarnings("unchecked")
            List<Long> ids = (List<Long>) trongPhamVi(bang + ":" + HanhDongDb.R.ma(), () -> traLoi(tl, c.tinhSau()));
            n.idTheoYeuCau.put(c, ids);
            ids.forEach(id -> n.them(id, c.ghi()));
            khoaHet |= c.kieu() == CanDong.Kieu.KHOA_HET;
        }
        thuTuKhoa.xinKhoa(bang, n.dong);
        if (khoaHet) {
            khoaCaNhom(bang, List.copyOf(n.dong.keySet()));
            return;
        }
        n.dong.forEach((id, ghi) -> timVaKhoa(loai, id, ghi ? LockModeType.PESSIMISTIC_WRITE : LockModeType.PESSIMISTIC_READ)
                .ifPresent(dong -> {
                    if (ghi && !giuCha) {
                        // Bên đổi dòng cha cũng phải khóa dòng này, nên từ đây tới lúc commit cha không đổi nữa.
                        for (var cha : thuTuKhoa.khoaCung(loai)) if (!cha.ghi()) docLai(cha.loai(), cha.cua(Hibernate.unproxy(dong)));
                    }
                    if (n.chiGiu.contains(id)) return;
                    kq.them(loai, id, dong, ghi);
                    if (!ghi) return;
                    napKem(loai, dong);
                    events.publishEvent(new DaGhi(loai, dong, true));
                }));
    }

    /** Khóa theo khóa chính, ID tăng dần. Tên bảng lấy từ khai báo Entity, không phải dữ liệu người dùng. */
    private void khoaCaNhom(String bang, List<Long> ids) {
        for (int i = 0; i < ids.size(); i += CO_LO_KHOA) {
            entityManager.createNativeQuery("select id from " + bang + " where id in (:ids) order by id for update")
                    .setParameter("ids", ids.subList(i, Math.min(ids.size(), i + CO_LO_KHOA))).getResultList();
        }
    }

    private static void kiemTraGhi() {
        if (TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            throw new IllegalTransactionStateException("Không thể ghi trong giao dịch chỉ đọc");
        }
    }

    private Long idCua(Object dong) {
        return (Long) entityManager.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(dong);
    }

    /** Lấy trạng thái mới nhất đã commit mà không khóa. Dòng đang giữ khóa thì đã mới và có thể đang sửa dở. */
    private void docLai(Class<? extends ThucThe> loai, Object dong) {
        boolean daNap = entityManager.getEntityManagerFactory().getPersistenceUnitUtil().isLoaded(dong);
        Object hienTai = entityManager.find(loai, idCua(dong));
        if (daNap && !dangGiuKhoa(hienTai, LockMode.PESSIMISTIC_READ)) {
            entityManager.flush();
            entityManager.refresh(hienTai);
        }
        KiemTraCuoi cuoi = KiemTraCuoi.hienTai();
        if (cuoi != null) cuoi.coiNhuGiu(loai, idCua(dong));
    }

    /**
     * Dòng chưa nạp thì đọc và khóa trong một câu lệnh, luôn thấy bản mới nhất; người khác vừa xóa thì là không có.
     * Dòng đã nạp thì khóa rồi đọc lại, vì find() khi đó chỉ nâng khóa mà giữ nguyên dữ liệu cũ.
     * PESSIMISTIC_READ cho nhiều người cùng giữ; H2 không có loại này nên dùng khóa ghi.
     * Chỉ dùng JPA và API công khai của Hibernate: không dùng gói spi/internal, KienTrucTest chặn.
     */
    @SuppressWarnings("unchecked")
    private <T extends ThucThe> Optional<T> timVaKhoa(Class<T> type, Object id, LockModeType kieu) {
        T dong = entityManager.getReference(type, id);
        if (!entityManager.getEntityManagerFactory().getPersistenceUnitUtil().isLoaded(dong)) {
            return Optional.ofNullable((T) Hibernate.unproxy(entityManager.find(type, id, kieu, TUY_CHON_KHOA)));
        }
        if (dangGiuKhoa(dong, kieu == LockModeType.PESSIMISTIC_WRITE ? LockMode.PESSIMISTIC_WRITE : LockMode.PESSIMISTIC_READ)) {
            return Optional.of((T) Hibernate.unproxy(dong));
        }
        // refresh bỏ thay đổi đang chờ, nên đẩy xuống trước. ChanSuaChuaKhoa từ chối nếu có dòng bị sửa khi chưa khóa.
        entityManager.flush();
        try {
            entityManager.refresh(dong, kieu, TUY_CHON_KHOA);
        } catch (EntityNotFoundException e) {
            // JPA đã đánh dấu giao dịch phải rollback, nên phải báo lỗi chứ không coi như rỗng để làm tiếp.
            throw khongTimThay(type);
        }
        return Optional.of((T) Hibernate.unproxy(dong));
    }

    /** WRITE: giao dịch này đã INSERT/UPDATE dòng, CSDL đã giữ khóa ghi. */
    private boolean dangGiuKhoa(Object dong, LockMode can) {
        return duKhoa(entityManager.unwrap(Session.class).getCurrentLockMode(dong), can);
    }

    static boolean duKhoa(LockMode khoa, LockMode can) {
        return khoa == LockMode.WRITE || !khoa.lessThan(can);
    }

    /** Chỉ thêm nhật ký của phiên hiện tại trong giao dịch nghiệp vụ. Không cấp quyền sửa bảng. */
    public void themNhatKy(ChiThem dong) {
        kiemTraGhi();
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalTransactionStateException("Ghi nhật ký cần giao dịch nghiệp vụ");
        }
        if (!quyen.tenNguoiDungHienTai().equals(dong.getNguoiThucHien())) {
            throw new AccessDeniedException("Không được ghi nhật ký thay người khác");
        }
        KiemTraCuoi cuoi = KiemTraCuoi.cuaGiaoDich(entityManager, thuTuKhoa);
        if (cuoi != null) cuoi.xacNhan();
        entityManager.persist(dong);
        events.publishEvent(new DaGhi(dong.getClass(), dong, false));
    }

    /**
     * Phát ngay khi ghi, trong giao dịch.
     * @param dong    dòng vừa thêm hoặc vừa giữ để sửa, hay kết quả của lệnh hàng loạt
     * @param capNhat true khi giữ một dòng có sẵn để sửa
     */
    public record DaGhi(Class<? extends ThucThe> bang, Object dong, boolean capNhat) {}

    /** Đọc nội bộ trong hàm có {@link DocHeThong}: không xét quyền người dùng, chỉ trả lời câu hỏi đọc. */
    @SuppressWarnings("unchecked")
    public <T> T hoiHeThong(CauHoi<T> cauHoi) {
        if (!BaoVeTruyCapDbAspect.dangDocHeThong()) {
            throw new AccessDeniedException("Đọc nội bộ yêu cầu @DocHeThong");
        }
        var c = danhBa.cua(cauHoi);
        return (T) trongPhamVi(BangEntity.tenBang(c.bang()) + ":" + HanhDongDb.R.ma(), () -> traLoi(c, cauHoi));
    }

    /** US-018: hỏi về dòng của CHÍNH người đang đăng nhập, không cần quyền đọc cả bảng (chống IDOR). */
    @SuppressWarnings("unchecked")
    public <T> T hoiCaNhan(String tenDangNhap, CauHoi<T> cauHoi) {
        var c = danhBa.cua(cauHoi);
        return (T) caNhan(c.bang(), tenDangNhap, HanhDongDb.R, () -> traLoi(c, cauHoi));
    }

    /** Lấy dòng của chính mình để sửa, không cần quyền ghi cả bảng. */
    public <T extends CuaCaNhan> T layCaNhanDeSua(Class<T> bang, String tenDangNhap, CauHoi<List<Long>> timId) {
        kiemTraGhi();
        return caNhan(bang, tenDangNhap, HanhDongDb.W, () -> layTheoThuTu(CanDong.canSua(bang, timId))).het(bang).stream()
                .findFirst().orElseThrow(() -> khongTimThay(bang));
    }

    <T> T doc(Class<? extends ThucThe> bang, Supplier<T> lenh) {
        return trongPhamVi(kiemTraQuyen(bang, HanhDongDb.R), lenh);
    }

    <T> T ghi(Class<? extends ThucThe> bang, Supplier<T> lenh) {
        kiemTraGhi();
        ChayLuatAspect.phaiDaXet();
        KiemTraCuoi cuoi = KiemTraCuoi.cuaGiaoDich(entityManager, thuTuKhoa);
        if (cuoi != null) cuoi.xacNhan();
        return trongPhamVi(kiemTraQuyen(bang, HanhDongDb.W), lenh);
    }

    private <T> T caNhan(Class<? extends ThucThe> bang, String tenDangNhap, HanhDongDb hanhDong, Supplier<T> lenh) {
        if (!CuaCaNhan.class.isAssignableFrom(bang)) throw new AccessDeniedException(bang.getSimpleName() + " không phải dữ liệu cá nhân");
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken
                || tenDangNhap == null || !auth.getName().equalsIgnoreCase(tenDangNhap)) {
            throw new AccessDeniedException("DbGateway từ chối: chỉ được thao tác trên tài khoản của chính mình");
        }
        return trongPhamVi(BangEntity.tenBang(bang) + ":" + hanhDong.ma(), lenh);
    }

    /** Không rõ ai đang hỏi (chưa đăng nhập, luồng không mang theo phiên) cũng bị từ chối như thiếu quyền. */
    private String kiemTraQuyen(Class<? extends ThucThe> entityClass, HanhDongDb hanhDong) {
        String yeuCau = BangEntity.tenBang(entityClass) + ":" + hanhDong.ma();
        if (!quyen.choPhepNhanh(SecurityContextHolder.getContext().getAuthentication(), yeuCau)) {
            throw new AccessDeniedException("DbGateway từ chối: thiếu quyền '" + yeuCau + "'");
        }
        return yeuCau;
    }

    private static <T> T trongPhamVi(String yeuCau, Supplier<? extends T> lenh) {
        String truoc = PHAM_VI_DA_DUYET.get();
        PHAM_VI_DA_DUYET.set(yeuCau);
        try {
            return lenh.get();
        } finally {
            if (truoc == null) {
                PHAM_VI_DA_DUYET.remove();
            } else {
                PHAM_VI_DA_DUYET.set(truoc);
            }
        }
    }

    /**
     * Cho phép BaoVeTruyCapDbAspect xác nhận lệnh đang đi hợp lệ qua DbGateway cho ĐÚNG bảng và ĐÚNG mức đọc/ghi
     * (chống bypass, chống gọi chéo bảng, và chống lệnh ghi lọt vào phạm vi chỉ đọc).
     */
    static boolean daDuyetCho(String bang, boolean laGhi) {
        String phamVi = PHAM_VI_DA_DUYET.get();
        if (phamVi == null) return false;
        if (phamVi.equals(bang + ":w")) return true;
        return !laGhi && (phamVi.equals(bang + ":r") || phamVi.equals(bang + ":e"));
    }
}
