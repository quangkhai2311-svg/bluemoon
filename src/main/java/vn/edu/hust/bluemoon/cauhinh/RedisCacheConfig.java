package vn.edu.hust.bluemoon.cauhinh;

import java.time.Duration;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;

/**
 * Tự động kích hoạt khi triển khai nhiều máy chủ (BLUEMOON_REDIS_ENABLED=true):
 * thay thế Caffeine nội bộ bằng RedisCacheManager dùng chung giữa mọi server Backend.
 */
@Configuration
@ConditionalOnProperty(name = "bluemoon.redis.enabled", havingValue = "true")
public class RedisCacheConfig {

    @Bean
    public CacheManager redisCacheManager(RedisConnectionFactory factory) {
        RedisCacheConfiguration macDinh = RedisCacheConfiguration.defaultCacheConfig()
                .prefixCacheNameWith("bluemoon:")
                .disableCachingNullValues()
                .entryTtl(Duration.ofMinutes(5));
        return RedisCacheManager.builder(factory)
                .cacheDefaults(macDinh)
                .withInitialCacheConfigurations(Map.of(
                        CacheConfig.TAI_KHOAN_AUTH, macDinh.entryTtl(Duration.ofMinutes(5)),
                        CacheConfig.TONG_QUAN, macDinh.entryTtl(Duration.ofMinutes(2))))
                .build();
    }
}
