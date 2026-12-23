package vn.edu.hust.bluemoon.cauhinh.db;

import java.util.PriorityQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Hàng đợi một chỗ. Lượt được trao thẳng cho người có mốc nhỏ nhất, cùng mốc thì ai vào trước đi trước.
 * Mốc là thời điểm đến đã lùi về trước theo điểm ưu tiên. Mốc không đổi trong lúc chờ mà vẫn cho đúng thứ tự của cách tính
 * "điểm tăng dần theo thời gian chờ", vì mọi người chờ được cộng điểm nhanh như nhau.
 */
final class HangDoiUuTien {

    private static final class NguoiCho implements Comparable<NguoiCho> {
        final long moc;
        final long thuTu;
        final Thread luong = Thread.currentThread();
        final Condition toiLuot;

        NguoiCho(long moc, long thuTu, Condition toiLuot) {
            this.moc = moc;
            this.thuTu = thuTu;
            this.toiLuot = toiLuot;
        }

        @Override
        public int compareTo(NguoiCho k) {
            // Mốc lấy từ nanoTime nên phải so bằng hiệu, vì giá trị này có thể tràn số.
            return moc != k.moc ? Long.signum(moc - k.moc) : Long.compare(thuTu, k.thuTu);
        }
    }

    private final ReentrantLock khoa = new ReentrantLock();
    private final PriorityQueue<NguoiCho> dangCho = new PriorityQueue<>();
    private long soThuTu;
    private volatile Thread nguoiGiu;

    /** @param han theo {@link System#nanoTime()}; quá hạn thì rời hàng và trả false */
    boolean vao(long moc, long han) throws InterruptedException {
        khoa.lockInterruptibly();
        try {
            if (nguoiGiu == null) {
                nguoiGiu = Thread.currentThread();
                return true;
            }
            var toi = new NguoiCho(moc, soThuTu++, khoa.newCondition());
            dangCho.add(toi);
            try {
                while (nguoiGiu != toi.luong) {
                    long con = han - System.nanoTime();
                    if (con <= 0) return false;
                    toi.toiLuot.awaitNanos(con);
                }
                return true;
            } catch (InterruptedException e) {
                if (nguoiGiu == toi.luong) chuyenLuot(); // vừa được trao lượt thì bị ngắt
                throw e;
            } finally {
                dangCho.remove(toi);
            }
        } finally {
            khoa.unlock();
        }
    }

    void ra() {
        khoa.lock();
        try {
            chuyenLuot();
        } finally {
            khoa.unlock();
        }
    }

    private void chuyenLuot() {
        NguoiCho ke = dangCho.poll();
        nguoiGiu = ke == null ? null : ke.luong;
        if (ke != null) ke.toiLuot.signal();
    }

    boolean luongNayDangGiu() {
        return nguoiGiu == Thread.currentThread();
    }
}
