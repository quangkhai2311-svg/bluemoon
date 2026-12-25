package vn.edu.hust.bluemoon.cauhinh.db;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hust.bluemoon.cudan.entity.Ho;

/** Nối sai câu hỏi với repository phải làm ứng dụng dừng lúc khởi động, không đợi tới khi có người bấm. */
class DanhBaTruyVanTest {

    record DemHo(Long id) implements CauHoi<Long> {}
    record XoaHo(Long id) implements Lenh<Integer> {}

    interface Dung {
        @TraLoi(DemHo.class) long count(Long id);
        @Modifying @TraLoi(XoaHo.class) int xoa(Long id);
    }
    interface HaiNoi {
        @TraLoi(DemHo.class) long count(Long id);
        @TraLoi(DemHo.class) long countNua(Long id);
    }
    interface LechThamSo { @TraLoi(DemHo.class) long count(String id); }
    interface LechKieuTra { @TraLoi(DemHo.class) List<Long> count(Long id); }
    interface CauHoiMaGhi { @Modifying @TraLoi(DemHo.class) long count(Long id); }
    record LayHo(Long id) implements CauHoi<List<Ho>> {}
    interface KhoaKemBangKhac {
        @Lock(LockModeType.PESSIMISTIC_READ)
        @Query("select h from Ho h\n join fetch h.canHo where h.id = :id")
        @TraLoi(LayHo.class) List<Ho> lay(Long id);
    }
    interface KhoaKemDoThi {
        @Lock(LockModeType.PESSIMISTIC_WRITE) @EntityGraph(attributePaths = "canHo")
        @TraLoi(LayHo.class) List<Ho> lay(Long id);
    }
    interface LenhMaDoc { @TraLoi(XoaHo.class) int count(Long id); }

    private static void lap(Class<?> kho) {
        DanhBaTruyVan.them(new HashMap<>(), new Object(), kho, Ho.class, false);
    }

    @Test
    void khopThiDuocNhan() {
        assertThatCode(() -> lap(Dung.class)).doesNotThrowAnyException();
    }

    @Test
    void noiSaiThiDung() {
        assertThatThrownBy(() -> lap(HaiNoi.class)).hasMessageContaining("DemHo: có hai nơi trả lời");
        assertThatThrownBy(() -> lap(LechThamSo.class)).hasMessageContaining("DemHo: lệch tham số");
        assertThatThrownBy(() -> lap(LechKieuTra.class)).hasMessageContaining("DemHo: lệch kiểu trả về");
        assertThatThrownBy(() -> lap(CauHoiMaGhi.class)).hasMessageContaining("DemHo: phải là Lenh");
        assertThatThrownBy(() -> lap(KhoaKemBangKhac.class)).hasMessageContaining("LayHo: vừa khóa vừa nạp kèm");
        assertThatThrownBy(() -> lap(KhoaKemDoThi.class)).hasMessageContaining("LayHo: vừa khóa vừa nạp kèm");
        assertThatThrownBy(() -> lap(LenhMaDoc.class)).hasMessageContaining("XoaHo: phải là CauHoi");
        assertThatThrownBy(() -> DanhBaTruyVan.phaiCoNguoiTraLoi(Set.of(DemHo.class), List.of(DemHo.class, XoaHo.class)))
                .hasMessageContaining("XoaHo: chưa có hàm repository");
    }
}
