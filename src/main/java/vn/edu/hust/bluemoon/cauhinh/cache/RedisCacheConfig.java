package vn.edu.hust.bluemoon.cauhinh.cache;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.SubscriptionListener;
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
    NhipNghe nhipNghe(StringRedisTemplate redis) {
        return new NhipNghe(thongDiep -> redis.convertAndSend(KENH_XOA_CACHE, thongDiep), System::nanoTime);
    }

    @Bean
    public CacheManager redisTwoLevelCacheManager(RedisConnectionFactory factory, StringRedisTemplate redis, NhipNghe nhip,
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
                        Collectors.toMap(KhaiBaoCache::ten, k -> macDinh.entryTtl(k.motMay().sauKhiGhi()))))
                .build();
        l2Manager.initializeCaches();

        // L1 Caffeine TTL ngắn có Jitter + Idle TTL; L2 Redis TTL dài
        Map<String, CacheHaiTang> caches = khaiBao.stream().collect(Collectors.toMap(KhaiBaoCache::ten,
                k -> new CacheHaiTang(k.ten(), CacheConfig.taoCaffeineCache(k, k.l1()), l2Manager.getCache(k.ten()),
                        new DotTrenRedis(k.ten(), redis, nhip))));

        return new CacheHaiTangManager(caches);
    }

    @Bean(destroyMethod = "shutdownNow")
    ExecutorService redisCacheEvictExecutor() {
        return Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "redis-cache-evict");
            t.setDaemon(true);
            return t;
        });
    }

    @Bean
    RedisMessageListenerContainer redisCacheEvictListenerContainer(
            RedisConnectionFactory factory, CacheManager cacheManager, NhipNghe nhip) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(factory);
        // Xử lý tuần tự theo đúng thứ tự FIFO từ Redis để giữ bất biến của NhipNghe và tránh sinh OS thread không giới hạn.
        container.setTaskExecutor(redisCacheEvictExecutor());
        if (cacheManager instanceof CacheHaiTangManager haiTang) {
            container.addMessageListener(new NgheXoaCache(haiTang, nhip), new ChannelTopic(KENH_XOA_CACHE));
        }
        return container;
    }

    record NgheXoaCache(CacheHaiTangManager caches, NhipNghe nhip) implements MessageListener, SubscriptionListener {

        @Override
        public void onMessage(Message message, byte[] pattern) {
            String[] parts = new String(message.getBody(), StandardCharsets.UTF_8).split("\\|", 2);
            if (nhip.laCuaToi(parts[0])) nhip.nghe(Long.parseLong(parts[1]), this::boHet);
            else caches.xoaCucBoL1(parts[0], parts.length > 1 ? parts[1] : "*");
        }

        /** Nghe lại được sau khi đứt kết nối: tin gửi trong lúc đứt đã mất, nên không tin được mục nào đang giữ trong RAM. */
        @Override
        public void onChannelSubscribed(byte[] channel, long count) {
            boHet();
            nhip.dap();
        }

        private void boHet() {
            caches.getCacheNames().forEach(ten -> caches.xoaCucBoL1(ten, "*"));
        }
    }

    static final class CacheHaiTangManager implements CacheManager, DisposableBean {
        private final Map<String, CacheHaiTang> caches;

        CacheHaiTangManager(Map<String, CacheHaiTang> caches) {
            this.caches = caches;
        }

        @Override
        public void destroy() {
            caches.values().forEach(CacheHaiTang::tat);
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

        /** false: có thể đã lỡ lệnh xóa của máy khác, không được tin L1. */
        default boolean conNghe() {
            return true;
        }
    }

    /** Mã là UUID chứ không phải số đếm: Redis đầy bộ nhớ có thể bỏ khóa này, đếm lại từ đầu sẽ trùng đợt cũ. */
    record DotTrenRedis(String ten, StringRedisTemplate redis, NhipNghe nhip) implements DotChung {

        @Override
        public boolean conNghe() {
            return nhip.conNghe();
        }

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
    static final class CacheHaiTang implements Cache, ChotCache.Co {

        static final Duration NGHI_GUI_LAI = Duration.ofSeconds(1);
        private final String name;
        private final CacheConfig.CacheMotTang l1;
        private final Cache l2;
        private final DotChung dotChung;
        /** Khóa chưa xóa được trên Redis → dấu của lần xóa mới nhất, để gửi bù xong không gạch nhầm một lần xóa đến sau. */
        private final ConcurrentHashMap<Object, Object> choXoaLai = new ConcurrentHashMap<>();
        private final AtomicBoolean dangGuiLai = new AtomicBoolean();
        private volatile boolean daTat;
        private volatile Thread luongGuiLai;

        CacheHaiTang(String name, CacheConfig.CacheMotTang l1, Cache l2, DotChung dotChung) {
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
        public ChotCache chot() {
            return l1.chot();
        }

        @Override
        public ValueWrapper get(Object key) {
            if (chot().dangGhi(key) || !dotChung.conNghe()) return null;
            ValueWrapper v = l1.get(key);
            if (v != null) return v;
            long truoc = chot().dot();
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
        public <T> T get(Object key, Callable<T> nguon) {
            if (!dotChung.conNghe()) {
                try {
                    return nguon.call();
                } catch (Exception e) {
                    throw new ValueRetrievalException(key, nguon, e);
                }
            }
            return chot().lay(key, () -> l1.get(key), nguon, () -> {
                // Lấy đợt TRƯỚC khi đọc, để nhận ra lệnh xóa chen vào giữa
                long truoc = chot().dot();
                String dot = dotHienTai();
                ValueWrapper v = docL2(dot, key);
                if (v != null) {
                    giuL1(key, v.get(), truoc);
                    return (T) v.get();
                }
                var moi = chot().nap(nguon);
                if (moi.giaTri() != null && moi.duocLuu()) {
                    // Không ghi lên L2 nếu đã có lệnh ghi/xóa cục bộ hoặc đang còn lệnh xóa chưa gửi được lên Redis.
                    if (chot().conHopLe(truoc, key) && choXoaLai.isEmpty()) ghiL2(dot, key, moi.giaTri());
                    giuL1(key, moi.giaTri(), truoc);
                }
                return moi.giaTri();
            });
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
                log.error("Không xóa được cache '{}' trên Redis, sẽ gửi lại: {}", name, e.getMessage());
                henXoaLai(key);
            }
            xoaL1.run();
        }

        /**
         * Lệnh xóa bị lỡ không được bỏ qua: máy khác vẫn giữ mục cũ, chẳng hạn tài khoản vừa bị khóa vẫn dùng được cho tới khi cache hết hạn.
         * Gửi lại cho tới khi Redis nhận. Máy này tắt trước lúc đó thì các máy khác chờ hết hạn cache.
         */
        private void henXoaLai(Object key) {
            if (daTat) return;
            choXoaLai.put(key, new Object());
            if (dangGuiLai.compareAndSet(false, true)) {
                luongGuiLai = Thread.ofVirtual().name("xoa-cache-lai-" + name).start(this::guiLai);
            }
        }

        void tat() {
            daTat = true;
            choXoaLai.clear();
            Thread t = luongGuiLai;
            if (t != null) t.interrupt();
        }

        private void guiLai() {
            do {
                try {
                    while (!daTat && !choXoaLai.isEmpty()) {
                        Thread.sleep(NGHI_GUI_LAI);
                        if (daTat) return;
                        for (var mucChoXoa : Map.copyOf(choXoaLai).entrySet()) {
                            if (daTat) return;
                            dotChung.sangDotMoi(mucChoXoa.getKey());
                            choXoaLai.remove(mucChoXoa.getKey(), mucChoXoa.getValue());
                        }
                        log.info("Đã xóa bù cache '{}' trên Redis", name);
                    }
                } catch (RuntimeException e) {
                    if (daTat) return;
                    log.debug("Redis vẫn lỗi, chưa xóa bù được cache '{}': {}", name, e.getMessage());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } finally {
                    dangGuiLai.set(false);
                }
            } while (!daTat && !choXoaLai.isEmpty() && dangGuiLai.compareAndSet(false, true));
        }

        private void giuL1(Object key, Object value, long truoc) {
            chot().luuNeuConHopLe(truoc, key, () -> l1.put(key, value));
        }

        /** Null khi Redis lỗi: coi như chưa có trong cache và đọc CSDL, để cụm vẫn chạy được khi mất Redis. */
        private String dotHienTai() {
            // Còn lệnh xóa chưa gửi được thì mục trên Redis có thể đã cũ.
            if (!choXoaLai.isEmpty()) return null;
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
            l1.evict(key);
        }

        void xoaL1TatCa() {
            l1.clear();
        }
    }
}
