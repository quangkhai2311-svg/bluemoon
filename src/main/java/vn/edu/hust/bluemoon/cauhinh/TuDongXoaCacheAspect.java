package vn.edu.hust.bluemoon.cauhinh;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.edu.hust.bluemoon.taikhoan.TaiKhoan;

/**
 * AOP tự động xóa cache chính xác theo mục bị thay đổi (fine-grained / what-changed) sau khi ghi CSDL qua DbGateway:
 * - Tầng Service viết 100% logic nghiệp vụ thuần túy, không cần gọi cache thủ công.
 * - Sửa/khóa 1 TaiKhoan -> chỉ evict đúng key của tài khoản đó O(1), không xóa cache của người dùng khác (tránh cache stampede trên Redis).
 * - Sửa VaiTro -> clear toàn bộ TAI_KHOAN_AUTH vì nhiều tài khoản có thể dùng chung vai trò đó.
 * - TONG_QUAN -> chỉ xóa khi số lượng thay đổi (INSERT CanHo/Ho/TaiKhoan hoặc thêm/chuyển NhanKhau); UPDATE thuộc tính thường giữ nguyên cache.
 * - Mọi lệnh xóa trong @Transactional đều trì hoãn đến afterCommit và gom trùng trong cùng giao dịch.
 */
@Aspect
@Component
public class TuDongXoaCacheAspect {

    private static final Object KHOA_TAI_NGUYEN_TX = new Object();
    private static final String XOA_TAT_CA = "*";

    private final CacheManager cacheManager;

    public TuDongXoaCacheAspect(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @AfterReturning(pointcut = "execution(* vn.edu.hust.bluemoon.cauhinh.DbGateway.ghi(..)) && args(bang, ..)", returning = "ketQua")
    public void sauKhiGhi(BangDb bang, Object ketQua) {
        lenLichTheoThayDoi(bang, ketQua);
    }

    @AfterReturning(pointcut = "execution(* vn.edu.hust.bluemoon.cauhinh.DbGateway.ghiCaNhan(..))", returning = "ketQua")
    public void sauKhiGhiCaNhan(Object ketQua) {
        lenLichTheoThayDoi(BangDb.TAI_KHOAN, ketQua);
    }

    @AfterReturning(pointcut = "execution(* vn.edu.hust.bluemoon.cauhinh.DbGateway.thucThi(..)) && args(bang, hanhDong, ..)", returning = "ketQua")
    public void sauKhiThucThi(BangDb bang, HanhDongDb hanhDong, Object ketQua) {
        if (hanhDong == HanhDongDb.W) {
            lenLichTheoThayDoi(bang, ketQua);
        }
    }

    private void lenLichTheoThayDoi(BangDb bang, Object ketQua) {
        boolean laKhoaCapNhat = ketQua instanceof Optional<?>;
        Object doiTuong = laKhoaCapNhat ? ((Optional<?>) ketQua).orElse(null) : ketQua;

        switch (bang) {
            case TAI_KHOAN -> {
                if (doiTuong instanceof TaiKhoan tk) {
                    // Xóa chính xác đúng 1 key của tài khoản bị đổi (O(1), không ảnh hưởng user khác)
                    dangKyXoa(CacheConfig.TAI_KHOAN_AUTH, tk.getTenDangNhap().toLowerCase(Locale.ROOT));
                } else {
                    dangKyXoa(CacheConfig.TAI_KHOAN_AUTH, XOA_TAT_CA);
                }
                // Chỉ thêm/xóa tài khoản mới đổi tổng số tài khoản trên Dashboard; cập nhật/khóa thì không đổi count()
                if (!laKhoaCapNhat) {
                    dangKyXoa(CacheConfig.TONG_QUAN, XOA_TAT_CA);
                }
            }
            case VAI_TRO -> dangKyXoa(CacheConfig.TAI_KHOAN_AUTH, XOA_TAT_CA);
            case CAN_HO, HO -> {
                // Chỉ INSERT mới đổi count(); UPDATE diện tích/ghi chú/đại diện giữ nguyên cache TONG_QUAN
                if (!laKhoaCapNhat) {
                    dangKyXoa(CacheConfig.TONG_QUAN, XOA_TAT_CA);
                }
            }
            case NHAN_KHAU -> {
                // Cả thêm mới và chuyển đến/chuyển đi đều có thể đổi countByTrangThai(DANG_O)
                dangKyXoa(CacheConfig.TONG_QUAN, XOA_TAT_CA);
            }
            default -> {
                // Các bảng khác không có cache đọc tương ứng
            }
        }
    }

    private void dangKyXoa(String tenCache, String key) {
        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            @SuppressWarnings("unchecked")
            Map<String, Set<String>> choXoa = (Map<String, Set<String>>) TransactionSynchronizationManager.getResource(KHOA_TAI_NGUYEN_TX);
            if (choXoa == null) {
                Map<String, Set<String>> moi = new LinkedHashMap<>();
                moi.computeIfAbsent(tenCache, k -> new LinkedHashSet<>()).add(key);
                TransactionSynchronizationManager.bindResource(KHOA_TAI_NGUYEN_TX, moi);
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        thucThiXoa(moi);
                    }

                    @Override
                    public void afterCompletion(int status) {
                        if (TransactionSynchronizationManager.hasResource(KHOA_TAI_NGUYEN_TX)) {
                            TransactionSynchronizationManager.unbindResource(KHOA_TAI_NGUYEN_TX);
                        }
                    }
                });
            } else {
                choXoa.computeIfAbsent(tenCache, k -> new LinkedHashSet<>()).add(key);
            }
        } else {
            thucThiXoa(Map.of(tenCache, Set.of(key)));
        }
    }

    private void thucThiXoa(Map<String, Set<String>> dsXoa) {
        for (var entry : dsXoa.entrySet()) {
            Cache c = cacheManager.getCache(entry.getKey());
            if (c == null) continue;
            Set<String> keys = entry.getValue();
            if (keys.contains(XOA_TAT_CA)) {
                c.clear();
            } else {
                for (String key : keys) {
                    c.evict(key);
                }
            }
        }
    }
}
