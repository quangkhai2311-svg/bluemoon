package vn.edu.hust.bluemoon.api.live;

import java.nio.charset.StandardCharsets;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;

/** Cài đặt LiveEventBus dùng Redis Pub/Sub khi chạy nhiều máy chủ (BLUEMOON_REDIS_ENABLED=true). */
@Component
@ConditionalOnProperty(name = "bluemoon.redis.enabled", havingValue = "true")
public class RedisLiveEventBus implements LiveEventBus {

    public static final String KENH = "bluemoon:live";

    private final StringRedisTemplate redis;

    public RedisLiveEventBus(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void phatTan(LiveService.SuKienLive sk) {
        redis.convertAndSend(KENH, sk.nhom() + "|" + sk.hanhDong());
    }

    @Configuration
    @ConditionalOnProperty(name = "bluemoon.redis.enabled", havingValue = "true")
    static class RedisLiveSubscriberConfig {

        @Bean
        RedisMessageListenerContainer redisLiveListenerContainer(
                RedisConnectionFactory factory, @Lazy LiveService liveService) {
            RedisMessageListenerContainer container = new RedisMessageListenerContainer();
            container.setConnectionFactory(factory);
            MessageListener listener = (message, pattern) -> {
                String body = new String(message.getBody(), StandardCharsets.UTF_8);
                String[] parts = body.split("\\|", 2);
                liveService.dayXuongTrinhDuyet(new LiveService.SuKienLive(
                        parts[0], parts.length > 1 ? parts[1] : "CAP_NHAT"));
            };
            container.addMessageListener(listener, new ChannelTopic(KENH));
            return container;
        }
    }
}
