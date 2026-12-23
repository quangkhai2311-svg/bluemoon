package vn.edu.hust.bluemoon.cauhinh.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.concurrent.ConcurrentMapCache;

/** Thu hồi quyền đúng lúc cache đang nạp: giá trị cũ không được nằm lại tới hết hạn. */
class XoaCacheKhiDangNapTest {

    private static Cache motTang() {
        return CacheConfig.taoCaffeineCache("quyen", 10, Duration.ofMinutes(5), Duration.ZERO, Duration.ofMinutes(2));
    }

    private static Cache haiTang() {
        return new RedisCacheConfig.CacheHaiTang("quyen",
                CacheConfig.taoCaffeineCache("quyen", 10, Duration.ofMinutes(5), Duration.ZERO, Duration.ofMinutes(2)),
                new ConcurrentMapCache("l2"), new RedisCacheConfig.DotChung() {
                    private final AtomicInteger dot = new AtomicInteger();

                    @Override
                    public String hienTai() {
                        return dot.toString();
                    }

                    @Override
                    public void sangDotMoi(Object key) {
                        dot.incrementAndGet();
                    }
                });
    }

    /** Luồng nạp đã đọc giá trị cũ, chưa kịp cất thì có lệnh xóa. Không chờ lệnh xóa vì xóa một mục phải đợi nạp xong. */
    private static void xoaGiuaLucNap(Cache cache, BiConsumer<Cache, String> xoa) throws Exception {
        var daDoc = new CountDownLatch(1);
        var tha = new CountDownLatch(1);
        var nap = Thread.ofPlatform().start(() -> cache.get("an", () -> {
            daDoc.countDown();
            tha.await(5, TimeUnit.SECONDS);
            return "quyền cũ";
        }));
        assertThat(daDoc.await(5, TimeUnit.SECONDS)).isTrue();
        var xoaXong = Thread.ofPlatform().start(() -> xoa.accept(cache, "an"));
        xoaXong.join(300);
        tha.countDown();
        nap.join(5000);
        xoaXong.join(5000);
        assertThat(cache.get("an")).isNull();
        assertThat(cache.<String>get("an", () -> "quyền mới")).isEqualTo("quyền mới");
        assertThat(cache.get("an", String.class)).as("không có lệnh xóa thì vẫn giữ").isEqualTo("quyền mới");
    }

    @Test
    void motMayChu() throws Exception {
        xoaGiuaLucNap(motTang(), (c, k) -> c.clear());
        xoaGiuaLucNap(motTang(), Cache::evict);
    }

    @Test
    void haiTangRedis() throws Exception {
        xoaGiuaLucNap(haiTang(), (c, k) -> c.clear());
        xoaGiuaLucNap(haiTang(), Cache::evict);
    }
}
