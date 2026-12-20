package vn.edu.hust.bluemoon.cauhinh;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Tầng trừu tượng Cache: mặc định (1 máy chủ) dùng Caffeine (W-TinyLFU, giới hạn RAM cứng).
 * Khi bluemoon.redis.enabled=true (nhiều máy chủ), RedisCacheConfig tự thay thế bằng RedisCacheManager.
 * Tuyệt đối không cache số dư/công nợ lúc ghi nộp tiền (luôn đọc và khóa trực tiếp trên CSDL).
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
                taoCache(TAI_KHOAN_AUTH, 500, 5, TimeUnit.MINUTES),
                taoCache(TONG_QUAN, 10, 2, TimeUnit.MINUTES)
        ));
        return manager;
    }

    private static CaffeineCache taoCache(String ten, long toiDa, long ttl, TimeUnit donVi) {
        return new CaffeineCache(ten, Caffeine.newBuilder()
                .maximumSize(toiDa)
                .expireAfterWrite(ttl, donVi)
                .recordStats()
                .build());
    }
}
