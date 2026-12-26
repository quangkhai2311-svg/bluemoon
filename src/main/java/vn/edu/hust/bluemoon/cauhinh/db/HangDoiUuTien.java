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
        final long mocUuTien;
        final long thuTu;
        final Thread luong = Thread.currentThread();
        final Condition toiLuot;

        NguoiCho(long mocUuTien, long thuTu, Condition toiLuot) {
            this.mocUuTien = mocUuTien;
            this.thuTu = thuTu;
            this.toiLuot = toiLuot;
        }

        @Override
        public int compareTo(NguoiCho k) {
            // Mốc lấy từ nanoTime nên phải so bằng hiệu, vì giá trị này có thể tràn số.
            return mocUuTien != k.mocUuTien ? Long.signum(mocUuTien - k.mocUuTien) : Long.compare(thuTu, k.thuTu);
        }
    }

    private final ReentrantLock khoa = new ReentrantLock();
    private final PriorityQueue<NguoiCho> dangCho = new PriorityQueue<>();
    private long soThuTu;
    private volatile Thread nguoiGiu;

    /** @param han theo {@link System#nanoTime()}; quá hạn thì rời hàng và trả false */
    boolean vao(long mocUuTien, long han) throws InterruptedException {
        khoa.lockInterruptibly();
        try {
            if (nguoiGiu == null) {
                nguoiGiu = Thread.currentThread();
                return true;
            }
            var luotCuaToi = new NguoiCho(mocUuTien, soThuTu++, khoa.newCondition());
            dangCho.add(luotCuaToi);
            try {
                while (nguoiGiu != luotCuaToi.luong) {
                    long conLaiNano = han - System.nanoTime();
                    if (conLaiNano <= 0) return false;
                    luotCuaToi.toiLuot.awaitNanos(conLaiNano);
                }
                return true;
            } catch (InterruptedException e) {
                if (nguoiGiu == luotCuaToi.luong) chuyenLuot(); // vừa được trao lượt thì bị ngắt
                throw e;
            } finally {
                dangCho.remove(luotCuaToi);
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
        NguoiCho nguoiKeTiep = dangCho.poll();
        nguoiGiu = nguoiKeTiep == null ? null : nguoiKeTiep.luong;
        if (nguoiKeTiep != null) nguoiKeTiep.toiLuot.signal();
    }

    boolean luongNayDangGiu() {
        return nguoiGiu == Thread.currentThread();
    }
}
