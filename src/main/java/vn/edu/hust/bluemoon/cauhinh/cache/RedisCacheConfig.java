package vn.edu.hust.bluemoon.cauhinh.cache;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
 * Mỗi mục trên L2 nằm trong một đợt. Xóa là chuyển cả cụm sang đợt mới, xem {@link DotChung}.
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
        // Bật immediateWrites() để lệnh ghi L2 hoàn tất trước khi trả về (Spring Data Redis 4 mặc định ghi bất đồng bộ)
        RedisCacheWriter writer = RedisCacheWriter.create(factory, RedisCacheWriter.RedisCacheWriterConfigurer::immediateWrites);
        RedisCacheManager l2Manager = RedisCacheManager.builder(writer)
                .cacheDefaults(macDinh)
                .withInitialCacheConfigurations(khaiBao.stream().collect(
                        Collectors.toMap(KhaiBaoCache::ten, k -> macDinh.entryTtl(k.motMay().ghi()))))
                .build();
        l2Manager.initializeCaches();

        // L1 Caffeine TTL ngắn có Jitter + Idle TTL; L2 Redis TTL dài
        Map<String, CacheHaiTang> caches = khaiBao.stream().collect(Collectors.toMap(KhaiBaoCache::ten,
                k -> new CacheHaiTang(k.ten(), CacheConfig.taoCaffeineCache(k, k.l1()), l2Manager.getCache(k.ten()),
                        new DotTrenRedis(k.ten(), redis))));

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

    /**
     * Mã đợt của một cache, chung cho cả cụm và nằm trong khóa của mọi mục L2.
     * Máy đọc CSDL trước khi có lệnh xóa thì cất giá trị vào đợt cũ, nơi không ai đọc nữa, nên không cần khóa giữa các máy.
     * Mục của đợt cũ tự hết hạn.
     */
    interface DotChung {
        String hienTai();

        /** Chuyển sang đợt mới rồi báo các máy xóa mục này trong L1; "*" là xóa hết. */
        void sangDotMoi(Object key);
    }

    /** Mã là UUID chứ không phải số đếm: Redis đầy bộ nhớ có thể bỏ khóa này, đếm lại từ đầu sẽ trùng đợt cũ. */
    record DotTrenRedis(String ten, StringRedisTemplate redis) implements DotChung {

        private String khoa() {
            return "bluemoon:dot-cache:" + ten;
        }

        @Override
        public String hienTai() {
            String dot = redis.opsForValue().get(khoa());
            if (dot != null) return dot;
            redis.opsForValue().setIfAbsent(khoa(), UUID.randomUUID().toString());
            return redis.opsForValue().get(khoa());
        }

        @Override
        public void sangDotMoi(Object key) {
            redis.opsForValue().set(khoa(), UUID.randomUUID().toString());
            redis.convertAndSend(KENH_XOA_CACHE, ten + "|" + key);
        }
    }

    /** Cache 2 tầng: L1 Caffeine (nhanh, TTL ngắn) → L2 Redis (dùng chung cụm, TTL dài) → DB (single-flight). */
    static final class CacheHaiTang implements Cache {
        private final String name;
        private final CaffeineCache l1;
        private final Cache l2;
        private final DotChung dotChung;
        private final ConcurrentHashMap<Object, Object> khoaTheoKey = new ConcurrentHashMap<>();
        /** Tăng ở mỗi lần xóa L1; giá trị lấy từ trước lần xóa thì không được giữ lại trong L1. */
        private final AtomicLong soLanXoa = new AtomicLong();

        CacheHaiTang(String name, CaffeineCache l1, Cache l2, DotChung dotChung) {
            this.name = name;
            this.l1 = l1;
            this.l2 = l2;
            this.dotChung = dotChung;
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
            long truoc = soLanXoa.get();
            v = docL2(dotHienTai(), key);
            if (v != null) giuL1(key, v.get(), truoc);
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
                    // Ghi lại số lần xóa và đợt TRƯỚC khi đọc, để nhận ra lệnh xóa chen vào giữa
                    long truoc = soLanXoa.get();
                    String dot = dotHienTai();
                    v = docL2(dot, key);
                    if (v != null) {
                        giuL1(key, v.get(), truoc);
                        return (T) v.get();
                    }
                    T val;
                    try {
                        val = valueLoader.call();
                    } catch (Exception ex) {
                        throw new ValueRetrievalException(key, valueLoader, ex);
                    }
                    if (val != null) {
                        ghiL2(dot, key, val);
                        giuL1(key, val, truoc);
                    }
                    return val;
                }
            } finally {
                khoaTheoKey.remove(key, lock);
            }
        }

        /** Không biết giá trị được đọc từ lúc nào nên không chống được lệnh xóa chen vào: dùng {@code @Cacheable(sync = true)}. */
        @Override
        public void put(Object key, Object value) {
            if (value == null) {
                l1.evict(key);
                return;
            }
            ghiL2(dotHienTai(), key, value);
            l1.put(key, value);
        }

        @Override
        public void evict(Object key) {
            xoaCaCum(key, () -> xoaL1Key(key));
        }

        @Override
        public void clear() {
            xoaCaCum("*", this::xoaL1TatCa);
        }

        /** Xóa L1 trước để có hiệu lực ngay cả khi Redis chậm, và sau khi đổi đợt để bỏ giá trị vừa lấy từ đợt cũ. */
        private void xoaCaCum(Object key, Runnable xoaL1) {
            xoaL1.run();
            try {
                dotChung.sangDotMoi(key);
            } catch (RuntimeException e) {
                // Mục cũ còn trên Redis tối đa bằng thời hạn của cache
                log.error("Không xóa được cache '{}' trên Redis: {}", name, e.getMessage());
            }
            xoaL1.run();
        }

        private void giuL1(Object key, Object value, long truoc) {
            l1.put(key, value);
            if (soLanXoa.get() != truoc) l1.evict(key);
        }

        /** Null khi Redis lỗi: coi như chưa có trong cache và đọc CSDL, để cụm vẫn chạy được khi mất Redis. */
        private String dotHienTai() {
            try {
                return dotChung.hienTai();
            } catch (RuntimeException e) {
                log.warn("Không đọc được cache '{}' trên Redis: {}", name, e.getMessage());
                return null;
            }
        }

        private ValueWrapper docL2(String dot, Object key) {
            if (dot == null) return null;
            try {
                return l2.get(dot + "|" + key);
            } catch (RuntimeException e) {
                log.warn("Không đọc được cache '{}' trên Redis: {}", name, e.getMessage());
                return null;
            }
        }

        private void ghiL2(String dot, Object key, Object value) {
            if (dot == null) return;
            try {
                l2.put(dot + "|" + key, value);
            } catch (RuntimeException e) {
                log.warn("Không ghi được cache '{}' trên Redis: {}", name, e.getMessage());
            }
        }

        void xoaL1Key(Object key) {
            soLanXoa.incrementAndGet();
            l1.evict(key);
        }

        void xoaL1TatCa() {
            soLanXoa.incrementAndGet();
            l1.clear();
        }
    }
}
