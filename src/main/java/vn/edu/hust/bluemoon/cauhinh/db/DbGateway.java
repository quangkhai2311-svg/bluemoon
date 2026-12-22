package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.sql.Connection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import org.hibernate.Hibernate;
import org.hibernate.LockMode;
import org.hibernate.Session;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.ChiThem;
import vn.edu.hust.bluemoon.chung.CuaCaNhan;
import vn.edu.hust.bluemoon.chung.KhoaCung;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Cổng truy cập CSDL, Giao dịch nguyên tử & Khóa tập trung (Unified DB + Lock Gateway):
 * - Mọi lệnh đọc/ghi từ tầng Service đi qua định dạng thống nhất (Entity class, HanhDongDb, lambda).
 * - Cung cấp sẵn khối nguyên tử ({@link #docNguyenTu}, {@link #ghiNguyenTu}), khóa dòng tập trung ({@link #khoaDeGhi},
 *   {@link #khoaDoc}) để tầng Service thuần logic nghiệp vụ. Dòng cha cần khóa theo khai báo {@link KhoaCung} ở Entity.
 * - Điểm kiểm soát tập trung duy nhất để mở rộng Read Replica, Distributed Lock, Audit Log, Metrics.
 */
@Component
public class DbGateway {

    private static final ThreadLocal<String> PHAM_VI_DA_DUYET = new ThreadLocal<>();
    private static final Map<String, Object> TUY_CHON_KHOA = Map.of("jakarta.persistence.lock.timeout", 3000);

    private final BoKiemTraQuyen quyen;
    private final EntityManager entityManager;
    private final ApplicationEventPublisher events;
    private final ThuTuKhoa thuTuKhoa;
    private final TransactionTemplate txDocNguyenTu;
    private final TransactionTemplate txGhiNguyenTu;

    public DbGateway(BoKiemTraQuyen quyen, EntityManager entityManager, PlatformTransactionManager txManager,
                     ApplicationEventPublisher events, ThuTuKhoa thuTuKhoa) {
        this.thuTuKhoa = thuTuKhoa;
        this.events = events;
        this.quyen = quyen;
        this.entityManager = entityManager;
        this.txDocNguyenTu = new TransactionTemplate(txManager);
        this.txDocNguyenTu.setReadOnly(true);
        this.txDocNguyenTu.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        this.txGhiNguyenTu = new TransactionTemplate(txManager);
    }

    /** Kiểm tra connection thực, kể cả khi tham gia giao dịch ngoài dùng isolation mặc định. */
    private boolean dungSnapshotGiaoDich() {
        int isolation = entityManager.unwrap(Session.class)
                .doReturningWork(Connection::getTransactionIsolation);
        return isolation >= Connection.TRANSACTION_REPEATABLE_READ;
    }

    /** Chạy nhóm lệnh ĐỌC trong 1 MVCC snapshot duy nhất (REPEATABLE_READ, readOnly = true). */
    public <T> T docNguyenTu(Supplier<T> lenh) {
        // REQUIRED không tự nâng mức cô lập khi tham gia giao dịch có sẵn.
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            if (!dungSnapshotGiaoDich()) {
                throw new IllegalTransactionStateException("Giao dịch ngoài cần ít nhất REPEATABLE_READ");
            }
        }
        return txDocNguyenTu.execute(status -> lenh.get());
    }

    /** Chạy nhóm lệnh GHI trong 1 giao dịch nguyên tử (rollback toàn bộ nếu có ngoại lệ). */
    public <T> T ghiNguyenTu(Supplier<T> lenh) {
        kiemTraGhi();
        return txGhiNguyenTu.execute(status -> lenh.get());
    }

    /**
     * Khóa dòng để sửa (SELECT ... FOR UPDATE, chờ tối đa 3 giây) và lo luôn các dòng cha khai báo {@link KhoaCung}.
     * Chỉ cần quyền ghi trên bảng của dòng này; dòng cha được khóa để bảo vệ quyết định, không phải để cấp quyền sửa.
     */
    public <T extends ThucThe> Optional<T> khoaDeGhi(Class<T> entityClass, Object id) {
        kiemTraGhi();
        return thucThi(entityClass, HanhDongDb.W, () -> khoaKemCha(entityClass, id));
    }

    /**
     * Khóa theo mã thay vì ID. Tìm ID không khóa rồi khóa theo khóa chính: điều kiện như lower(ma) không dùng được
     * chỉ mục, khóa trực tiếp sẽ đụng cả bảng.
     */
    public <T extends ThucThe> Optional<T> khoaDeGhi(Class<T> entityClass, Supplier<Optional<Long>> timId) {
        return thucThi(entityClass, HanhDongDb.W, timId).flatMap(id -> khoaDeGhi(entityClass, id));
    }

    private static void kiemTraGhi() {
        if (TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            throw new IllegalTransactionStateException("Không thể ghi trong giao dịch chỉ đọc");
        }
    }

    /**
     * Khóa đọc: nhiều người cùng giữ được, nhưng ai muốn khóa ghi dòng này phải chờ. Dùng khi quyết định dựa vào dòng
     * mà không sửa nó. H2 không có khóa đọc nên dùng khóa ghi.
     */
    public <T extends ThucThe> Optional<T> khoaDoc(Class<T> entityClass, Object id) {
        kiemTraGhi();
        return thucThi(entityClass, HanhDongDb.R, () -> timVaKhoa(entityClass, id, LockModeType.PESSIMISTIC_READ));
    }

    /** Cha trước, con sau. Quan hệ {@link KhoaCung} không đổi được nên ID cha đọc trước khi khóa vẫn đúng. */
    private <T extends ThucThe> Optional<T> khoaKemCha(Class<T> type, Object id) {
        var cacCha = thuTuKhoa.khoaCung(type);
        if (cacCha.isEmpty()) return timVaKhoa(type, id, LockModeType.PESSIMISTIC_WRITE);
        T dong = entityManager.find(type, id);
        // Dòng vừa được thêm sau snapshot: chỉ đọc có khóa mới thấy, nên đành khóa con trước.
        if (dong == null) dong = timVaKhoa(type, id, LockModeType.PESSIMISTIC_WRITE).orElse(null);
        if (dong == null) return Optional.empty();
        Object that = Hibernate.unproxy(dong);
        boolean snapshot = dungSnapshotGiaoDich();
        for (var cha : cacCha) {
            if (cha.ghi()) khoaChaDeGhi(cha.loai(), idCua(cha.cua(that)));
            // Đọc thường trong snapshot chỉ thấy bản cũ, nên phải khóa đọc.
            else if (snapshot) timVaKhoa(cha.loai(), idCua(cha.cua(that)), LockModeType.PESSIMISTIC_READ);
        }
        Optional<T> daKhoa = timVaKhoa(type, id, LockModeType.PESSIMISTIC_WRITE);
        if (!snapshot && daKhoa.isPresent()) {
            // Bên đổi dòng cha cũng phải khóa dòng này, nên từ đây tới lúc commit cha không đổi nữa.
            Object moi = Hibernate.unproxy(daKhoa.get());
            for (var cha : cacCha) if (!cha.ghi()) docLai(cha.loai(), cha.cua(moi));
        }
        return daKhoa;
    }

    private <C extends ThucThe> void khoaChaDeGhi(Class<C> loai, Object id) {
        // Lời gọi nội bộ không đi qua proxy AOP, nên tự báo để cache của dòng cha được xóa.
        khoaKemCha(loai, id).ifPresent(dong -> events.publishEvent(new DaCapNhat(loai, dong)));
    }

    private Object idCua(Object dong) {
        return entityManager.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(dong);
    }

    /** Lấy trạng thái mới nhất đã commit mà không khóa. Dòng đang giữ khóa thì đã mới và có thể đang sửa dở. */
    private void docLai(Class<? extends ThucThe> loai, Object dong) {
        boolean daNap = entityManager.getEntityManagerFactory().getPersistenceUnitUtil().isLoaded(dong);
        Object hienTai = entityManager.find(loai, idCua(dong));
        if (!daNap || dangGiuKhoa(hienTai, LockMode.PESSIMISTIC_READ)) return;
        entityManager.flush();
        entityManager.refresh(hienTai);
    }

    /**
     * Khóa rồi mới đọc lại, vì find() trên entity đã nạp chỉ nâng khóa mà giữ nguyên dữ liệu cũ.
     * Chỉ dùng JPA và API công khai của Hibernate: không dùng gói spi/internal, KienTrucTest chặn.
     */
    private <T extends ThucThe> Optional<T> timVaKhoa(Class<T> type, Object id, LockModeType kieu) {
        boolean ghi = kieu == LockModeType.PESSIMISTIC_WRITE;
        LockMode can = ghi ? LockMode.PESSIMISTIC_WRITE : LockMode.PESSIMISTIC_READ;
        thuTuKhoa.sapKhoaDong(BangEntity.tenBang(type), id, ghi);
        T dong = entityManager.find(type, id);
        // Snapshot có thể chưa thấy dòng vừa commit; đọc có khóa thì thấy.
        if (dong == null) return Optional.ofNullable(entityManager.find(type, id, kieu, TUY_CHON_KHOA));
        if (dangGiuKhoa(dong, can)) return Optional.of(dong);
        // refresh bỏ thay đổi đang chờ, nên đẩy xuống trước. Chính dòng này vừa bị ghi nghĩa là đã sửa khi chưa khóa.
        entityManager.flush();
        if (dangGiuKhoa(dong, can)) {
            throw new OptimisticLockingFailureException("Cần khóa dòng trước khi thay đổi dữ liệu");
        }
        entityManager.refresh(dong, kieu, TUY_CHON_KHOA);
        return Optional.of(dong);
    }

    /** WRITE: giao dịch này đã INSERT/UPDATE dòng, CSDL đã giữ khóa ghi. */
    private boolean dangGiuKhoa(Object dong, LockMode can) {
        LockMode khoa = entityManager.unwrap(Session.class).getCurrentLockMode(dong);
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
        entityManager.persist(dong);
    }

    public record DaCapNhat(Class<? extends ThucThe> bang, ThucThe dong) {}

    /** Đọc nội bộ vẫn bó hẹp theo bảng và không mở phạm vi ghi. */
    public <T> T docHeThong(Class<? extends ThucThe> bang, Supplier<T> lenh) {
        if (!BaoVeTruyCapDbAspect.dangDocHeThong()) {
            throw new AccessDeniedException("Đọc nội bộ yêu cầu @DocHeThong");
        }
        return trongPhamVi(BangEntity.tenBang(bang) + ":" + HanhDongDb.R.ma(), lenh);
    }

    public <T> T doc(Class<? extends ThucThe> entityClass, Supplier<T> lenh) {
        return thucThi(entityClass, HanhDongDb.R, lenh);
    }

    public <T> T ghi(Class<? extends ThucThe> entityClass, Supplier<T> lenh) {
        return thucThi(entityClass, HanhDongDb.W, lenh);
    }

    public void ghi(Class<? extends ThucThe> entityClass, Runnable lenh) {
        thucThi(entityClass, HanhDongDb.W, () -> {
            lenh.run();
            return null;
        });
    }

    /**
     * US-018: Chỉ cho phép đọc trên đúng bản ghi tài khoản của CHÍNH người đang đăng nhập (tự xác minh danh tính, chống IDOR).
     */
    public <T> T docCaNhan(Class<? extends CuaCaNhan> bang, String tenDangNhap, Supplier<T> lenh) {
        return caNhan(bang, tenDangNhap, HanhDongDb.R, lenh);
    }

    /** Khóa bản ghi của chính mình để sửa. Tìm ID trước rồi khóa theo khóa chính như {@link #khoaDeGhi(Class, Supplier)}. */
    public <T extends CuaCaNhan> Optional<T> khoaCaNhan(Class<T> bang, String tenDangNhap, Supplier<Optional<Long>> timId) {
        kiemTraGhi();
        return caNhan(bang, tenDangNhap, HanhDongDb.W, () -> timId.get().flatMap(id -> khoaKemCha(bang, id)));
    }

    private <T> T caNhan(Class<? extends CuaCaNhan> bang, String tenDangNhap, HanhDongDb hanhDong, Supplier<T> lenh) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken
                || tenDangNhap == null || !auth.getName().equalsIgnoreCase(tenDangNhap)) {
            throw new AccessDeniedException("DbGateway từ chối: chỉ được thao tác trên tài khoản của chính mình");
        }
        return trongPhamVi(BangEntity.tenBang(bang) + ":" + hanhDong.ma(), lenh);
    }

    private <T> T thucThi(Class<? extends ThucThe> entityClass, HanhDongDb hanhDong, Supplier<T> lenh) {
        if (hanhDong == HanhDongDb.W) kiemTraGhi();
        String yeuCau = BangEntity.tenBang(entityClass) + ":" + hanhDong.ma();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            if (!quyen.choPhepNhanh(auth, yeuCau)) {
                throw new AccessDeniedException("DbGateway từ chối: thiếu quyền '" + yeuCau + "'");
            }
        }
        return trongPhamVi(yeuCau, lenh);
    }

    private static <T> T trongPhamVi(String yeuCau, Supplier<T> lenh) {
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
     * (chống bypass, chống gọi chéo bảng, và chống đặt nhầm lệnh ghi như save/delete/khoa bên trong db.doc()).
     */
    static boolean daDuyetCho(String bang, boolean laGhi) {
        String phamVi = PHAM_VI_DA_DUYET.get();
        if (phamVi == null) return false;
        if (phamVi.equals(bang + ":w")) return true;
        return !laGhi && (phamVi.equals(bang + ":r") || phamVi.equals(bang + ":e"));
    }
}
