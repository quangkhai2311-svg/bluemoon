package vn.edu.hust.bluemoon.api.live;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.SubscriptionListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;

/**
 * Cài đặt LiveEventBus dùng Redis Pub/Sub khi chạy nhiều máy chủ (BLUEMOON_REDIS_ENABLED=true).
 * Màn hình nối vào chính máy này được báo thẳng, nên mất Redis thì chỉ màn hình ở máy khác chậm mới.
 */
@Component
@ConditionalOnProperty(name = "bluemoon.redis.enabled", havingValue = "true")
public class RedisLiveEventBus implements LiveEventBus {

    public static final String KENH = "bluemoon:live";
    private static final long NGHI_KHI_LOI_NANO = Duration.ofSeconds(10).toNanos();
    private static final Logger log = LoggerFactory.getLogger(RedisLiveEventBus.class);

    private final String maMay = UUID.randomUUID().toString();
    private final StringRedisTemplate redis;
    private final LiveService liveService;
    private volatile Long loiLuc;

    public RedisLiveEventBus(StringRedisTemplate redis, @Lazy LiveService liveService) {
        this.redis = redis;
        this.liveService = liveService;
    }

    @Override
    public void phatTan(LiveService.SuKienLive suKien) {
        liveService.dayXuongTrinhDuyet(suKien);
        Long luc = loiLuc;
        if (luc != null && System.nanoTime() - luc < NGHI_KHI_LOI_NANO) return;
        try {
            redis.convertAndSend(KENH, maMay + "|" + suKien.nhom());
            loiLuc = null;
        } catch (RuntimeException e) {
            boolean lanDau = loiLuc == null;
            loiLuc = System.nanoTime();
            if (lanDau) log.warn("Redis lỗi, tạm chỉ báo cập nhật cho màn hình ở máy này: {}", e.getMessage());
        }
    }

    private final class Nghe implements MessageListener, SubscriptionListener {

        @Override
        public void onMessage(Message message, byte[] pattern) {
            String[] phan = new String(message.getBody(), StandardCharsets.UTF_8).split("\\|", 2);
            if (phan.length == 2 && !phan[0].equals(maMay)) liveService.dayXuongTrinhDuyet(new LiveService.SuKienLive(phan[1]));
        }

        /** Tin gửi trong lúc không nghe được đã mất, nên bảo màn hình tải lại hết. Lần nghe đầu tiên thì chưa có màn hình nào. */
        @Override
        public void onChannelSubscribed(byte[] channel, long count) {
            loiLuc = null;
            liveService.dayXuongTrinhDuyet(new LiveService.SuKienLive("ALL"));
        }
    }

    @Configuration
    @ConditionalOnProperty(name = "bluemoon.redis.enabled", havingValue = "true")
    static class RedisLiveSubscriberConfig {

        @Bean(destroyMethod = "shutdownNow")
        ExecutorService redisLiveExecutor() {
            return Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "redis-live-sub");
                t.setDaemon(true);
                return t;
            });
        }

        @Bean
        RedisMessageListenerContainer redisLiveListenerContainer(
                RedisConnectionFactory factory, LiveEventBus bus) {
            RedisMessageListenerContainer container = new RedisMessageListenerContainer();
            container.setConnectionFactory(factory);
            container.setTaskExecutor(redisLiveExecutor());
            if (bus instanceof RedisLiveEventBus r) container.addMessageListener(r.new Nghe(), new ChannelTopic(KENH));
            return container;
        }
    }
}
