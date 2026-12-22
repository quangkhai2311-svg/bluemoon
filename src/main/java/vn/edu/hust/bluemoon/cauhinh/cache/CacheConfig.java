package vn.edu.hust.bluemoon.cauhinh.cache;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import com.github.benmanes.caffeine.cache.Ticker;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Tầng trừu tượng Cache:
 * - Mặc định (1 máy chủ): Caffeine (W-TinyLFU, giới hạn RAM cứng) với 2 mức hết hạn:
 *   (1) Hard Write TTL + Jitter ngẫu nhiên (chống Cache Avalanche hết hạn đồng loạt),
 *   (2) Idle Access TTL (giải phóng sớm key ít dùng khỏi RAM).
 * - Kết hợp @Cacheable(sync = true) để chống Cache Stampede (single-flight: 1 luồng tải DB).
 * - Khi bluemoon.redis.enabled=true (nhiều máy chủ): RedisCacheConfig kích hoạt Cache 2 tầng
 *   L1 (Caffeine cục bộ TTL ngắn) + L2 (Redis dùng chung TTL dài) + Pub/Sub đồng bộ evict.
 * - Tuyệt đối không cache số dư/công nợ lúc ghi nộp tiền (luôn đọc và khóa trực tiếp trên CSDL).
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String TAI_KHOAN_AUTH = "taiKhoanAuth";
    public static final String TONG_QUAN = "tongQuan";

    @Bean
    @ConditionalOnProperty(name = "bluemoon.redis.enabled", havingValue = "false", matchIfMissing = true)
    public CacheManager caffeineCacheManager() {
        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(
                // TAI_KHOAN_AUTH: Hard TTL = 5 phút + jitter [0..60s], Idle TTL = 2 phút
                taoCaffeineCache(TAI_KHOAN_AUTH, 500, Duration.ofMinutes(5), Duration.ofSeconds(60), Duration.ofMinutes(2)),
                // TONG_QUAN: Hard TTL = 2 phút + jitter [0..30s], Idle TTL = 1 phút
                taoCaffeineCache(TONG_QUAN, 10, Duration.ofMinutes(2), Duration.ofSeconds(30), Duration.ofMinutes(1))
        ));
        return manager;
    }

    /**
     * Tạo CaffeineCache có 2 mức hết hạn (Write TTL + Jitter chống Avalanche & Idle TTL thu hồi RAM sớm).
     * Dùng chung cho cả chế độ 1 server lẫn tầng L1 của chế độ 2 tầng L1+L2 Redis.
     */
    static CaffeineCache taoCaffeineCache(String ten, long toiDa, Duration writeTtl, Duration jitter, Duration idleTtl) {
        return taoCaffeineCache(ten, toiDa, writeTtl, jitter, idleTtl, Ticker.systemTicker());
    }

    private record Muc(Object duLieu, long hanCuoi) {}

    static CaffeineCache taoCaffeineCache(String ten, long toiDa, Duration writeTtl, Duration jitter,
                                           Duration idleTtl, Ticker ticker) {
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
        return new CaffeineCache(ten, cache) {
            private final AtomicLong dotXoa = new AtomicLong();

            /** Caffeine không xóa mục đang nạp dở khi xóa tất cả, nên nạp xong mà có đợt xóa chen vào thì tự bỏ. */
            @Override
            public <T> T get(Object key, Callable<T> valueLoader) {
                long truoc = dotXoa.get();
                T v = super.get(key, valueLoader);
                if (dotXoa.get() != truoc) evict(key);
                return v;
            }

            @Override
            public void clear() {
                dotXoa.incrementAndGet();
                super.clear();
            }

            @Override
            protected Object toStoreValue(Object value) {
                long hanCuoi = ticker.read() + writeTtl.toNanos() + ThreadLocalRandom.current().nextLong(jitterNanos);
                return new Muc(super.toStoreValue(value), hanCuoi);
            }

            @Override
            protected Object fromStoreValue(Object value) {
                return value == null ? null : super.fromStoreValue(((Muc) value).duLieu());
            }
        };
    }
}
