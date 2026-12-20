package vn.edu.hust.bluemoon.api;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Đẩy sự kiện cập nhật live xuống các trình duyệt React qua Server-Sent Events (SSE).
 * Chỉ phát sự kiện sau khi giao dịch CSDL commit thành công (AFTER_COMMIT);
 * tầng truyền tải tự chuyển đổi giữa nội bộ (1 server) và Redis Pub/Sub (nhiều server) qua LiveEventBus.
 */
@Service
public class LiveService {

    private final CopyOnWriteArrayList<SseEmitter> ketNoi = new CopyOnWriteArrayList<>();
    private final ApplicationEventPublisher publisher;
    private final LiveEventBus eventBus;

    public LiveService(ApplicationEventPublisher publisher, @Lazy LiveEventBus eventBus) {
        this.publisher = publisher;
        this.eventBus = eventBus;
    }

    public SseEmitter dangKy() {
        SseEmitter emitter = new SseEmitter(0L);
        ketNoi.add(emitter);
        emitter.onCompletion(() -> ketNoi.remove(emitter));
        emitter.onTimeout(() -> ketNoi.remove(emitter));
        emitter.onError(e -> ketNoi.remove(emitter));
        try {
            emitter.send(SseEmitter.event().name("ket-noi").data(Map.of("trangThai", "ok", "thoiDiem", Instant.now().toString())));
        } catch (IOException e) {
            ketNoi.remove(emitter);
        }
        return emitter;
    }

    public void phat(String nhom, String hanhDong) {
        publisher.publishEvent(new SuKienLive(nhom, hanhDong));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void guiXuongTrinhDuyet(SuKienLive sk) {
        eventBus.phatTan(sk);
    }

    public void dayXuongTrinhDuyet(SuKienLive sk) {
        Map<String, Object> payload = Map.of(
                "nhom", sk.nhom(),
                "hanhDong", sk.hanhDong(),
                "thoiDiem", Instant.now().toString());
        for (SseEmitter emitter : ketNoi) {
            try {
                emitter.send(SseEmitter.event().name("cap-nhat").data(payload));
            } catch (IOException | IllegalStateException e) {
                ketNoi.remove(emitter);
            }
        }
    }

    public record SuKienLive(String nhom, String hanhDong) {}

    @Component
    @ConditionalOnProperty(name = "bluemoon.redis.enabled", havingValue = "false", matchIfMissing = true)
    static class LocalLiveEventBus implements LiveEventBus {
        private final LiveService liveService;

        LocalLiveEventBus(@Lazy LiveService liveService) {
            this.liveService = liveService;
        }

        @Override
        public void phatTan(SuKienLive suKien) {
            liveService.dayXuongTrinhDuyet(suKien);
        }
    }
}
