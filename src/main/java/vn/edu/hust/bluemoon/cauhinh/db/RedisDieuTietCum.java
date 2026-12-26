package vn.edu.hust.bluemoon.cauhinh.db;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;

/**
 * Điều tiết deadlock cho cả cụm: báo deadlock qua Pub/Sub, giữ lượt bằng một khóa có hạn trên Redis.
 * Lượt chỉ để giảm va chạm. Khóa hết hạn sớm hay mất Redis thì vẫn đúng, vì khóa dòng của CSDL mới là thứ bảo vệ dữ liệu.
 */
@Component
@ConditionalOnProperty(name = "bluemoon.redis.enabled", havingValue = "true")
class RedisDieuTietCum implements DieuTietCum {

    static final String KENH = "bluemoon:deadlock";
    private static final String KHOA_LUOT = "bluemoon:luot-ghi:";
    /** Dài hơn hạn của một giao dịch (15 giây). Máy giữ lượt bị tắt thì lượt tự nhả sau chừng này. */
    private static final Duration HAN_LUOT = Duration.ofSeconds(20);
    /** Redis vừa lỗi thì tạm không hỏi, để mỗi lần ghi không phải chờ hết giờ kết nối. */
    private static final long NGHI_KHI_LOI_NANO = Duration.ofSeconds(10).toNanos();
    /** Người chờ không gọi lại trong chừng này thì coi như máy đó đã tắt, bỏ khỏi hàng để không chặn người sau. */
    private static final Duration HAN_GIU_CHO = Duration.ofMillis(500);
    /**
     * Ghi tên rồi lấy lượt nếu lượt đang trống và mình đứng đầu. Chạy trọn trong một lệnh nên không ai chen vào giữa.
     * Giờ lấy của Redis, vì đồng hồ các máy có thể lệch nhau.
     * KEYS: lượt, hàng (điểm = lúc đến đã lùi theo ưu tiên), lần gọi cuối. ARGV: thẻ, đã chờ ms, hạn lượt ms, hạn giữ chỗ ms.
     */
    static final String LENH_THU_GIU = """
            local t = redis.call('TIME')
            local nay = tonumber(t[1]) * 1000 + math.floor(tonumber(t[2]) / 1000)
            for _, cu in ipairs(redis.call('ZRANGEBYSCORE', KEYS[3], '-inf', nay - tonumber(ARGV[4]))) do
              redis.call('ZREM', KEYS[2], cu)
              redis.call('ZREM', KEYS[3], cu)
            end
            redis.call('ZADD', KEYS[2], nay - tonumber(ARGV[2]), ARGV[1])
            redis.call('ZADD', KEYS[3], nay, ARGV[1])
            redis.call('PEXPIRE', KEYS[2], ARGV[3])
            redis.call('PEXPIRE', KEYS[3], ARGV[3])
            if redis.call('EXISTS', KEYS[1]) == 1 or redis.call('ZRANGE', KEYS[2], 0, 0)[1] ~= ARGV[1] then return 0 end
            redis.call('SET', KEYS[1], ARGV[1], 'PX', ARGV[3])
            redis.call('ZREM', KEYS[2], ARGV[1])
            redis.call('ZREM', KEYS[3], ARGV[1])
            return 1""";
    /** Chỉ nhả lượt của chính mình, phòng khi lượt đã hết hạn và người khác đang giữ. */
    static final String LENH_NHA = """
            if redis.call('GET', KEYS[1]) == ARGV[1] then return redis.call('DEL', KEYS[1]) end
            return 0""";
    private static final RedisScript<Long> THU_GIU = new DefaultRedisScript<>(LENH_THU_GIU, Long.class);
    private static final RedisScript<Long> NHA = new DefaultRedisScript<>(LENH_NHA, Long.class);
    private static final Logger log = LoggerFactory.getLogger(RedisDieuTietCum.class);

    private final String maMay = UUID.randomUUID().toString();
    private final StringRedisTemplate redis;
    private volatile Long loiLuc;

    RedisDieuTietCum(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void bao(Collection<String> dsBang) {
        if (dangNghi()) return;
        try {
            redis.convertAndSend(KENH, maMay + "|" + String.join(",", dsBang));
        } catch (RuntimeException e) {
            ghiLoi(e);
        }
    }

    /** Ba khóa cùng nằm trong một nhóm băm để script chạy được cả trên Redis Cluster. */
    private static List<String> khoa(String bang) {
        String goc = KHOA_LUOT + "{" + bang + "}";
        return List.of(goc, goc + ":hang", goc + ":nhip");
    }

    @Override
    public DieuTietDeadlock.Luot thuGiu(String bang, String maThe, long daChoMs) {
        if (dangNghi()) return DieuTietDeadlock.KHONG_XEP_HANG;
        List<String> khoa = khoa(bang);
        try {
            Long ketQuaGiu = redis.execute(THU_GIU, khoa, maThe, String.valueOf(daChoMs),
                    String.valueOf(HAN_LUOT.toMillis()), String.valueOf(HAN_GIU_CHO.toMillis()));
            if (ketQuaGiu == null || ketQuaGiu == 0) return null;
        } catch (RuntimeException e) {
            ghiLoi(e);
            return DieuTietDeadlock.KHONG_XEP_HANG;
        }
        return () -> {
            try {
                redis.execute(NHA, khoa.subList(0, 1), maThe);
            } catch (RuntimeException e) {
                ghiLoi(e);
            }
        };
    }

    @Override
    public void thoiCho(String bang, String maThe) {
        if (dangNghi()) return;
        try {
            khoa(bang).subList(1, 3).forEach(k -> redis.opsForZSet().remove(k, maThe));
        } catch (RuntimeException e) {
            ghiLoi(e);
        }
    }

    /** Tin do chính máy này gửi đã được đếm lúc xảy ra nên bỏ qua. */
    void nhanTin(String thongDiep, DieuTietDeadlock dieuTiet) {
        String[] phan = thongDiep.split("\\|", 2);
        if (phan.length == 2 && !phan[0].equals(maMay)) dieuTiet.demDeadlock(List.of(phan[1].split(",")));
    }

    private boolean dangNghi() {
        Long luc = loiLuc;
        return luc != null && System.nanoTime() - luc < NGHI_KHI_LOI_NANO;
    }

    private void ghiLoi(RuntimeException e) {
        loiLuc = System.nanoTime();
        log.warn("Redis lỗi, tạm điều tiết deadlock riêng trên máy này: {}", e.getMessage());
    }

    @Configuration
    @ConditionalOnProperty(name = "bluemoon.redis.enabled", havingValue = "true")
    static class NgheDeadlockConfig {

        @Bean(destroyMethod = "shutdownNow")
        ExecutorService redisDeadlockExecutor() {
            return Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "redis-deadlock-sub");
                t.setDaemon(true);
                return t;
            });
        }

        @Bean
        RedisMessageListenerContainer redisDeadlockListenerContainer(
                RedisConnectionFactory factory, RedisDieuTietCum cum, DieuTietDeadlock dieuTiet) {
            var container = new RedisMessageListenerContainer();
            container.setConnectionFactory(factory);
            container.setTaskExecutor(redisDeadlockExecutor());
            container.addMessageListener((thongDiep, mau) ->
                    cum.nhanTin(new String(thongDiep.getBody(), StandardCharsets.UTF_8), dieuTiet), new ChannelTopic(KENH));
            return container;
        }
    }
}
