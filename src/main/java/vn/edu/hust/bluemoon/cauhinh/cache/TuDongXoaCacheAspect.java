package vn.edu.hust.bluemoon.cauhinh.cache;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.HanhDongDb;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Tự xóa cache sau khi ghi CSDL qua DbGateway, theo luật mà từng module khai báo trong {@link KhaiBaoCache#xoaKhi()}.
 * Tầng Service không cần gọi cache thủ công. Lệnh xóa trong giao dịch chờ đến sau COMMIT và gom trùng.
 */
@Aspect
@Component
public class TuDongXoaCacheAspect {

    private static final Object KHOA_TAI_NGUYEN_TX = new Object();

    private final CacheManager cacheManager;
    private final List<KhaiBaoCache> khaiBao;

    public TuDongXoaCacheAspect(CacheManager cacheManager, List<KhaiBaoCache> khaiBao) {
        this.khaiBao = khaiBao;
        this.cacheManager = cacheManager;
    }

    @EventListener
    public void sauKhiKhoaVaGhi(DbGateway.DaCapNhat thayDoi) {
        lenLichTheoThayDoi(thayDoi.bang(), Optional.of(thayDoi.dong()));
    }

    @AfterReturning(pointcut = "execution(* vn.edu.hust.bluemoon.cauhinh.db.DbGateway.ghi(..)) && args(entityClass, ..)", returning = "ketQua")
    public void sauKhiGhi(Class<? extends ThucThe> entityClass, Object ketQua) {
        lenLichTheoThayDoi(entityClass, ketQua);
    }

    @AfterReturning(pointcut = "execution(* vn.edu.hust.bluemoon.cauhinh.db.DbGateway.khoaDeGhi(..)) && args(entityClass, ..)", returning = "ketQua")
    public void sauKhiKhoaDeGhi(Class<? extends ThucThe> entityClass, Object ketQua) {
        lenLichTheoThayDoi(entityClass, ketQua);
    }

    @AfterReturning(pointcut = "execution(* vn.edu.hust.bluemoon.cauhinh.db.DbGateway.ghiCaNhan(..)) && args(entityClass, ..)", returning = "ketQua")
    public void sauKhiGhiCaNhan(Class<? extends ThucThe> entityClass, Object ketQua) {
        lenLichTheoThayDoi(entityClass, ketQua);
    }

    @AfterReturning(pointcut = "execution(* vn.edu.hust.bluemoon.cauhinh.db.DbGateway.thucThi(..)) && args(entityClass, hanhDong, ..)", returning = "ketQua")
    public void sauKhiThucThi(Class<? extends ThucThe> entityClass, HanhDongDb hanhDong, Object ketQua) {
        if (hanhDong == HanhDongDb.W) {
            lenLichTheoThayDoi(entityClass, ketQua);
        }
    }

    private void lenLichTheoThayDoi(Class<? extends ThucThe> entityClass, Object ketQua) {
        boolean laKhoaCapNhat = ketQua instanceof Optional<?>;
        Object doiTuong = laKhoaCapNhat ? ((Optional<?>) ketQua).orElse(null) : ketQua;

        for (KhaiBaoCache k : khaiBao) {
            KhaiBaoCache.LuatXoa luat = k.xoaKhi().get(entityClass);
            String khoa = luat == null ? null : luat.khoa(doiTuong, laKhoaCapNhat);
            if (khoa != null) dangKyXoa(k.ten(), khoa);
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
            if (keys.contains(KhaiBaoCache.TAT_CA)) {
                c.clear();
            } else {
                for (String key : keys) {
                    c.evict(key);
                }
            }
        }
    }
}
