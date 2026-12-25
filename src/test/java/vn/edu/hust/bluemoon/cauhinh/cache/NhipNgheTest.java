package vn.edu.hust.bluemoon.cauhinh.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class NhipNgheTest {

    private final AtomicLong gio = new AtomicLong();
    private final AtomicBoolean redisChet = new AtomicBoolean();
    private final List<String> tin = new ArrayList<>();
    private final AtomicInteger soLanBoHet = new AtomicInteger();
    private final NhipNghe nhip = new NhipNghe(t -> {
        if (redisChet.get()) throw new IllegalStateException("đứt");
        tin.add(t);
    }, gio::get);

    private void troi(double giay) {
        gio.addAndGet((long) (giay * Duration.ofSeconds(1).toNanos()));
    }

    private void toiNoi() {
        for (String t : tin) nhip.nghe(Long.parseLong(t.split("\\|")[1]), () -> {
            assertThat(nhip.conNghe()).as("phải bỏ hết trước rồi mới tin lại").isFalse();
            soLanBoHet.incrementAndGet();
        });
        tin.clear();
    }

    @Test
    void chuaNgheLanNaoThiChuaTin() {
        nhip.dap();
        assertThat(nhip.conNghe()).isFalse();
        toiNoi();
        assertThat(nhip.conNghe()).isTrue();
        assertThat(soLanBoHet).hasValue(1);
    }

    @Test
    void nhipDeuThiKhongBoCache() {
        for (int i = 0; i < 20; i++) {
            nhip.dap();
            toiNoi();
            troi(1);
            assertThat(nhip.conNghe()).isTrue();
        }
        assertThat(soLanBoHet).hasValue(1);
    }

    @Test
    void guiDuocMaKhongNgheLaiThiHetTinRoiBoHetKhiNgheLai() {
        nhip.dap();
        toiNoi();
        for (int i = 0; i < 3; i++) {
            troi(1);
            nhip.dap();
            tin.clear(); // mất tin
        }
        assertThat(nhip.conNghe()).isFalse();
        nhip.dap();
        toiNoi();
        assertThat(nhip.conNghe()).isTrue();
        assertThat(soLanBoHet).hasValue(2);
    }

    /** Hạn tính từ lúc GỬI: tin đến trễ không chứng minh được là đã nghe đủ các lệnh gửi sau nó. */
    @Test
    void nhipDenQuaTreThiKhongTin() {
        nhip.dap();
        troi(3.5);
        toiNoi();
        assertThat(nhip.conNghe()).isFalse();
        assertThat(soLanBoHet).hasValue(0);
    }

    @Test
    void guiLoiThiHetTinNgay() {
        nhip.dap();
        toiNoi();
        redisChet.set(true);
        nhip.dap();
        assertThat(nhip.conNghe()).isFalse();
    }
}
