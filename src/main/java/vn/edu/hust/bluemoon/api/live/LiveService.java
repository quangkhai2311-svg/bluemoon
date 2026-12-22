package vn.edu.hust.bluemoon.api.live;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Đẩy sự kiện cập nhật live xuống các trình duyệt React qua Server-Sent Events (SSE).
 * Chỉ phát sự kiện sau khi giao dịch CSDL commit thành công (AFTER_COMMIT);
 * tầng truyền tải tự chuyển đổi giữa nội bộ (1 server) và Redis Pub/Sub (nhiều server) qua LiveEventBus.
 */
@Service
public class LiveService {

    private static final Logger log = LoggerFactory.getLogger(LiveService.class);

    private final CopyOnWriteArrayList<KetNoi> ketNoi = new CopyOnWriteArrayList<>();
    private final ApplicationEventPublisher publisher;
    private final LiveEventBus eventBus;

    public LiveService(ApplicationEventPublisher publisher, @Lazy LiveEventBus eventBus) {
        this.publisher = publisher;
        this.eventBus = eventBus;
    }

    public SseEmitter dangKy() {
        SseEmitter emitter = new SseEmitter(0L);
        KetNoi kenh = new KetNoi(emitter);
        ketNoi.add(kenh);
        emitter.onCompletion(() -> ketNoi.remove(kenh));
        emitter.onTimeout(() -> ketNoi.remove(kenh));
        emitter.onError(e -> ketNoi.remove(kenh));
        try {
            emitter.send(SseEmitter.event().name("ket-noi").data(Map.of("trangThai", "ok", "thoiDiem", Instant.now().toString())));
        } catch (IOException e) {
            ketNoi.remove(kenh);
        }
        return emitter;
    }

    public void phat(Class<? extends ThucThe> entityClass, HanhDongLive hanhDong) {
        String nhom = BangEntity.tenBang(entityClass).toUpperCase(Locale.ROOT);
        publisher.publishEvent(new SuKienLive(nhom, hanhDong.name()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void guiXuongTrinhDuyet(SuKienLive sk) {
        // Dữ liệu đã lưu xong. Báo cập nhật hỏng thì màn hình khác chậm mới, không được làm hỏng phản hồi của người vừa lưu.
        try {
            eventBus.phatTan(sk);
        } catch (RuntimeException e) {
            log.warn("Không gửi được thông báo cập nhật {}: {}", sk.nhom(), e.getMessage());
        }
    }

    public void dayXuongTrinhDuyet(SuKienLive sk) {
        Map<String, Object> payload = Map.of(
                "nhom", sk.nhom(),
                "hanhDong", sk.hanhDong(),
                "thoiDiem", Instant.now().toString());
        for (KetNoi kenh : ketNoi) kenh.them(sk.nhom(), payload);
    }

    // Mỗi client có tối đa một luồng gửi và một thông báo chờ cho mỗi nhóm.
    // Chỉ giữ khóa lúc xếp/lấy thông báo, không giữ khóa khi ghi mạng.
    private final class KetNoi {
        private final SseEmitter emitter;
        private final LinkedHashMap<String, Map<String, Object>> choGui = new LinkedHashMap<>();
        private boolean dangGui;

        KetNoi(SseEmitter emitter) {
            this.emitter = emitter;
        }

        synchronized void them(String nhom, Map<String, Object> payload) {
            choGui.put(nhom, payload);
            if (!dangGui) {
                dangGui = true;
                Thread.startVirtualThread(this::gui);
            }
        }

        private void gui() {
            try {
                while (true) {
                    Map<String, Object> payload;
                    synchronized (this) {
                        if (choGui.isEmpty()) {
                            dangGui = false;
                            return;
                        }
                        payload = choGui.pollFirstEntry().getValue();
                    }
                    emitter.send(SseEmitter.event().name("cap-nhat").data(payload));
                }
            } catch (IOException | RuntimeException e) {
                ketNoi.remove(this);
                emitter.completeWithError(e);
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
