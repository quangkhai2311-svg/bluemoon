package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen;
import vn.edu.hust.bluemoon.chung.ChiThem;
import vn.edu.hust.bluemoon.chung.CoPhienBan;
import vn.edu.hust.bluemoon.chung.CuaCaNhan;
import vn.edu.hust.bluemoon.chung.KhoaCung;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Hộp đen duy nhất mà service nhìn thấy bên dưới mình. Service nói nó cần gì, còn repository nào trả lời, quyền, khóa,
 * thứ tự khóa, snapshot và xóa cache đều là việc của cổng này:
 * - {@link #hoi} đọc, {@link #tim} lấy một dòng để xem, {@link #lay} và {@link #layDeSua} giữ dòng để sửa hoặc dựa vào,
 *   {@link #them} thêm dòng, {@link #chay} lệnh hàng loạt.
 * - Câu hỏi và lệnh là {@code record} chỉ có dữ liệu ({@link CauHoi}, {@link Lenh}); {@link DanhBaTruyVan} nối chúng với
 *   hàm repository lúc khởi động, nên thêm bảng mới không phải sửa lớp này.
 * Lớp này chỉ xét quyền rồi giao việc: {@link LayDong} tính khóa dòng nào, {@link KhoaDong} khóa, {@link ChayCauHoi} hỏi.
 */
@Component
public class DbGateway {

    private final BoKiemTraQuyen quyen;
    private final EntityManager entityManager;
    private final ApplicationEventPublisher events;
    private final ThuTuKhoa thuTuKhoa;
    private final DanhBaTruyVan danhBa;
    private final ChayCauHoi chayCauHoi;
    private final LayDong layDong;

    DbGateway(BoKiemTraQuyen quyen, EntityManager entityManager, ApplicationEventPublisher events, ThuTuKhoa thuTuKhoa,
              DanhBaTruyVan danhBa, ChayCauHoi chayCauHoi, LayDong layDong) {
        this.thuTuKhoa = thuTuKhoa;
        this.danhBa = danhBa;
        this.chayCauHoi = chayCauHoi;
        this.layDong = layDong;
        this.events = events;
        this.quyen = quyen;
        this.entityManager = entityManager;
    }

    /** Đọc. Trong thao tác ghi thì quyết định dựa vào kết quả được: nếu ai đổi nó trước khi commit, thao tác tự chạy lại. */
    @SuppressWarnings("unchecked")
    public <T> T hoi(CauHoi<T> cauHoi) {
        var c = danhBa.cua(cauHoi);
        return (T) doc(c.bang(), () -> chayCauHoi.chay(c, cauHoi));
    }

    /** Lấy một dòng để xem; không có thì báo 404. */
    public <T extends ThucThe> T tim(Class<T> loai, Long id) {
        KiemTraCuoi.cuaGiaoDich(entityManager, thuTuKhoa);
        return doc(loai, () -> id == null ? Optional.<T>empty() : danhBa.kho(loai).findById(id)).orElseThrow(() -> DaLay.khongTimThay(loai));
    }

    /** Thêm một dòng và có ID ngay. Dòng cha mà nó trỏ tới phải đang được giữ bằng {@link #lay}. */
    @SuppressWarnings("unchecked")
    public <T extends ThucThe> T them(T dongMoi) {
        Class<T> loai = (Class<T>) dongMoi.getClass();
        T kq = ghi(loai, () -> danhBa.kho(loai).save(dongMoi));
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
        return layDong.lay(can);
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
        if (layDong.khoaChaLaDu()) return layDeSua(cha, id);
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

    private static void kiemTraGhi() {
        if (TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            throw new IllegalTransactionStateException("Không thể ghi trong giao dịch chỉ đọc");
        }
    }

    /** Chỉ thêm nhật ký của phiên hiện tại trong giao dịch nghiệp vụ. Không cấp quyền sửa bảng. */
    public void themNhatKy(ChiThem dongMoi) {
        kiemTraGhi();
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalTransactionStateException("Ghi nhật ký cần giao dịch nghiệp vụ");
        }
        if (!quyen.tenNguoiDungHienTai().equals(dongMoi.getNguoiThucHien())) {
            throw new AccessDeniedException("Không được ghi nhật ký thay người khác");
        }
        KiemTraCuoi cuoi = KiemTraCuoi.cuaGiaoDich(entityManager, thuTuKhoa);
        if (cuoi != null) cuoi.xacNhan();
        entityManager.persist(dongMoi);
        events.publishEvent(new DaGhi(dongMoi.getClass(), dongMoi, false));
    }

    /**
     * Phát ngay khi ghi, trong giao dịch.
     * @param dongDuLieu dòng vừa thêm hoặc vừa giữ để sửa, hay kết quả của lệnh hàng loạt
     * @param capNhat    true khi giữ một dòng có sẵn để sửa
     */
    public record DaGhi(Class<? extends ThucThe> bang, Object dongDuLieu, boolean capNhat) {}

    /** Đọc nội bộ trong hàm có {@link DocHeThong}: không xét quyền người dùng, chỉ trả lời câu hỏi đọc. */
    @SuppressWarnings("unchecked")
    public <T> T hoiHeThong(CauHoi<T> cauHoi) {
        if (!BaoVeTruyCapDbAspect.dangDocHeThong()) {
            throw new AccessDeniedException("Đọc nội bộ yêu cầu @DocHeThong");
        }
        var c = danhBa.cua(cauHoi);
        return (T) PhamViDb.trong(PhamViDb.ten(c.bang(), HanhDongDb.R), () -> chayCauHoi.chay(c, cauHoi));
    }

    /** US-018: hỏi về dòng của CHÍNH người đang đăng nhập, không cần quyền đọc cả bảng (chống IDOR). */
    @SuppressWarnings("unchecked")
    public <T> T hoiCaNhan(String tenDangNhap, CauHoi<T> cauHoi) {
        var c = danhBa.cua(cauHoi);
        return (T) caNhan(c.bang(), tenDangNhap, HanhDongDb.R, () -> chayCauHoi.chay(c, cauHoi));
    }

    /** Lấy dòng của chính mình để sửa, không cần quyền ghi cả bảng. */
    public <T extends CuaCaNhan> T layCaNhanDeSua(Class<T> bang, String tenDangNhap, CauHoi<List<Long>> timId) {
        kiemTraGhi();
        return caNhan(bang, tenDangNhap, HanhDongDb.W, () -> layDong.lay(CanDong.canSua(bang, timId))).het(bang).stream()
                .findFirst().orElseThrow(() -> DaLay.khongTimThay(bang));
    }

    <T> T doc(Class<? extends ThucThe> bang, Supplier<T> lenh) {
        return PhamViDb.trong(kiemTraQuyen(bang, HanhDongDb.R), lenh);
    }

    <T> T ghi(Class<? extends ThucThe> bang, Supplier<T> lenh) {
        kiemTraGhi();
        ChayLuatAspect.phaiDaXet();
        KiemTraCuoi cuoi = KiemTraCuoi.cuaGiaoDich(entityManager, thuTuKhoa);
        if (cuoi != null) cuoi.xacNhan();
        return PhamViDb.trong(kiemTraQuyen(bang, HanhDongDb.W), lenh);
    }

    private <T> T caNhan(Class<? extends ThucThe> bang, String tenDangNhap, HanhDongDb hanhDong, Supplier<T> lenh) {
        if (!CuaCaNhan.class.isAssignableFrom(bang)) throw new AccessDeniedException(bang.getSimpleName() + " không phải dữ liệu cá nhân");
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken
                || tenDangNhap == null || !auth.getName().equalsIgnoreCase(tenDangNhap)) {
            throw new AccessDeniedException("DbGateway từ chối: chỉ được thao tác trên tài khoản của chính mình");
        }
        return PhamViDb.trong(PhamViDb.ten(bang, hanhDong), lenh);
    }

    /** Không rõ ai đang hỏi (chưa đăng nhập, luồng không mang theo phiên) cũng bị từ chối như thiếu quyền. */
    private String kiemTraQuyen(Class<? extends ThucThe> entityClass, HanhDongDb hanhDong) {
        String yeuCau = PhamViDb.ten(entityClass, hanhDong);
        if (!quyen.choPhepNhanh(SecurityContextHolder.getContext().getAuthentication(), yeuCau)) {
            throw new AccessDeniedException("DbGateway từ chối: thiếu quyền '" + yeuCau + "'");
        }
        return yeuCau;
    }
}
