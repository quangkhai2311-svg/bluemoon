package vn.edu.hust.bluemoon.cauhinh.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canSua;

import jakarta.persistence.JoinColumn;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.CuDanTest;
import vn.edu.hust.bluemoon.VoiQuyenQuanTri;
import vn.edu.hust.bluemoon.chung.KhoaCung;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.entity.TamTruTamVang;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.NgungTamTru;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.NhanKhauCuaHo;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;

/** Thứ tự khóa tính từ quan hệ giữa các Entity, và hai lỗi dẫn tới deadlock: khóa ngược, nâng khóa đọc lên ghi. */
@SpringBootTest
@VoiQuyenQuanTri
class ThuTuKhoaTest {

    @Autowired ThuTuKhoa thuTu;
    @Autowired DbGateway db;
    @Autowired TransactionTemplate tx;
    @Autowired JdbcTemplate jdbc;
    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired DieuTietDeadlock dieuTiet;

    @Test
    void serviceChiChoDungCanHoNong() throws Exception {
        var a = canHoService.tao(CuDanTest.canHo("TTK91", "50")).getId();
        var b = canHoService.tao(CuDanTest.canHo("TTK92", "50")).getId();
        String nhom = "can_ho#" + a;
        var ls = dieuTiet.lichSu(nhom);
        ls.ghi(true, 1);
        ls.ghi(true, 1);
        var ctx = SecurityContextHolder.getContext();
        var den = new CountDownLatch(1);
        try (var pool = Executors.newSingleThreadExecutor()) {
            Future<CanHo> cho;
            try (var giu = dieuTiet.xepTheoId(nhom, 0, System.nanoTime())) {
                cho = pool.submit(() -> {
                    SecurityContextHolder.setContext(ctx);
                    try {
                        den.countDown();
                        return canHoService.capNhat(a, CuDanTest.canHo("TTK91", "60"));
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                });
                assertThat(den.await(2, TimeUnit.SECONDS)).isTrue();
                assertThatThrownBy(() -> cho.get(200, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
                assertThat(canHoService.capNhat(b, CuDanTest.canHo("TTK92", "70")).getDienTich()).isEqualByComparingTo("70");
            }
            assertThat(cho.get(2, TimeUnit.SECONDS).getDienTich()).isEqualByComparingTo("60");
        } finally {
            jdbc.update("delete from can_ho where id in (?, ?)", a, b);
        }
    }

    @Test
    void nhomKhoaGiuBanChupVaKhongDemTrung() {
        try (var t = ThuTuKhoa.batDau()) {
            var nhom = new java.util.HashMap<>(Map.of(1L, true, 2L, false));
            thuTu.xinKhoa("ho", nhom);
            nhom.put(3L, true);
            nhom.remove(1L);
            thuTu.xinKhoa("ho", Map.of(1L, false));
            assertThat(ThuTuKhoa.dangGiu("ho", 1L)).isTrue();
            assertThat(ThuTuKhoa.dangGiu("ho", 3L)).isFalse();
            assertThat(t.soDongDaKhoa()).isEqualTo(2);
        }
    }

    @Test
    void bacTheoQuanHeChaCon() {
        assertThat(List.of(CanHo.class, Ho.class, NhanKhau.class, TamTruTamVang.class)).extracting(thuTu::bacCuaBang).containsExactly(0, 1, 2, 3);
        assertThat(List.of(KhoanThu.class, KyThu.class, KhoanPhaiThu.class, LanNop.class)).extracting(thuTu::bacCuaBang).containsExactly(0, 1, 2, 3);
    }

    @Test
    void khoaNguocThiBaoLoi() {
        try (var t = ThuTuKhoa.batDau()) {
            thuTu.sapKhoa("ky_thu");
            thuTu.sapKhoa("ho");
            thuTu.sapKhoa("khoan_phai_thu");
            assertThatThrownBy(() -> thuTu.sapKhoa("khoan_thu")).hasMessageContaining("ngược thứ tự");
        }
        try (var t = ThuTuKhoa.batDau()) {
            thuTu.sapKhoa("ho");
            assertThatThrownBy(() -> thuTu.sapKhoa("ky_thu")).as("hai bảng cùng bậc").hasMessageContaining("ngược thứ tự");
        }
    }

    /** ID tăng dần cũng từ chối: lần này may mắn đúng thứ tự, lần khác dữ liệu đảo lại sẽ deadlock. */
    @Test
    void xinThemDongCuaBangDaKhoaThiBaoLoi() {
        try (var t = ThuTuKhoa.batDau()) {
            thuTu.xinKhoa("khoan_phai_thu", Map.of(5L, true));
            assertThatCode(() -> thuTu.xinKhoa("khoan_phai_thu", Map.of(5L, false))).as("dòng đang giữ").doesNotThrowAnyException();
            assertThatThrownBy(() -> thuTu.xinKhoa("khoan_phai_thu", Map.of(9L, true))).hasMessageContaining("gộp mọi dòng");
        }
    }

    @Test
    void nangKhoaDocLenGhiThiBaoLoi() {
        try (var t = ThuTuKhoa.batDau()) {
            thuTu.xinKhoa("ho", Map.of(1L, false));
            assertThatThrownBy(() -> thuTu.xinKhoa("ho", Map.of(1L, true))).hasMessageContaining("đã khóa bảng 'ho'");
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

    @Test
    void layNgoaiHamServiceCoQuyenThiBaoLoi() {
        assertThatThrownBy(() -> tx.executeWithoutResult(s -> db.layDeSua(CanHo.class, 1L))).hasMessageContaining("@YeuCauQuyen");
    }

    /** Hai người lấy cùng hai dòng nhưng viết ngược nhau. Trước đây service phải tự sắp ID mới tránh được deadlock. */
    @Test
    void vietNguocNhauVanKhongDeadlock() throws Exception {
        Long a = canHoService.tao(CuDanTest.canHo("TTK1", "50")).getId(), b = canHoService.tao(CuDanTest.canHo("TTK2", "50")).getId();
        var ctx = SecurityContextHolder.getContext();
        try (var pool = Executors.newFixedThreadPool(2)) {
            for (int i = 0; i < 60; i++) {
                var cung = new CyclicBarrier(2);
                var viec = new ArrayList<Future<?>>();
                for (Long[] ids : new Long[][]{{a, b}, {b, a}}) {
                    viec.add(pool.submit(() -> {
                        SecurityContextHolder.setContext(ctx);
                        try (var t = ThuTuKhoa.batDau()) {
                            cung.await();
                            tx.executeWithoutResult(s -> {
                                DaLay d = db.lay(canSua(CanHo.class, ids));
                                assertThat(d.het(CanHo.class)).extracting(CanHo::getId).containsExactly(a, b);
                                assertThat(d.mot(CanHo.class, ids[0]).getId()).isEqualTo(ids[0]);
                            });
                        } finally {
                            SecurityContextHolder.clearContext();
                        }
                        return null;
                    }));
                }
                for (var v : viec) v.get(10, TimeUnit.SECONDS);
            }
        } finally {
            jdbc.update("delete from can_ho where id in (?, ?)", a, b);
        }
    }

    /** Danh sách tính bằng câu hỏi chỉ được đọc sau khi bảng đứng trước đã khóa, dù viết trước hay sau. */
    @Test
    void danhSachDongConDocSauKhiDaKhoaCha() throws Exception {
        Long can = canHoService.tao(CuDanTest.canHo("TTK3", "50")).getId();
        Long hoId = hoService.tao(CuDanTest.ho("TTK3", can, "An")).getId();
        var ctx = SecurityContextHolder.getContext();
        try (var pool = Executors.newSingleThreadExecutor()) {
            Future<List<String>> viec = tx.execute(s -> {
                jdbc.update("update ho set so_dien_thoai = '1' where id = ?", hoId);
                Future<List<String>> f = pool.submit(() -> {
                    SecurityContextHolder.setContext(ctx);
                    try (var t = ThuTuKhoa.batDau()) {
                        return tx.execute(s2 -> db.lay(canSua(NhanKhau.class, NhanKhauCuaHo.dangO(hoId)), canSua(Ho.class, hoId))
                                .het(NhanKhau.class).stream().map(NhanKhau::getMaNhanKhau).toList());
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                });
                assertThatThrownBy(() -> f.get(500, TimeUnit.MILLISECONDS)).as("hộ đang bị giữ").isInstanceOf(TimeoutException.class);
                jdbc.update("insert into nhan_khau (ma_nhan_khau, ho_id, ho_ten, ngay_sinh, trang_thai) values ('TTK3', ?, 'Vào sau', '1990-01-01', 'DANG_O')", hoId);
                return f;
            });
            assertThat(viec.get(10, TimeUnit.SECONDS)).containsExactly("TTK3");
        } finally {
            jdbc.update("delete from nhan_khau where ho_id = ?", hoId);
            jdbc.update("delete from ho where id = ?", hoId);
            jdbc.update("delete from can_ho where id = ?", can);
        }
    }

    /** Khóa ngoại khiến MySQL tự khóa hộ lúc INSERT, ngoài thứ tự. Quên khai báo hộ thì báo ngay, kể cả trên H2. */
    @Test
    void themDongTroToiDongChuaKhoaThiBaoLoi() {
        Long can = canHoService.tao(CuDanTest.canHo("TTK4", "50")).getId();
        try (var t = ThuTuKhoa.batDau()) {
            assertThatThrownBy(() -> tx.executeWithoutResult(s -> {
                CanHo c = db.tim(CanHo.class, can);
                db.them(new Ho("TTK4", c, "An", null, LocalDate.now()));
            })).hasStackTraceContaining("Ho trỏ tới CanHo " + can + " chưa khóa, hãy thêm canDua(CanHo.class");
        } finally {
            jdbc.update("delete from can_ho where id = ?", can);
        }
    }

    /** Lệnh dừng tạm trú chạy trước hay sau thì các sửa đổi khác trong cùng thao tác vẫn phải được lưu. */
    @Test
    void suaSauLenhHangLoatVanDuocLuu() {
        Long can = canHoService.tao(CuDanTest.canHo("TTK5", "50")).getId();
        Long ho = hoService.tao(CuDanTest.ho("TTK5", can, "An")).getId();
        try (var t = ThuTuKhoa.batDau()) {
            tx.executeWithoutResult(s -> {
                Ho h = db.layDeSua(Ho.class, ho);
                db.chay(new NgungTamTru(List.of(-1L), ho, LocalDate.now()));
                h.capNhat("An", "0912345678");
            });
            assertThat(jdbc.queryForObject("select so_dien_thoai from ho where id = ?", String.class, ho)).isEqualTo("0912345678");
        } finally {
            jdbc.update("delete from ho where id = ?", ho);
            jdbc.update("delete from can_ho where id = ?", can);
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
