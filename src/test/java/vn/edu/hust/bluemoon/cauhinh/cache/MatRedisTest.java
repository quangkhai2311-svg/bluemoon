package vn.edu.hust.bluemoon.cauhinh.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.data.redis.RedisConnectionFailureException;

/** Mất Redis thì cụm vẫn đọc được từ CSDL và vẫn xóa được cache trong RAM. */
class MatRedisTest {

    @Test
    void docVaXoaVanChay() {
        var loi = new RedisConnectionFailureException("mất Redis");
        Cache l2 = mock(Cache.class);
        when(l2.get(any())).thenThrow(loi);
        doThrow(loi).when(l2).put(any(), any());
        var dotMat = new RedisCacheConfig.DotChung() {
            @Override
            public String hienTai() {
                throw loi;
            }

            @Override
            public void sangDotMoi(Object key) {
                throw loi;
            }
        };
        var dotCon = new RedisCacheConfig.DotChung() {
            @Override
            public String hienTai() {
                return "đợt";
            }

            @Override
            public void sangDotMoi(Object key) {
                throw loi;
            }
        };
        kiemTra(l2, dotMat);
        kiemTra(l2, dotCon);
    }

    private static void kiemTra(Cache l2, RedisCacheConfig.DotChung dot) {
        var cache = new RedisCacheConfig.CacheHaiTang("quyen",
                CacheConfig.taoCaffeineCache("quyen", 10, Duration.ofMinutes(5), Duration.ZERO, Duration.ofMinutes(2)),
                l2, dot);
        var soLanDocDb = new AtomicInteger();

        assertThat(cache.get("an")).isNull();
        assertThat(cache.<Integer>get("an", soLanDocDb::incrementAndGet)).isEqualTo(1);
        assertThat(cache.<Integer>get("an", soLanDocDb::incrementAndGet)).as("vẫn dùng được RAM").isEqualTo(1);
        cache.evict("an");
        assertThat(cache.<Integer>get("an", soLanDocDb::incrementAndGet)).isEqualTo(2);
        cache.clear();
        assertThat(cache.<Integer>get("an", soLanDocDb::incrementAndGet)).isEqualTo(3);
    }
}
