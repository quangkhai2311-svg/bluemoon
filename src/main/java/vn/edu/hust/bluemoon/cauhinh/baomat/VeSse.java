package vn.edu.hust.bluemoon.cauhinh.baomat;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Vé dùng một lần (hạn 30 giây) cho kết nối SSE {@code /api/live?ticket=...}, thay vì truyền JWT đầy đủ trên URL
 * (tránh lộ JWT trong access log của Nginx và lịch sử trình duyệt). Khi chạy cụm thì lưu chung trên Redis bằng GETDEL.
 */
@Component
public class VeSse {

    private static final Logger log = LoggerFactory.getLogger(VeSse.class);
    private static final Duration HAN_VE = Duration.ofSeconds(30);
    private static final String TIEN_TO = "bluemoon:sse-ve:";

    private final StringRedisTemplate redis;
    private final Clock clock;
    private final Cache<String, JwtService.ThongTinToken> cucBo = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(HAN_VE)
            .build();

    public VeSse(@Value("${bluemoon.redis.enabled:false}") boolean nhieuMay,
                 StringRedisTemplate redis, Clock clock) {
        this.redis = nhieuMay ? redis : null;
        this.clock = clock;
    }

    public String capVe(String tenDangNhap, long phienBan, long hetHanGiay) {
        String ma = UUID.randomUUID().toString();
        JwtService.ThongTinToken thongTin = new JwtService.ThongTinToken(tenDangNhap, phienBan, hetHanGiay);
        if (redis != null) {
            try {
                redis.opsForValue().set(TIEN_TO + ma, maHoa(thongTin), HAN_VE);
                return ma;
            } catch (RuntimeException e) {
                log.warn("Redis lỗi khi cấp vé SSE, tạm dùng bộ nhớ cục bộ: {}", e.getMessage());
            }
        }
        cucBo.put(ma, thongTin);
        return ma;
    }

    /** Đổi vé một lần rồi hủy ngay; hết hạn hoặc không hợp lệ trả rỗng. */
    public Optional<JwtService.ThongTinToken> doiVe(String ma) {
        if (ma == null || ma.isBlank() || ma.length() > 64) return Optional.empty();
        JwtService.ThongTinToken thongTin = null;
        if (redis != null) {
            try {
                String raw = redis.opsForValue().getAndDelete(TIEN_TO + ma);
                if (raw != null) thongTin = giaiMa(raw);
            } catch (RuntimeException e) {
                log.warn("Redis lỗi khi đổi vé SSE: {}", e.getMessage());
            }
        }
        if (thongTin == null) {
            thongTin = cucBo.asMap().remove(ma);
        }
        if (thongTin == null || thongTin.hetHanGiay() <= Instant.now(clock).getEpochSecond()) {
            return Optional.empty();
        }
        return Optional.of(thongTin);
    }

    private static String maHoa(JwtService.ThongTinToken thongTin) {
        return thongTin.phienBan() + "|" + thongTin.hetHanGiay() + "|" + thongTin.tenDangNhap();
    }

    private static JwtService.ThongTinToken giaiMa(String raw) {
        String[] p = raw.split("\\|", 3);
        if (p.length != 3) return null;
        try {
            return new JwtService.ThongTinToken(p[2], Long.parseLong(p[0]), Long.parseLong(p[1]));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
