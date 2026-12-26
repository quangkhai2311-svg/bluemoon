package vn.edu.hust.bluemoon.cauhinh.cache;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import com.github.benmanes.caffeine.cache.Ticker;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.LongSupplier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Tầng trừu tượng Cache:
 * - Mặc định (1 máy chủ): Caffeine (W-TinyLFU, giới hạn RAM cứng) với 2 mức hết hạn:
 *   (1) Hard Write TTL + Jitter ngẫu nhiên (chống Cache Avalanche hết hạn đồng loạt),
 *   (2) Idle Access TTL (giải phóng sớm key ít dùng khỏi RAM).
 * - Kết hợp @Cacheable(sync = true) để chống Cache Stampede (single-flight: 1 luồng tải DB).
 * - Khi bluemoon.redis.enabled=true (nhiều máy chủ): RedisCacheConfig kích hoạt Cache 2 tầng
 *   L1 (Caffeine cục bộ TTL ngắn) + L2 (Redis dùng chung TTL dài) + Pub/Sub đồng bộ evict.
 * - Từng cache do module sở hữu khai báo bằng KhaiBaoCache.
 * - Tuyệt đối không cache số dư/công nợ lúc ghi nộp tiền (luôn đọc và khóa trực tiếp trên CSDL).
 */
@Configuration
// Cache đứng ngoài giao dịch của chính hàm được cache, nên thấy có giao dịch nghĩa là đang bị gọi từ trong một giao dịch khác.
@EnableCaching(order = Ordered.LOWEST_PRECEDENCE - 1)
public class CacheConfig {

    @Bean
    @ConditionalOnProperty(name = "bluemoon.redis.enabled", havingValue = "false", matchIfMissing = true)
    public CacheManager caffeineCacheManager(List<KhaiBaoCache> khaiBao) {
        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(khaiBao.stream().map(k -> taoCaffeineCache(k, k.motMay())).toList());
        return manager;
    }

    static CacheMotTang taoCaffeineCache(KhaiBaoCache k, KhaiBaoCache.ThoiHan han) {
        return taoCaffeineCache(k.ten(), k.toiDa(), han.sauKhiGhi(), han.lechNgauNhien(), han.sauKhiNghi(), Ticker.systemTicker(), k.bang());
    }

    /**
     * Tạo CaffeineCache có 2 mức hết hạn (Write TTL + Jitter chống Avalanche & Idle TTL thu hồi RAM sớm).
     * Dùng chung cho cả chế độ 1 server lẫn tầng L1 của chế độ 2 tầng L1+L2 Redis.
     */
    static CacheMotTang taoCaffeineCache(String ten, long toiDa, Duration writeTtl, Duration jitter, Duration idleTtl) {
        return taoCaffeineCache(ten, toiDa, writeTtl, jitter, idleTtl, Ticker.systemTicker(), Set.of());
    }

    private record Muc(Object duLieu, long hanCuoi) {}

    static CacheMotTang taoCaffeineCache(String ten, long toiDa, Duration writeTtl, Duration jitter,
                                         Duration idleTtl, Ticker ticker, Set<String> bang) {
        long jitterNanos = Math.max(1L, jitter.toNanos());
        long idleNanos = idleTtl.toNanos();
        // Hạn tuyệt đối đi cùng giá trị để việc đọc chỉ gia hạn thời gian nhàn rỗi.
        var cache = Caffeine.newBuilder().maximumSize(toiDa).ticker(ticker)
                .expireAfter(new Expiry<Object, Object>() {
                    @Override
                    public long expireAfterCreate(Object key, Object value, long now) {
                        return Math.clamp(((Muc) value).hanCuoi() - now, 0L, idleNanos);
                    }

                    @Override
                    public long expireAfterUpdate(Object key, Object value, long now, long remaining) {
                        return expireAfterCreate(key, value, now);
                    }

                    @Override
                    public long expireAfterRead(Object key, Object value, long now, long remaining) {
                        return expireAfterCreate(key, value, now);
                    }
                }).recordStats().build();
        return new CacheMotTang(ten, cache, new ChotCache(ten, bang), () -> ticker.read() + writeTtl.toNanos()
                + ThreadLocalRandom.current().nextLong(jitterNanos));
    }

    /** Cache trong RAM của một máy; mọi lượt đọc và cất đều qua {@link ChotCache}. */
    static final class CacheMotTang extends CaffeineCache implements ChotCache.Co {
        private final ChotCache chot;
        private final LongSupplier hanCuoi;

        private CacheMotTang(String ten, com.github.benmanes.caffeine.cache.Cache<Object, Object> cache, ChotCache chot, LongSupplier hanCuoi) {
            super(ten, cache);
            this.chot = chot;
            this.hanCuoi = hanCuoi;
        }

        @Override
        public ChotCache chot() {
            return chot;
        }

        @Override
        public <T> T get(Object key, Callable<T> nguon) {
            return chot.lay(key, () -> get(key), nguon, () -> {
                long dot = chot.dot();
                var moi = chot.nap(nguon);
                if (moi.duocLuu()) chot.luuNeuConHopLe(dot, key, () -> super.put(key, moi.giaTri()));
                return moi.giaTri();
            });
        }

        @Override
        protected Object lookup(Object key) {
            return chot.dangGhi(key) ? null : super.lookup(key);
        }

        @Override
        public void put(Object key, Object value) {
            chot.luuNeuConHopLe(chot.dot(), key, () -> super.put(key, value));
        }

        @Override
        public void evict(Object key) {
            chot.xoa(() -> super.evict(key));
        }

        @Override
        public void clear() {
            chot.xoa(super::clear);
        }

        @Override
        protected Object toStoreValue(Object value) {
            return new Muc(super.toStoreValue(value), hanCuoi.getAsLong());
        }

        @Override
        protected Object fromStoreValue(Object value) {
            return value == null ? null : super.fromStoreValue(((Muc) value).duLieu());
        }
    }
}
