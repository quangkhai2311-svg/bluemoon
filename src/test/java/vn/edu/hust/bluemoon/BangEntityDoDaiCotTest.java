package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.rangbuoc.ToiDaTrim;
import vn.edu.hust.bluemoon.cudan.dto.CanHoForm;
import vn.edu.hust.bluemoon.cudan.dto.ChuyenDiForm;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.dto.NhanKhauForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.taikhoan.dto.DangKyRequest;
import vn.edu.hust.bluemoon.taikhoan.dto.ThongTinCaNhanForm;
import vn.edu.hust.bluemoon.taikhoan.dto.VaiTroRequest;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhPhaiThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.KhoanThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.dto.SuaKhoanThuForm;

/**
 * Đảm bảo mọi @ToiDaTrim trên tất cả Form DTO đều trỏ đúng tới field String có @Column trên Entity
 * (fail-fast ngay ở CI nếu đổi tên field trên Entity mà quên cập nhật Form).
 */
class BangEntityDoDaiCotTest {

    private static final List<Class<?>> TAT_CA_FORM = List.of(
            CanHoForm.class, HoForm.class, NhanKhauForm.class, TamTruForm.class, ChuyenDiForm.class,
            DangKyRequest.class, VaiTroRequest.class, ThongTinCaNhanForm.class,
            KhoanThuForm.class, SuaKhoanThuForm.class, DieuChinhPhaiThuForm.class,
            DotDongGopForm.class, NopTienForm.class, DongGopForm.class
    );

    @Test
    void moiAnnotationToiDaTrimDeuTroDungCotEntity() {
        int soAnnotation = 0;
        for (Class<?> formClass : TAT_CA_FORM) {
            for (Field f : formClass.getDeclaredFields()) {
                ToiDaTrim ann = f.getAnnotation(ToiDaTrim.class);
                if (ann == null) continue;
                int len = BangEntity.doDaiCot(ann.entity(), ann.field());
                assertThat(len).isPositive();
                soAnnotation++;
            }
        }
        assertThat(soAnnotation).isGreaterThanOrEqualTo(25);
    }

    @Test
    void tuChoiTruongKhongTonTai() {
        assertThatThrownBy(() -> BangEntity.doDaiCot(CanHo.class, "khongTonTai"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
