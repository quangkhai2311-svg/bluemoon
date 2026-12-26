package vn.edu.hust.bluemoon.cauhinh.cache;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.edu.hust.bluemoon.cauhinh.db.BangDaDoc;

/**
 * Chốt chặn của một cache. Trong CSDL, đọc phải thứ đã đổi thì rollback rồi làm lại; thứ lấy từ cache thì đã gửi cho người dùng,
 * không rút lại được, nên phải chặn từ trước:
 * <ul>
 *   <li>Từ lúc một giao dịch giữ dòng để ghi tới lúc nó xong hẳn, mục liên quan bị bỏ qua: ai cần thì đọc CSDL, không cất lại.
 *       Không có khoảng nào mà CSDL đã commit còn cache vẫn trả bản cũ. Không ai phải chờ ai nên không thêm deadlock.</li>
 *   <li>Chỉ cất giá trị đọc ngoài giao dịch khác. Trong giao dịch, nó có thể là bản chụp cũ hoặc thứ sắp bị rollback.</li>
 *   <li>Đang nạp mà có người bắt đầu ghi hay xóa thì dùng một lần rồi bỏ.</li>
 *   <li>Đọc cả bảng mà {@link KhaiBaoCache#xoaKhi()} không khai thì không cất: không ai biết lúc nào phải xóa nó.</li>
 * </ul>
 */
final class ChotCache {

    private static final Logger log = LoggerFactory.getLogger(ChotCache.class);

    interface Co {
        ChotCache chot();
    }

    /** @param duocLuu false khi đã đọc bảng không khai báo */
    record NapXong<T>(T giaTri, boolean duocLuu) {}

    private static final class Luot {
        final ReentrantLock khoa = new ReentrantLock();
        int soNguoi;
    }

    private final String ten;
    private final Set<String> bangKhaiBao;
    private final Map<Object, Integer> dangGhi = new HashMap<>();
    private final ConcurrentHashMap<Object, Luot> luotNap = new ConcurrentHashMap<>();
    private long dot;

    ChotCache(String ten, Set<String> bangKhaiBao) {
        this.ten = ten;
        this.bangKhaiBao = bangKhaiBao;
    }

    synchronized void batDauGhi(Object key) {
        dot++;
        dangGhi.merge(key, 1, Integer::sum);
    }

    /** Gọi sau khi đã xóa mục cũ. */
    synchronized void ghiXong(Object key) {
        dot++;
        dangGhi.computeIfPresent(key, (k, n) -> n == 1 ? null : n - 1);
    }

    synchronized boolean dangGhi(Object key) {
        return !dangGhi.isEmpty() && (dangGhi.containsKey(key) || dangGhi.containsKey(KhaiBaoCache.TAT_CA));
    }

    /** Lấy trước khi đọc nguồn, đưa lại cho {@link #luuNeuConHopLe}. */
    synchronized long dot() {
        return dot;
    }

    synchronized void xoa(Runnable lenh) {
        dot++;
        lenh.run();
    }

    synchronized boolean conHopLe(long dotLucDoc, Object key) {
        return dot == dotLucDoc && !dangGhi(key);
    }

    synchronized void luuNeuConHopLe(long dotLucDoc, Object key, Runnable lenh) {
        if (dot == dotLucDoc && !dangGhi(key)) lenh.run();
    }

    /** Có sẵn thì trả ngay; chưa có thì mỗi mục chỉ một luồng đi nạp, trừ khi thứ nạp được không cất được. */
    @SuppressWarnings("unchecked")
    <T> T lay(Object key, Callable<Cache.ValueWrapper> coSan, Callable<T> nguon, Callable<T> napVaLuu) {
        try {
            Cache.ValueWrapper v = dangGhi(key) ? null : coSan.call();
            if (v != null) return (T) v.get();
            // Trong giao dịch cũng không được chờ luồng nạp khác: mình đang giữ khóa CSDL mà nó có thể cần.
            if (dangGhi(key) || TransactionSynchronizationManager.isActualTransactionActive()) return nguon.call();
            Luot luot = luotNap.compute(key, (k, cu) -> {
                Luot moi = cu == null ? new Luot() : cu;
                moi.soNguoi++;
                return moi;
            });
            try {
                luot.khoa.lock();
                try {
                    if (!dangGhi(key)) {
                        v = coSan.call();
                        return v != null ? (T) v.get() : napVaLuu.call();
                    }
                } finally {
                    luot.khoa.unlock();
                }
            } finally {
                luotNap.computeIfPresent(key, (k, cur) -> --cur.soNguoi == 0 ? null : cur);
            }
            return nguon.call();
        } catch (Exception e) {
            throw new Cache.ValueRetrievalException(key, nguon, e);
        }
    }

    <T> NapXong<T> nap(Callable<T> nguon) throws Exception {
        Set<String> bang = new TreeSet<>();
        T giaTri = BangDaDoc.nghe(bang, nguon);
        bang.removeAll(bangKhaiBao);
        if (!bang.isEmpty()) log.error("Cache '{}' đọc bảng {} mà xoaKhi không khai, nên không được cất. Hãy khai thêm.", ten, bang);
        return new NapXong<>(giaTri, bang.isEmpty());
    }
}
