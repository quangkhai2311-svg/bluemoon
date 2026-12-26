package vn.edu.hust.bluemoon.api.live;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen;
import vn.edu.hust.bluemoon.cauhinh.baomat.VeSse;

@RestController
@RequestMapping("/api/live")
public class LiveController {

    private final LiveService liveService;
    private final VeSse veSse;
    private final Clock clock;

    public LiveController(LiveService liveService, VeSse veSse, Clock clock) {
        this.liveService = liveService;
        this.veSse = veSse;
        this.clock = clock;
    }

    /** Cấp vé dùng một lần (30s) qua Bearer header để EventSource không phải gửi JWT trên query string. */
    @PostMapping("/ticket")
    public Map<String, String> capVe(Authentication auth) {
        long phienBan = 0L;
        long hetHan = Instant.now(clock).getEpochSecond() + 3600L;
        if (auth.getDetails() instanceof BoKiemTraQuyen.ThongTinPhienJwt jwt) {
            phienBan = jwt.phienBan();
            hetHan = jwt.hetHanGiay();
        }
        return Map.of("ticket", veSse.capVe(auth.getName(), phienBan, hetHan));
    }

    @GetMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(Authentication auth) {
        return liveService.dangKy(auth);
    }
}
