package vn.edu.hust.bluemoon.cauhinh.db;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;

class KinhNghiemTest {

    private final AtomicLong gio = new AtomicLong();
    private final KinhNghiem.DungChung chung = new KinhNghiem.DungChung(gio::get);

    @Test
    void hongThiKhoaSomChoToiKhiYenMuoiPhut() {
        var k = new KinhNghiem(chung);
        k.docKhongGiu(List.of(Ho.class));
        assertThat(k.canKhoaSom(Ho.class)).isFalse();

        k.ghiNhanHong();
        assertThat(k.canKhoaSom(Ho.class)).isTrue();
        assertThat(k.canKhoaSom(CanHo.class)).isFalse();

        gio.set(TimeUnit.MINUTES.toNanos(9));
        k.ghiNhanHong();
        gio.set(TimeUnit.MINUTES.toNanos(18));
        assertThat(k.canKhoaSom(Ho.class)).as("lần hỏng sau tính lại từ đầu").isTrue();
        gio.set(TimeUnit.MINUTES.toNanos(20));
        assertThat(k.canKhoaSom(Ho.class)).isFalse();
        assertThat(k.canKhoaSom()).isFalse();
    }

    /** Bên luôn thắng cũng phải đổi thứ tự khóa, nếu không bên thua cứ thua mãi. */
    @Test
    void benThangCungKhoaSomNeuCungDocBangDo() {
        var thua = new KinhNghiem(chung);
        var thang = new KinhNghiem(chung);
        var khongLienQuan = new KinhNghiem(chung);
        thua.docKhongGiu(List.of(Ho.class));
        thang.docKhongGiu(List.of(Ho.class, CanHo.class));
        khongLienQuan.docKhongGiu(List.of(CanHo.class));
        thua.ghiNhanHong();
        assertThat(thang.canKhoaSom(Ho.class)).isTrue();
        assertThat(thang.canKhoaSom(CanHo.class)).isFalse();
        assertThat(khongLienQuan.canKhoaSom(Ho.class)).as("không đọc bảng đó thì khỏi khóa").isFalse();
    }
}
