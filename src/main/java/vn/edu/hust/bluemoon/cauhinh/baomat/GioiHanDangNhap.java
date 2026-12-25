package vn.edu.hust.bluemoon.cauhinh.baomat;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

/**
 * Giới hạn số lần đăng nhập theo khóa (IP + tên đăng nhập) trong mỗi phút để chống dò mật khẩu.
 * Mỗi lần thử được đếm trước khi kiểm tra mật khẩu, nên gửi dồn nhiều yêu cầu cùng lúc cũng không vượt được.
 * Chạy nhiều máy thì đếm chung trên Redis. Redis lỗi thì đếm tạm trong RAM từng máy chứ không bỏ giới hạn.
 */
@Component
public class GioiHanDangNhap {

    private static final Logger log = LoggerFactory.getLogger(GioiHanDangNhap.class);
    private static final Duration CUA_SO = Duration.ofMinutes(1);
    /** Tăng và đặt hạn trong một lệnh, để không có khóa nào sót lại mà không hết hạn. */
    private static final RedisScript<Long> TANG = new DefaultRedisScript<>("""
            local n = redis.call('INCR', KEYS[1])
            if n == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end
            return n""", Long.class);

    private final int toiDaMoiPhut;
    private final StringRedisTemplate redis;
    private final Cache<String, AtomicInteger> boDem = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(CUA_SO)
            .build();

    public GioiHanDangNhap(@Value("${bluemoon.bao-mat.gioi-han-dang-nhap-phut:20}") int toiDaMoiPhut,
                           @Value("${bluemoon.redis.enabled:false}") boolean nhieuMay, StringRedisTemplate redis) {
        this.toiDaMoiPhut = Math.max(1, toiDaMoiPhut);
        this.redis = nhieuMay ? redis : null;
    }

    public enum KetQua { CHO_PHEP, VUA_CHAN, DANG_CHAN }

    public int toiDaMoiPhut() {
        return toiDaMoiPhut;
    }

    /** VUA_CHAN chỉ trả về một lần trong mỗi phút, để nơi gọi ghi nhật ký đúng một dòng. */
    public KetQua thu(String khoa) {
        return thuTheoMuc(khoa, toiDaMoiPhut);
    }

    public KetQua thuTheoMuc(String khoa, int toiDa) {
        int muc = Math.max(1, toiDa);
        long lan = dem(khoa);
        if (lan <= muc) return KetQua.CHO_PHEP;
        return lan == muc + 1L ? KetQua.VUA_CHAN : KetQua.DANG_CHAN;
    }

    public void xoa(String khoa) {
        boDem.invalidate(khoa);
        if (redis == null) return;
        try {
            redis.delete(khoaRedis(khoa));
        } catch (RuntimeException e) {
            log.warn("Không xóa được bộ đếm đăng nhập trên Redis: {}", e.getMessage());
        }
    }

    private long dem(String khoa) {
        if (redis != null) {
            try {
                Long lan = redis.execute(TANG, List.of(khoaRedis(khoa)), String.valueOf(CUA_SO.toSeconds()));
                if (lan != null) return lan;
            } catch (RuntimeException e) {
                log.warn("Redis lỗi, tạm đếm đăng nhập trên máy này: {}", e.getMessage());
            }
        }
        return boDem.get(khoa, k -> new AtomicInteger()).incrementAndGet();
    }

    private static String khoaRedis(String khoa) {
        return "bluemoon:dang-nhap:" + khoa;
    }
}
