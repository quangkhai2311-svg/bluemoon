package vn.edu.hust.bluemoon.cauhinh.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.JoinColumn;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import vn.edu.hust.bluemoon.VoiQuyenQuanTri;
import vn.edu.hust.bluemoon.chung.KhoaCung;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;

/** Thứ tự khóa tính từ quan hệ giữa các Entity, và hai lỗi dẫn tới deadlock: khóa ngược, nâng khóa đọc lên ghi. */
@SpringBootTest
@VoiQuyenQuanTri
class ThuTuKhoaTest {

    @Autowired ThuTuKhoa thuTu;

    @Test
    void bacTheoQuanHeChaCon() {
        assertThat(List.of(CanHo.class, Ho.class, NhanKhau.class, TamTruTamVang.class)).extracting(thuTu::bac).containsExactly(0, 1, 2, 3);
        assertThat(List.of(KhoanThu.class, KyThu.class, KhoanPhaiThu.class, LanNop.class)).extracting(thuTu::bac).containsExactly(0, 1, 2, 3);
    }

    @Test
    void khoaNguocThiBaoLoi() {
        try (var t = ThuTuKhoa.batDau()) {
            thuTu.sapKhoa("ky_thu");
            thuTu.sapKhoa("khoan_phai_thu");
            assertThatCode(() -> thuTu.sapKhoa("ky_thu")).as("bảng đã khóa rồi thì khóa lại được").doesNotThrowAnyException();
            assertThatThrownBy(() -> thuTu.sapKhoa("ho")).hasMessageContaining("ngược thứ tự");
        }
    }

    @Test
    void nangKhoaDocLenGhiThiBaoLoi() {
        try (var t = ThuTuKhoa.batDau()) {
            thuTu.sapKhoaDong("ho", 1L, false);
            assertThatCode(() -> thuTu.sapKhoaDong("ho", 2L, true)).doesNotThrowAnyException();
            assertThatThrownBy(() -> thuTu.sapKhoaDong("ho", 1L, true)).hasMessageContaining("Nâng khóa đọc");
        }
    }

    @Test
    void moiThaoTacTinhRieng() {
        try (var ngoai = ThuTuKhoa.batDau()) {
            thuTu.sapKhoa("lan_nop");
            assertThat(ThuTuKhoa.batDau()).as("hàm trong dùng chung với hàm ngoài").isNull();
        }
        try (var sau = ThuTuKhoa.batDau()) {
            assertThatCode(() -> thuTu.sapKhoa("khoan_thu")).doesNotThrowAnyException();
        }
    }

    static class SaiKhaiBao {
        @KhoaCung @JoinColumn(name = "ho_id") Ho ho;
    }

    @Test
    void khoaCungChiDungChoQuanHeKhongDoi() {
        assertThatThrownBy(() -> ThuTuKhoa.docKhoaCung(SaiKhaiBao.class.getDeclaredField("ho")))
                .hasMessageContaining("updatable = false");
    }
}
