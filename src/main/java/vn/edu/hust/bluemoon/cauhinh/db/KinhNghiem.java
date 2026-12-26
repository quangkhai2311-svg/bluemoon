package vn.edu.hust.bluemoon.cauhinh.db;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.stream.Collectors;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.ThucThe;

/**
 * Điều một hàm service rút ra từ những lần chạy trước trên máy này. Chỉ giúp đỡ phải chạy lại: chưa có kinh nghiệm thì
 * {@link KiemTraCuoi} vẫn bắt được, có thừa thì chỉ khóa nhiều hơn một chút.
 */
final class KinhNghiem {

    private static final long NHO_TRONG = TimeUnit.MINUTES.toNanos(10);

    /**
     * Bảng nào đang hay làm người khác hỏng, chung cho mọi hàm. Hai hàm khóa ngược thứ tự nhau thì CSDL thường hủy mãi một bên;
     * nếu chỉ bên đó học thì bên kia vẫn khóa ngược như cũ.
     */
    static final class DungChung {
        private final LongSupplier dongHoNano;
        private final Map<Class<? extends ThucThe>, Long> lanHongCuoi = new ConcurrentHashMap<>();

        DungChung(LongSupplier dongHoNano) {
            this.dongHoNano = dongHoNano;
        }

        private boolean vuaHongGanDay(Class<? extends ThucThe> loai) {
            Long luc = lanHongCuoi.get(loai);
            if (luc == null) return false;
            if (dongHoNano.getAsLong() - luc < NHO_TRONG) return true;
            lanHongCuoi.remove(loai, luc);
            return false;
        }
    }

    private final DungChung chung;
    /** Những bảng được hỏi giữa hai lệnh ghi. Lần sau giữ cổng của chúng ngay từ đầu, khỏi phải xin thêm giữa chừng. */
    private final Set<String> hoiSauKhiGhi = ConcurrentHashMap.newKeySet();
    /** Những bảng hàm này đọc mà không giữ. */
    private final Set<Class<? extends ThucThe>> docKhongGiu = ConcurrentHashMap.newKeySet();

    KinhNghiem(DungChung chung) {
        this.chung = chung;
    }

    Set<String> hoiSauKhiGhi() {
        return hoiSauKhiGhi;
    }

    void docKhongGiu(Collection<Class<? extends ThucThe>> loai) {
        docKhongGiu.addAll(loai);
    }

    Set<String> bangDocKhongGiu() {
        return docKhongGiu.stream().map(BangEntity::tenBang).collect(Collectors.toSet());
    }

    /** Hàm này vừa hỏng vì giẫm lên người khác, có thể ở bất kỳ bảng nào nó đọc mà không giữ. */
    void ghiNhanHong() {
        for (var loai : docKhongGiu) chung.lanHongCuoi.put(loai, chung.dongHoNano.getAsLong());
    }

    boolean canKhoaSom() {
        return !chung.lanHongCuoi.isEmpty() && !docKhongGiu.isEmpty();
    }

    /** Hay hỏng thì khóa dòng cha ngay trong db.lay, đúng thứ tự; yên 10 phút thì thôi, để người khác khỏi phải chờ. */
    boolean canKhoaSom(Class<? extends ThucThe> loai) {
        return docKhongGiu.contains(loai) && chung.vuaHongGanDay(loai);
    }
}
