package vn.edu.hust.bluemoon.api.live;

/**
 * Tầng trừu tượng truyền sự kiện SSE Live:
 * - 1 máy chủ: đẩy thẳng tới các SseEmitter trong RAM (LocalLiveEventBus).
 * - Nhiều máy chủ (BLUEMOON_REDIS_ENABLED=true): phát qua Redis Pub/Sub tới mọi server (RedisLiveEventBus).
 */
public interface LiveEventBus {

    void phatTan(LiveService.SuKienLive suKien);
}
