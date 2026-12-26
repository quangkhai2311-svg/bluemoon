package vn.edu.hust.bluemoon.cauhinh.cache;

import java.time.Duration;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Máy này có còn nghe được lệnh xóa cache của máy khác không. Pub/Sub không báo khi mất tin, nên mỗi giây máy tự gửi cho mình
 * một nhịp qua đúng kênh đó. Tin trong một kênh tới theo thứ tự, vậy nghe được nhịp gửi lúc t nghĩa là đã nghe đủ mọi lệnh trước t.
 * Quá {@link #HAN} không nghe thấy thì không tin cache trong RAM nữa: đọc CSDL chậm hơn, nhưng thứ đã gửi cho người dùng không rút lại được.
 */
class NhipNghe {

    static final Duration HAN = Duration.ofSeconds(3);

    private final String ten = "@nhip:" + UUID.randomUUID();
    private final Consumer<String> gui;
    private final LongSupplier dongHoNano;
    /** Lúc gửi của nhịp mới nhất đã nghe lại được. Null là chưa nghe được hoặc vừa biết đã mất kết nối. */
    private volatile Long luc;

    NhipNghe(Consumer<String> gui, LongSupplier dongHoNano) {
        this.gui = gui;
        this.dongHoNano = dongHoNano;
    }

    boolean conNghe() {
        Long l = luc;
        return l != null && dongHoNano.getAsLong() - l < HAN.toNanos();
    }

    @Scheduled(fixedDelay = 1000)
    void dap() {
        long mocGui = dongHoNano.getAsLong();
        try {
            gui.accept(ten + "|" + mocGui);
        } catch (RuntimeException e) {
            synchronized (this) {
                Long truoc = luc;
                if (truoc == null || mocGui - truoc >= 0) luc = null;
            }
        }
    }

    boolean laCuaToi(String tenNhan) {
        return ten.equals(tenNhan);
    }

    /** @param boHet chạy TRƯỚC khi tin lại, vì lệnh xóa trong lúc không nghe đã mất */
    synchronized void nghe(long lucGui, Runnable boHet) {
        if (dongHoNano.getAsLong() - lucGui >= HAN.toNanos()) return;
        Long truoc = luc;
        if (truoc != null && lucGui - truoc <= 0) return;
        if (!conNghe()) boHet.run();
        luc = lucGui;
    }
}
