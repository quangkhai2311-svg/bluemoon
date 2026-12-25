package vn.edu.hust.bluemoon.cauhinh.cache;

import static org.assertj.core.api.Assertions.assertThat;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import vn.edu.hust.bluemoon.cauhinh.cache.CacheConfig;

class ThoiHanCacheTest {
    @Test
    void giaHanKhiDocNhungKhongVuotHanGhi() {
        AtomicLong giay = new AtomicLong();
        var cache = CacheConfig.taoCaffeineCache("test", 10, Duration.ofSeconds(10),
                Duration.ZERO, Duration.ofSeconds(4), () -> Duration.ofSeconds(giay.get()).toNanos(), java.util.Set.of());
        cache.put("lanh", "a");
        assertThat(cache.get("nong", () -> "b")).isEqualTo("b");
        for (long moc : new long[]{3, 6, 9}) {
            giay.set(moc);
            assertThat(cache.get("nong", String.class)).isEqualTo("b");
        }
        assertThat(cache.get("lanh")).isNull();
        giay.set(11);
        assertThat(cache.get("nong")).isNull();
    }
}
