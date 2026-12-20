package vn.edu.hust.bluemoon.api;

import java.net.InetAddress;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint kiểm tra sức khỏe (Health Check) cho Nginx Load Balancer / Docker / Kubernetes. */
@RestController
@RequestMapping("/api/health")
public class HeThongApiController {

    private final boolean redisEnabled;
    private final String mayChu;

    public HeThongApiController(@Value("${bluemoon.redis.enabled:false}") boolean redisEnabled) {
        this.redisEnabled = redisEnabled;
        String host = "local";
        try {
            host = InetAddress.getLocalHost().getHostName();
        } catch (Exception ignored) {
        }
        this.mayChu = host;
    }

    @GetMapping
    public Map<String, Object> sucKhoe() {
        return Map.of(
                "trangThai", "UP",
                "mayChu", mayChu,
                "cheDoPhanTanRedis", redisEnabled);
    }
}
