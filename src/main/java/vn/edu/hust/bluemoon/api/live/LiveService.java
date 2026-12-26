package vn.edu.hust.bluemoon.api.live;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen;
import vn.edu.hust.bluemoon.cauhinh.baomat.NguonXacThuc;
import vn.edu.hust.bluemoon.cauhinh.baomat.QuyenChuoi;
import vn.edu.hust.bluemoon.chung.DaLuu;

/**
 * Đẩy sự kiện cập nhật live xuống các trình duyệt React qua Server-Sent Events (SSE).
 * Tầng dữ liệu báo bảng nào vừa được lưu (DaLuu, chỉ sau khi commit), không controller nào phải gọi tay;
 * tầng truyền tải tự chuyển đổi giữa nội bộ (1 server) và Redis Pub/Sub (nhiều server) qua LiveEventBus.
 */
@Service
public class LiveService implements SmartLifecycle {

    /** Dòng chú thích của SSE: trình duyệt bỏ qua, trang không phải tải lại gì. */
    private static final String NHIP = "nhip";
    private static final int TOI_DA_TOAN_HE_THONG = 2000;
    private static final int TOI_DA_MOI_NGUOI = 100;
    private static final long HAN_MAC_DINH_MS = 3_600_000L;
    /** Các bảng chung dùng cho Dashboard tổng quan và kiểm tra phiên của mọi người dùng đã đăng nhập. */
    private static final Set<String> NHOM_CHUNG = Set.of("ALL", "TAI_KHOAN", "VAI_TRO", "CAN_HO", "HO", "NHAN_KHAU");
    private static final Logger log = LoggerFactory.getLogger(LiveService.class);

    private final CopyOnWriteArrayList<KetNoi> ketNoi = new CopyOnWriteArrayList<>();
    private final LiveEventBus eventBus;
    private final NguonXacThuc nguonXacThuc;
    private final Clock clock;
    private volatile boolean dangChay = true;

    public LiveService(@Lazy LiveEventBus eventBus, @Lazy NguonXacThuc nguonXacThuc, Clock clock) {
        this.eventBus = eventBus;
        this.nguonXacThuc = nguonXacThuc;
        this.clock = clock;
    }

    public SseEmitter dangKy() {
        return dangKy(SecurityContextHolder.getContext().getAuthentication());
    }

    public SseEmitter dangKy(Authentication auth) {
        if (!dangChay) {
            SseEmitter ketNoiDaDong = new SseEmitter(0L);
            ketNoiDaDong.complete();
            return ketNoiDaDong;
        }
        String nguoi = auth == null ? null : auth.getName();
        long phienBan = -1L;
        long hetHanGiay = Long.MAX_VALUE;
        long timeoutMs = HAN_MAC_DINH_MS;
        if (auth != null && auth.getDetails() instanceof BoKiemTraQuyen.ThongTinPhienJwt jwt) {
            phienBan = jwt.phienBan();
            hetHanGiay = jwt.hetHanGiay();
            long conMs = (hetHanGiay - Instant.now(clock).getEpochSecond()) * 1000L;
            if (conMs <= 0) {
                SseEmitter ketNoiDaDong = new SseEmitter(0L);
                ketNoiDaDong.complete();
                return ketNoiDaDong;
            }
            timeoutMs = Math.min(conMs, HAN_MAC_DINH_MS);
        }
        Map<String, Integer> quyenDoc = auth == null ? Map.of("*", QuyenChuoi.RWE)
                : QuyenChuoi.tuAuthorities(auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());

        gioiHanKetNoi(nguoi);

        SseEmitter emitter = new SseEmitter(timeoutMs);
        KetNoi kenh = new KetNoi(emitter, nguoi, phienBan, hetHanGiay, quyenDoc);
        emitter.onCompletion(kenh::danhDauDaDongKetNoi);
        emitter.onTimeout(kenh::dongKetNoi);
        emitter.onError(e -> kenh.danhDauDaDongKetNoi());
        try {
            // Gửi sự kiện mở kết nối TRƯỚC khi đưa vào danh sách ketNoi để tránh cap-nhat tới trước ket-noi.
            emitter.send(SseEmitter.event().name("ket-noi").data(Map.of("trangThai", "ok", "thoiDiem", Instant.now(clock).toString())));
            if (dangChay) ketNoi.add(kenh);
            else emitter.complete();
        } catch (IOException e) {
            ketNoi.remove(kenh);
        }
        return emitter;
    }

    private void gioiHanKetNoi(String nguoi) {
        if (nguoi != null) {
            var cuaNguoi = ketNoi.stream().filter(k -> nguoi.equals(k.nguoi)).toList();
            for (int i = 0; i <= cuaNguoi.size() - TOI_DA_MOI_NGUOI; i++) cuaNguoi.get(i).dongKetNoi();
        }
        while (ketNoi.size() >= TOI_DA_TOAN_HE_THONG) {
            try {
                ketNoi.getFirst().dongKetNoi();
            } catch (RuntimeException e) {
                break;
            }
        }
    }

    @EventListener
    public void sauKhiLuu(DaLuu daLuu) {
        daLuu.cacBang().forEach(bang -> bao(bang.toUpperCase(Locale.ROOT)));
    }

    private void bao(String nhom) {
        // Dữ liệu đã lưu xong. Báo cập nhật hỏng thì màn hình khác chậm mới, không được làm hỏng phản hồi của người vừa lưu.
        try {
            eventBus.phatTan(new SuKienLive(nhom));
        } catch (RuntimeException e) {
            log.warn("Không gửi được thông báo cập nhật {}: {}", nhom, e.getMessage());
        }
    }

