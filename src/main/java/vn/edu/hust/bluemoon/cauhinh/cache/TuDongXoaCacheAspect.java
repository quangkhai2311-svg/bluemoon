package vn.edu.hust.bluemoon.cauhinh.cache;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;

/**
 * Giữ cache khớp với CSDL khi ghi qua DbGateway, theo luật mà từng module khai báo trong {@link KhaiBaoCache#xoaKhi()}.
 * Tầng Service không cần gọi cache. Mục liên quan bị {@link ChotCache chặn} ngay khi dòng được giữ để ghi; giao dịch xong mới
 * xóa bản cũ rồi mở lại, còn rollback thì bản cũ vẫn đúng nên chỉ mở lại.
 */
@Component
public class TuDongXoaCacheAspect {

    private static final Logger log = LoggerFactory.getLogger(TuDongXoaCacheAspect.class);
    private final CacheManager cacheManager;
    private final List<KhaiBaoCache> khaiBao;

    public TuDongXoaCacheAspect(CacheManager cacheManager, List<KhaiBaoCache> khaiBao) {
        this.khaiBao = khaiBao;
        this.cacheManager = cacheManager;
    }

    @EventListener
    public void sauKhiGhi(DbGateway.DaGhi thayDoi) {
        for (KhaiBaoCache k : khaiBao) {
            KhaiBaoCache.LuatXoa luat = k.xoaKhi().get(thayDoi.bang());
            String khoa = luat == null ? null : luat.khoa(thayDoi.dongDuLieu(), thayDoi.capNhat());
            Cache cache = khoa == null ? null : cacheManager.getCache(k.ten());
            if (cache == null) continue;
            Muc muc = new Muc(cache, khoa);
            if (TransactionSynchronizationManager.isSynchronizationActive()) cuaGiaoDich().them(muc);
            else muc.xoa();
        }
    }

    private static ChoXoaCache cuaGiaoDich() {
        for (TransactionSynchronization s : TransactionSynchronizationManager.getSynchronizations()) if (s instanceof ChoXoaCache choXoaCache) return choXoaCache;
        ChoXoaCache choXoaCache = new ChoXoaCache();
        TransactionSynchronizationManager.registerSynchronization(choXoaCache);
        return choXoaCache;
    }

    private record Muc(Cache cache, String khoa) {

        void xoa() {
            if (khoa.equals(KhaiBaoCache.TAT_CA)) cache.clear();
            else cache.evict(khoa);
        }

        void chan() {
            if (cache instanceof ChotCache.Co c) c.chot().batDauGhi(khoa);
        }

        void mo() {
            if (cache instanceof ChotCache.Co c) c.chot().ghiXong(khoa);
        }
    }

    private static final class ChoXoaCache implements TransactionSynchronization, Ordered {
        private final Set<Muc> cacMuc = new LinkedHashSet<>();
        private boolean daXuLy;

        @Override
        public int getOrder() {
            // Chạy TRƯỚC BaoDaLuu (SSE/Redis live) để cache L1/L2 được xóa trước khi trình duyệt tải lại.
            return Ordered.HIGHEST_PRECEDENCE;
        }

        void them(Muc muc) {
            if (cacMuc.add(muc)) muc.chan();
        }

        @Override
        public void afterCommit() {
            hoanTat(true);
        }

        /** Khi rollback hoặc không rõ kết quả commit thì dọn chốt (không rõ thì vẫn xóa cache). */
        @Override
        public void afterCompletion(int ketQua) {
            if (!daXuLy) hoanTat(ketQua != STATUS_ROLLED_BACK);
        }

        private void hoanTat(boolean canXoa) {
            daXuLy = true;
            for (Muc muc : cacMuc) {
                try {
                    if (canXoa) muc.xoa();
                } catch (RuntimeException e) {
                    // Một mục lỗi không được làm các mục sau bị chặn mãi
                    log.error("Không xóa được cache '{}' mục '{}'", muc.cache().getName(), muc.khoa(), e);
                } finally {
                    muc.mo();
                }
            }
        }
    }
}
