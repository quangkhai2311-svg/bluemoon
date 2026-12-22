package vn.edu.hust.bluemoon.cauhinh.cache;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 * Tự động kích hoạt khi triển khai nhiều máy chủ (BLUEMOON_REDIS_ENABLED=true):
 * Cache 2 tầng L1 (Caffeine cục bộ TTL ngắn + Jitter, đọc ~0.01ms) + L2 (Redis dùng chung TTL dài),
 * kèm kênh Pub/Sub "bluemoon:cache-evict" để xóa L1 tức thì trên mọi server khi dữ liệu thay đổi.
 */
@Configuration
@ConditionalOnProperty(name = "bluemoon.redis.enabled", havingValue = "true")
public class RedisCacheConfig {

    private static final Logger log = LoggerFactory.getLogger(RedisCacheConfig.class);

    public static final String KENH_XOA_CACHE = "bluemoon:cache-evict";

    @Bean
    public CacheManager redisTwoLevelCacheManager(RedisConnectionFactory factory, StringRedisTemplate redis,
                                                  List<KhaiBaoCache> khaiBao) {
        RedisCacheConfiguration macDinh = RedisCacheConfiguration.defaultCacheConfig()
                .prefixCacheNameWith("bluemoon:")
                .disableCachingNullValues()
                .entryTtl(Duration.ofMinutes(5));
        // Bật immediateWrites() để evict/clear trên L2 hoàn tất đồng bộ trước khi trả về (tránh đọc lại dữ liệu cũ do async write của Spring Data Redis 4)
        RedisCacheWriter writer = RedisCacheWriter.create(factory, RedisCacheWriter.RedisCacheWriterConfigurer::immediateWrites);
        RedisCacheManager l2Manager = RedisCacheManager.builder(writer)
                .cacheDefaults(macDinh)
                .withInitialCacheConfigurations(khaiBao.stream().collect(
                        Collectors.toMap(KhaiBaoCache::ten, k -> macDinh.entryTtl(k.motMay().ghi()))))
                .build();
        l2Manager.initializeCaches();

        // L1 Caffeine TTL ngắn có Jitter + Idle TTL; L2 Redis TTL dài
        Map<String, CacheHaiTang> caches = khaiBao.stream().collect(Collectors.toMap(KhaiBaoCache::ten,
                k -> new CacheHaiTang(k.ten(), CacheConfig.taoCaffeineCache(k, k.l1()), l2Manager.getCache(k.ten()), redis)));

        return new CacheHaiTangManager(caches);
    }