    public void dayXuongTrinhDuyet(SuKienLive suKien) {
        if (!dangChay) return;
        boolean kiemTraPhien = "TAI_KHOAN".equals(suKien.nhom()) || "VAI_TRO".equals(suKien.nhom());
        Map<String, Object> payload = Map.of(
                "nhom", suKien.nhom(),
                "thoiDiem", Instant.now(clock).toString());
        long giayHienTai = Instant.now(clock).getEpochSecond();
        for (KetNoi kenh : ketNoi) {
            if (!kenh.conHopLe(giayHienTai, kiemTraPhien)) {
                kenh.dongKetNoi();
                continue;
            }
            if (kenh.duocNhan(suKien.nhom())) kenh.them(suKien.nhom(), payload);
        }
    }

    /** Máy khách mất mạng đột ngột thì không ai báo: chỉ khi gửi mới biết. Không có nhịp này, kênh chết nằm lại tới lần sửa dữ liệu sau. */
    @Scheduled(fixedDelayString = "${bluemoon.live.nhip:25s}")
    void guiNhip() {
        if (!dangChay) return;
        long giayHienTai = Instant.now(clock).getEpochSecond();
        for (KetNoi kenh : ketNoi) {
            if (!kenh.conHopLe(giayHienTai, true)) {
                kenh.dongKetNoi();
                continue;
            }
            kenh.them(NHIP, Map.of());
        }
    }

    /** Đóng mọi kết nối SSE trước khi Tomcat bắt đầu graceful shutdown để tránh treo 30s rồi bị SIGKILL. */
    @Override
    public void start() {
        dangChay = true;
    }

    @Override
    public void stop() {
        dangChay = false;
        for (KetNoi kenh : ketNoi) kenh.dongKetNoi();
        ketNoi.clear();
    }

    @Override
    public boolean isRunning() {
        return dangChay;
    }

    @Override
    public int getPhase() {
        return Integer.MAX_VALUE;
    }

    // Mỗi client có tối đa một luồng gửi và một thông báo chờ cho mỗi nhóm.
    // Chỉ giữ khóa lúc xếp/lấy thông báo, không giữ khóa khi ghi mạng.
    private final class KetNoi {
        private final SseEmitter emitter;
        private final String nguoi;
        private final long phienBan;
        private final long hetHanGiay;
        private volatile Map<String, Integer> quyenDoc;
        private final LinkedHashMap<String, Map<String, Object>> choGui = new LinkedHashMap<>();
        private boolean dangGui;
        private volatile boolean daDongKetNoi;

        KetNoi(SseEmitter emitter, String nguoi, long phienBan, long hetHanGiay, Map<String, Integer> quyenDoc) {
            this.emitter = emitter;
            this.nguoi = nguoi;
            this.phienBan = phienBan;
            this.hetHanGiay = hetHanGiay;
            this.quyenDoc = quyenDoc;
        }

        boolean conHopLe(long nayGiay, boolean kiemTraTaiKhoan) {
            if (daDongKetNoi || nayGiay >= hetHanGiay) return false;
            if (!kiemTraTaiKhoan || nguoi == null || phienBan < 0) return true;
            try {
                var taiKhoan = nguonXacThuc.lay(nguoi).orElse(null);
                if (taiKhoan == null || !taiKhoan.hoatDong() || taiKhoan.phienBan() != phienBan) return false;
                quyenDoc = QuyenChuoi.tuAuthorities(taiKhoan.quyen());
                return true;
            } catch (RuntimeException e) {
                return true;
            }
        }

        boolean duocNhan(String nhom) {
            if (NHOM_CHUNG.contains(nhom)) return true;
            return QuyenChuoi.thoaMan(quyenDoc, nhom.toLowerCase(Locale.ROOT) + ":r");
        }

        void danhDauDaDongKetNoi() {
            synchronized (this) {
                daDongKetNoi = true;
                choGui.clear();
            }
            ketNoi.remove(this);
        }

        void dongKetNoi() {
            boolean tuDong;
            synchronized (this) {
                if (daDongKetNoi) return;
                daDongKetNoi = true;
                choGui.clear();
                tuDong = !dangGui;
            }
            ketNoi.remove(this);
            if (tuDong) hoanTat();
        }

        private void hoanTat() {
            try {
                emitter.complete();
            } catch (RuntimeException ignored) {
            }
        }

        synchronized void them(String nhom, Map<String, Object> payload) {
            if (daDongKetNoi) return;
            choGui.put(nhom, payload);
            if (!dangGui) {
                dangGui = true;
                Thread.startVirtualThread(this::gui);
            }
        }

        private void gui() {
            boolean canDongKetNoi = false;
            Throwable loiGui = null;
            try {
                while (true) {
                    Map.Entry<String, Map<String, Object>> suKienDauHang;
                    synchronized (this) {
                        if (daDongKetNoi) {
                            dangGui = false;
                            canDongKetNoi = true;
                            return;
                        }
                        if (choGui.isEmpty()) {
                            dangGui = false;
                            return;
                        }
                        suKienDauHang = choGui.pollFirstEntry();
                    }
                    emitter.send(suKienDauHang.getKey().equals(NHIP) ? SseEmitter.event().comment(NHIP)
                            : SseEmitter.event().name("cap-nhat").data(suKienDauHang.getValue()));
                }
            } catch (IOException | RuntimeException e) {
                synchronized (this) {
                    daDongKetNoi = true;
                    choGui.clear();
                    dangGui = false;
                }
                ketNoi.remove(this);
                loiGui = e;
            } finally {
                if (loiGui != null) {
                    try {
                        emitter.completeWithError(loiGui);
                    } catch (RuntimeException ignored) {
                    }
                } else if (canDongKetNoi) {
                    hoanTat();
                }
            }
        }
    }

    public record SuKienLive(String nhom) {}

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
