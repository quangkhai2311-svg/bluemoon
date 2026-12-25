package vn.edu.hust.bluemoon.api;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint kiểm tra sức khỏe (Health Check) cho Nginx Load Balancer / Docker / Kubernetes. */
@RestController
@RequestMapping("/api/health")
public class HeThongApiController {

    @GetMapping
    public Map<String, Object> sucKhoe() {
        return Map.of("trangThai", "UP");
    }
}
