package vn.edu.hust.bluemoon.cauhinh.baomat;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/**
 * Tạo và xác thực JWT chuẩn HS256 (không dùng khóa mặc định cứng trong mã nguồn).
 * - Nếu cấu hình BLUEMOON_JWT_SECRET: bắt buộc tối thiểu 32 byte (256-bit).
 * - Nếu chạy nhiều máy chủ (bluemoon.redis.enabled=true) mà thiếu BLUEMOON_JWT_SECRET: từ chối khởi động (fail-closed).
 * - Nếu chạy thử 1 máy và không đặt secret: tự sinh khóa ngẫu nhiên 256-bit bằng SecureRandom cho mỗi lần chạy.
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    private static final int DO_DAI_KHOA_TOI_THIEU = 32;
    private static final String HEADER_B64 = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final byte[] secret;
    private final long hetHanGiay;
    private final Clock clock;
    private final ObjectMapper mapper;

    public JwtService(
            @Value("${bluemoon.jwt.secret:}") String secretConfig,
            @Value("${bluemoon.jwt.het-han-phut:60}") long hetHanPhut,
            @Value("${bluemoon.redis.enabled:false}") boolean cheDoPhanTan,
            Clock clock,
            ObjectMapper mapper) {
        this.secret = khoiTaoKhoa(secretConfig, cheDoPhanTan);
        this.hetHanGiay = hetHanPhut * 60;
        this.clock = clock;
        this.mapper = mapper;
    }

    private static byte[] khoiTaoKhoa(String secretConfig, boolean cheDoPhanTan) {
        if (secretConfig == null || secretConfig.isBlank()) {
            if (cheDoPhanTan) {
                throw new IllegalStateException(
                        "Bắt buộc đặt biến môi trường BLUEMOON_JWT_SECRET (>= 32 ký tự) khi chạy nhiều máy chủ!");
            }
            byte[] ngauNhien = new byte[32];
            new SecureRandom().nextBytes(ngauNhien);
            log.warn("Chưa đặt BLUEMOON_JWT_SECRET — đã tự sinh khóa JWT ngẫu nhiên 256-bit cho phiên chạy thử này.");
            return ngauNhien;
        }
        byte[] bytes = secretConfig.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < DO_DAI_KHOA_TOI_THIEU) {
            throw new IllegalStateException("BLUEMOON_JWT_SECRET quá yếu: cần tối thiểu 32 byte (256-bit).");
        }
        return bytes;
    }

    public String taoToken(String tenDangNhap, Long phienBan) {
        long now = Instant.now(clock).getEpochSecond();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", tenDangNhap);
        payload.put("ver", phienBan == null ? 0L : phienBan);
        payload.put("iat", now);
        payload.put("exp", now + hetHanGiay);
        try {
            String bodyB64 = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mapper.writeValueAsBytes(payload));
            String data = HEADER_B64 + "." + bodyB64;
            return data + "." + ky(data);
        } catch (Exception e) {
            throw new IllegalStateException("Không thể tạo JWT", e);
        }
    }

    public Optional<ThongTinToken> xacThuc(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        String[] parts = token.split("\\.", -1);
        if (parts.length != 3 || !HEADER_B64.equals(parts[0])) return Optional.empty();
        String data = parts[0] + "." + parts[1];
        String expectedSig = ky(data);
        if (!MessageDigest.isEqual(expectedSig.getBytes(StandardCharsets.UTF_8),
                parts[2].getBytes(StandardCharsets.UTF_8))) {
            return Optional.empty();
        }
        try {
            byte[] json = Base64.getUrlDecoder().decode(parts[1]);
            @SuppressWarnings("unchecked")
            Map<String, Object> map = mapper.readValue(json, Map.class);
            String sub = (String) map.get("sub");
            Number exp = (Number) map.get("exp");
            Number ver = (Number) map.get("ver");
            long now = Instant.now(clock).getEpochSecond();
            if (sub == null || exp == null || exp.longValue() <= now) {
                return Optional.empty();
            }
            return Optional.of(new ThongTinToken(sub, ver == null ? 0L : ver.longValue(), exp.longValue()));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private String ky(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            byte[] sig = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(sig);
        } catch (Exception e) {
            throw new IllegalStateException("Không thể ký JWT", e);
        }
    }

    public record ThongTinToken(String tenDangNhap, long phienBan, long hetHanGiay) {}
}
