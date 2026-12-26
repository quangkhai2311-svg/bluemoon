package vn.edu.hust.bluemoon.cauhinh.db;

import java.util.LinkedHashSet;
import java.util.Set;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.DaLuu;

/**
 * Gom các bảng một giao dịch đã ghi, commit xong mới phát {@link DaLuu} đúng một lần. Rollback hoặc chạy lại thì không phát.
 * Không ai phải khai: khai thiếu một bảng thì màn hình khác vẫn hiện số cũ mà không có lỗi nào.
 */
@Component
class BaoDaLuu {

    private final ApplicationEventPublisher events;

    BaoDaLuu(ApplicationEventPublisher events) {
        this.events = events;
    }

    @EventListener
    void sauKhiGhi(DbGateway.DaGhi thayDoi) {
        String bang = BangEntity.tenBang(thayDoi.bang());
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            events.publishEvent(new DaLuu(Set.of(bang)));
            return;
        }
        ChoBaoDaLuu choBaoDaLuu = TransactionSynchronizationManager.getSynchronizations().stream()
                .filter(ChoBaoDaLuu.class::isInstance).map(ChoBaoDaLuu.class::cast).findFirst().orElse(null);
        if (choBaoDaLuu == null) TransactionSynchronizationManager.registerSynchronization(choBaoDaLuu = new ChoBaoDaLuu());
        choBaoDaLuu.cacBang.add(bang);
    }

    private final class ChoBaoDaLuu implements TransactionSynchronization, Ordered {
        private final Set<String> cacBang = new LinkedHashSet<>();

        @Override
        public int getOrder() {
            // Chạy SAU TuDongXoaCacheAspect để đảm bảo cache L1/L2 đã xóa trước khi đẩy SSE live.
            return Ordered.LOWEST_PRECEDENCE;
        }

        @Override
        public void afterCommit() {
            events.publishEvent(new DaLuu(cacBang));
        }
    }
}
