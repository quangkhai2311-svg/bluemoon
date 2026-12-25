package vn.edu.hust.bluemoon.cauhinh;

import io.lettuce.core.ClientOptions.DisconnectedBehavior;
import io.lettuce.core.resource.Delay;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.data.redis.autoconfigure.ClientResourcesBuilderCustomizer;
import org.springframework.boot.data.redis.autoconfigure.LettuceClientOptionsBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Redis chỉ là phần phụ trợ: mất nó thì mọi nơi dùng đều có đường khác, nên phải biết ngay thay vì đứng chờ. */
@Configuration
@ConditionalOnProperty(name = "bluemoon.redis.enabled", havingValue = "true")
public class RedisConfig {

    /** Mặc định Lettuce giữ lệnh chờ nối lại tới hết giờ (2 giây mỗi lệnh), làm mỗi lần ghi chậm 4 đến 6 giây khi Redis chết. */
    @Bean
    LettuceClientOptionsBuilderCustomizer dutThiBaoLoiNgay() {
        return b -> b.disconnectedBehavior(DisconnectedBehavior.REJECT_COMMANDS);
    }

    /** Thử lại ngay rồi giãn dần tới 1 giây. Mặc định giãn tới 30 giây: Redis đã sống lại mà lệnh xóa cache bị lỡ vẫn chưa gửi bù được. */
    @Bean
    ClientResourcesBuilderCustomizer noiLaiSom() {
        return b -> b.reconnectDelay(Delay.exponential(Duration.ofMillis(1), Duration.ofSeconds(1), 2, TimeUnit.MILLISECONDS));
    }
}