    @Bean
    RedisMessageListenerContainer redisCacheEvictListenerContainer(
            RedisConnectionFactory factory, CacheManager cacheManager) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(factory);
        if (cacheManager instanceof CacheHaiTangManager haiTang) {
            MessageListener listener = (message, pattern) -> {
                String body = new String(message.getBody(), StandardCharsets.UTF_8);
                String[] parts = body.split("\\|", 2);
                String cacheName = parts[0];
                String key = parts.length > 1 ? parts[1] : "*";
                haiTang.xoaCucBoL1(cacheName, key);
            };
            container.addMessageListener(listener, new ChannelTopic(KENH_XOA_CACHE));
        }
        return container;
    }

    static final class CacheHaiTangManager implements CacheManager {
        private final Map<String, CacheHaiTang> caches;

        CacheHaiTangManager(Map<String, CacheHaiTang> caches) {
            this.caches = caches;
        }

        @Override
        public Cache getCache(String name) {
            return caches.get(name);
        }

        @Override
        public Collection<String> getCacheNames() {
            return List.copyOf(caches.keySet());
        }

        void xoaCucBoL1(String cacheName, String key) {
            CacheHaiTang c = caches.get(cacheName);
            if (c == null) return;
            if ("*".equals(key)) c.xoaL1TatCa();
            else c.xoaL1Key(key);
        }
    }

    /** Cache 2 tầng: L1 Caffeine (nhanh, TTL ngắn) → L2 Redis (dùng chung cụm, TTL dài) → DB (single-flight). */
    static final class CacheHaiTang implements Cache {
        private final String name;
        private final CaffeineCache l1;
        private final Cache l2;
        private final StringRedisTemplate redis;
        private final ConcurrentHashMap<Object, Object> khoaTheoKey = new ConcurrentHashMap<>();
        /** Tăng ở mỗi lần xóa; giá trị nạp từ trước lần xóa thì không được giữ lại. */
        private final AtomicLong dotXoa = new AtomicLong();

        CacheHaiTang(String name, CaffeineCache l1, Cache l2, StringRedisTemplate redis) {
            this.name = name;
            this.l1 = l1;
            this.l2 = l2;
            this.redis = redis;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public Object getNativeCache() {
            return l1.getNativeCache();
        }

        @Override
        public ValueWrapper get(Object key) {
            ValueWrapper v = l1.get(key);
            if (v != null) return v;
            v = docL2(key);
            if (v != null) {
                l1.put(key, v.get());
            }
            return v;
        }

        @Override
        public <T> T get(Object key, Class<T> type) {
            ValueWrapper v = get(key);
            return v == null ? null : type.cast(v.get());
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T get(Object key, Callable<T> valueLoader) {
            ValueWrapper v = l1.get(key);
            if (v != null) return (T) v.get();
            // Single-flight theo key trên node hiện tại để chống Cache Stampede xuống L2/DB
            Object lock = khoaTheoKey.computeIfAbsent(key, k -> new Object());
            try {
                synchronized (lock) {
                    v = l1.get(key);
                    if (v != null) return (T) v.get();
                    v = docL2(key);
                    if (v != null) {
                        l1.put(key, v.get());
                        return (T) v.get();
                    }
                    long truoc = dotXoa.get();
                    T val;
                    try {
                        val = valueLoader.call();
                    } catch (Exception ex) {
                        throw new ValueRetrievalException(key, valueLoader, ex);
                    }
                    if (val != null) {
                        ghiL2(() -> l2.put(key, val));
                        l1.put(key, val);
                        if (dotXoa.get() != truoc) {
                            l1.evict(key);
                            ghiL2(() -> l2.evict(key));
                        }
                    }
                    return val;
                }
            } finally {
                khoaTheoKey.remove(key, lock);
            }
        }

        @Override
        public void put(Object key, Object value) {
            if (value == null) {
                l1.evict(key);
                return;
            }
            ghiL2(() -> l2.put(key, value));
            l1.put(key, value);
        }

        @Override
        public void evict(Object key) {
            dotXoa.incrementAndGet();
            l1.evict(key);
            ghiL2(() -> {
                l2.evict(key);
                redis.convertAndSend(KENH_XOA_CACHE, name + "|" + key);
            });
        }

        @Override
        public void clear() {
            dotXoa.incrementAndGet();
            l1.clear();
            ghiL2(() -> {
                l2.clear();
                redis.convertAndSend(KENH_XOA_CACHE, name + "|*");
            });
        }

        /** Redis lỗi thì coi như chưa có trong cache và đọc CSDL, để cụm vẫn chạy được khi mất Redis. */
        private ValueWrapper docL2(Object key) {
            try {
                return l2.get(key);
            } catch (RuntimeException e) {
                log.warn("Không đọc được cache '{}' trên Redis: {}", name, e.getMessage());
                return null;
            }
        }

        /** Xóa hỏng thì mục cũ còn trên Redis tối đa bằng thời hạn của cache. */
        private void ghiL2(Runnable lenh) {
            try {
                lenh.run();
            } catch (RuntimeException e) {
                log.error("Không ghi/xóa được cache '{}' trên Redis: {}", name, e.getMessage());
            }
        }

        void xoaL1Key(Object key) {
            dotXoa.incrementAndGet();
            l1.evict(key);
        }

        void xoaL1TatCa() {
            dotXoa.incrementAndGet();
            l1.clear();
        }
    }
}
