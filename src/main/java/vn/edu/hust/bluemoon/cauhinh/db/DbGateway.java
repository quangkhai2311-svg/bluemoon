package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import org.hibernate.LockMode;
import org.hibernate.engine.spi.SessionImplementor;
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
import vn.edu.hust.bluemoon.chung.ThucThe;
import vn.edu.hust.bluemoon.taikhoan.entity.NhatKyKiemToan;
import vn.edu.hust.bluemoon.taikhoan.entity.TaiKhoan;

/**
 * Cổng truy cập CSDL, Giao dịch nguyên tử & Khóa tập trung (Unified DB + Lock Gateway):
 * - Mọi lệnh đọc/ghi từ tầng Service đi qua định dạng thống nhất (Entity class, HanhDongDb, lambda).
 * - Cung cấp sẵn khối nguyên tử ({@link #docNguyenTu}, {@link #ghiNguyenTu}), khóa dòng tập trung ({@link #khoaDeGhi},
 *   {@link #khoaVaGhi}) và tùy chỉnh chính sách khóa ({@link KieuKhoa}) để tầng Service thuần logic nghiệp vụ.
 * - Điểm kiểm soát tập trung duy nhất để mở rộng Read Replica, Distributed Lock, Audit Log, Metrics.
 */
@Component
public class DbGateway {

    private static final ThreadLocal<String> PHAM_VI_DA_DUYET = new ThreadLocal<>();
    private static final Map<String, Object> TUY_CHON_KHOA = Map.of("jakarta.persistence.lock.timeout", 3000);

    private final BoKiemTraQuyen quyen;
    private final EntityManager entityManager;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate txDocNguyenTu;
    private final TransactionTemplate txGhiNguyenTu;

    public DbGateway(BoKiemTraQuyen quyen, EntityManager entityManager, PlatformTransactionManager txManager,
                     ApplicationEventPublisher events) {
        this.events = events;
        this.quyen = quyen;
        this.entityManager = entityManager;
        this.txDocNguyenTu = new TransactionTemplate(txManager);
        this.txDocNguyenTu.setReadOnly(true);
        this.txDocNguyenTu.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        this.txGhiNguyenTu = new TransactionTemplate(txManager);
    }

    /** Kiểm tra connection thực, kể cả khi tham gia giao dịch ngoài dùng isolation mặc định. */
    public boolean dungSnapshotGiaoDich() {
        int isolation = entityManager.unwrap(org.hibernate.Session.class)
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

    /** Khóa bi quan cấp dòng (SELECT ... FOR UPDATE, timeout 3s) tập trung qua EntityManager + kiểm tra quyền ghi. */
    public <T extends ThucThe> Optional<T> khoaDeGhi(Class<T> entityClass, Object id) {
        kiemTraGhi();
        return thucThi(entityClass, HanhDongDb.W, () -> timVaKhoa(entityClass, id));
    }

    private static void kiemTraGhi() {
        if (TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            throw new IllegalTransactionStateException("Không thể ghi trong giao dịch chỉ đọc");
        }
    }

    private <T extends ThucThe> Optional<T> timVaKhoa(Class<T> type, Object id) {
        // Hibernate có thể chỉ nâng khóa, giữ nguyên dữ liệu cũ trong cache cấp 1.
        // Tra cứu theo khóa chính để đường đọc lần đầu vẫn chỉ cần một SELECT FOR UPDATE.
        var session = entityManager.unwrap(SessionImplementor.class);
        var context = session.getPersistenceContext();
        var persister = session.getFactory().getMappingMetamodel().getEntityDescriptor(type);
        var entity = context.getEntity(session.generateEntityKey(id, persister));
        if (entity != null) {
            var entry = context.getEntry(entity);
            if (entry != null && entry.getLockMode().lessThan(LockMode.PESSIMISTIC_WRITE)) {
                var old = entry.getLoadedState();
                // refresh sẽ làm mất thay đổi đang chờ ghi trên chính dòng này.
                if (old == null || persister.findDirty(persister.getValues(entity), old, entity, session) != null) {
                    throw new OptimisticLockingFailureException("Cần khóa dòng trước khi thay đổi dữ liệu");
                }
                entityManager.refresh(entity, LockModeType.PESSIMISTIC_WRITE, TUY_CHON_KHOA);
                return Optional.of(type.cast(entity));
            }
        }
        return Optional.ofNullable(entityManager.find(type, id, LockModeType.PESSIMISTIC_WRITE, TUY_CHON_KHOA));
    }

    /** Chỉ thêm nhật ký của phiên hiện tại trong giao dịch nghiệp vụ. Không cấp quyền sửa bảng. */
    public void ghiNhatKy(LocalDateTime luc, String hanhDong, String doiTuong, String chiTiet) {
        kiemTraGhi();
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalTransactionStateException("Ghi nhật ký cần giao dịch nghiệp vụ");
        }
        entityManager.persist(new NhatKyKiemToan(luc, quyen.tenNguoiDungHienTai(), hanhDong, doiTuong, chiTiet));
    }

    public record DaCapNhat(Class<? extends ThucThe> bang, ThucThe dong) {}

    /**
     * Khối nguyên tử khóa + ghi tùy chỉnh chính sách khóa ({@link KieuKhoa}):
     * mở giao dịch, nạp/khóa đúng dòng Entity theo khóa chính, ném ngoại lệ nếu không thấy, rồi thực thi nghiệp vụ.
     */
    public <T extends ThucThe, R> R khoaVaGhi(Class<T> entityClass, Object id, KieuKhoa kieuKhoa,
                                              Supplier<RuntimeException> neuKhongThay, Function<T, R> lenh) {
        return ghiNguyenTu(() -> {
            Optional<T> banGhi = kieuKhoa == KieuKhoa.KHOA_DONG
                    ? khoaDeGhi(entityClass, id)
                    : thucThi(entityClass, HanhDongDb.W, () -> Optional.ofNullable(entityManager.find(entityClass, id)));
            T thucThe = banGhi.orElseThrow(neuKhongThay);
            R ketQua = lenh.apply(thucThe);
            // Lời gọi nội bộ khoaDeGhi / thucThi không đi qua proxy AOP.
            events.publishEvent(new DaCapNhat(entityClass, thucThe));
            return ketQua;
        });
    }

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
    public <T> T docCaNhan(String tenDangNhap, Supplier<T> lenh) {
        return caNhan(tenDangNhap, HanhDongDb.R, lenh);
    }

    public <T> T ghiCaNhan(String tenDangNhap, Supplier<T> lenh) {
        kiemTraGhi();
        return caNhan(tenDangNhap, HanhDongDb.W, lenh);
    }

    private <T> T caNhan(String tenDangNhap, HanhDongDb hanhDong, Supplier<T> lenh) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken
                || tenDangNhap == null || !auth.getName().equalsIgnoreCase(tenDangNhap)) {
            throw new AccessDeniedException("DbGateway từ chối: chỉ được thao tác trên tài khoản của chính mình");
        }
        return trongPhamVi(BangEntity.tenBang(TaiKhoan.class) + ":" + hanhDong.ma(), lenh);
    }

    public <T> T thucThi(Class<? extends ThucThe> entityClass, HanhDongDb hanhDong, Supplier<T> lenh) {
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
