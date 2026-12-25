package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.ThaoTacThu;
import vn.edu.hust.bluemoon.cauhinh.db.ThuTuKhoa;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.MoiCanHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.SoHoTheoTungDienTich;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.truyvan.HoiThuPhi.MoiKhoanThu;

/**
 * Cơ chế chung, không gắn với nghiệp vụ nào: thao tác ở đây do test tự bịa, không khai báo gì, đọc bảng này ghi bảng kia.
 * Nghiệp vụ mới thêm sau cũng ở đúng tình huống đó.
 */
@SpringBootTest
@VoiQuyenQuanTri
class KiemTraCuoiTest {

    @Autowired DbGateway db;
    @Autowired TransactionTemplate giaoDich;
    @Autowired JdbcTemplate jdbc;
    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired KhoanThuService khoanThuService;

    private Long canHo;
    private Long ho;
    private Long nguoi;
    private Long phi;

    @BeforeEach
    void chuanBi() {
        don();
        canHo = canHoService.tao(CuDanTest.canHo("KT1", "70")).getId();
        ho = hoService.tao(CuDanTest.ho("KT1", canHo, "Chủ")).getId();
        nguoi = nhanKhauService.them(ho, CuDanTest.nhanKhau("KT01", "Người", "1990-01-01"), "admin").getId();
        phi = khoanThuService.tao(ThuPhiTest.khoanThu("KT_VS", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "30.000"), "admin").getId();
    }

    @AfterEach
    void don() {
        for (String bang : List.of("don_gia_khoan_thu", "khoan_thu", "bien_dong", "nhan_khau", "ho", "can_ho", "nhat_ky_kiem_toan")) {
            jdbc.update("delete from " + bang);
        }
    }

    /** Mỗi kiểu đọc một cách, và một cách người khác làm nó sai đi. */
    enum KieuDoc {
        CAU_HOI_THEM_DONG(t -> t.db.hoi(new MoiCanHo()), t -> t.themCanHo("KT2")),
        CAU_HOI_BOT_DONG(t -> t.db.hoi(new MoiKhoanThu()), t -> {
            t.jdbc.update("delete from don_gia_khoan_thu");
            t.jdbc.update("delete from khoan_thu where id = ?", t.phi);
        }),
        CAU_HOI_TONG_HOP_NHIEU_BANG(t -> t.db.hoi(new SoHoTheoTungDienTich()), t -> t.jdbc.update("update can_ho set dien_tich = 99")),
        DONG_TRONG_CAU_TRA_LOI(t -> t.db.hoi(new MoiCanHo()), t -> t.jdbc.update("update can_ho set ghi_chu = 'khác'")),
        MOT_DONG(t -> t.db.tim(KhoanThu.class, t.phi), t -> t.jdbc.update("update khoan_thu set ten_khoan_thu = 'Khác' where id = ?", t.phi)),
        DI_THEO_QUAN_HE(t -> t.db.tim(NhanKhau.class, t.nguoi).getHo().getCanHo().getDienTich(), t -> t.jdbc.update("update can_ho set dien_tich = 5"));

        final Consumer<KiemTraCuoiTest> doc;
        final Consumer<KiemTraCuoiTest> doi;

        KieuDoc(Consumer<KiemTraCuoiTest> doc, Consumer<KiemTraCuoiTest> doi) {
            this.doc = doc;
            this.doi = doi;
        }
    }

    @ParameterizedTest
    @EnumSource
    void duLieuDaDocBiDoiTruocKhiGhiThiRollback(KieuDoc kieu) {
        assertThatThrownBy(() -> giaoDich.executeWithoutResult(s -> {
            kieu.doc.accept(this);
            luongKhac(() -> kieu.doi.accept(this));
            themCanHo("GHI");
        })).isInstanceOf(PessimisticLockingFailureException.class);
        assertThat(soCanHo("GHI")).isZero();
    }

    /** Ghi bằng cách sửa entity đang giữ, không gọi hàm ghi nào: tới lúc commit mới có câu SQL. */
    @ParameterizedTest
    @EnumSource
    void suaEntityCungDuocKiemTra(KieuDoc kieu) {
        assertThatThrownBy(() -> giaoDich.executeWithoutResult(s -> {
            try (AutoCloseable thaoTac = ReflectionTestUtils.invokeMethod(ThuTuKhoa.class, "batDau")) {
                NhanKhau n = db.layDeSua(NhanKhau.class, nguoi);
                kieu.doc.accept(this);
                luongKhac(() -> kieu.doi.accept(this));
                ReflectionTestUtils.setField(n, "hoTen", "Đổi");
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        })).isInstanceOf(PessimisticLockingFailureException.class);
    }

    @ParameterizedTest
    @EnumSource
    void khongAiDoiThiQua(KieuDoc kieu) {
        giaoDich.executeWithoutResult(s -> {
            kieu.doc.accept(this);
            themCanHo("GHI");
            kieu.doc.accept(this);
        });
        assertThat(soCanHo("GHI")).isOne();
    }

    /** Chỉ đọc thì người khác đổi cũng không sao. */
    @ParameterizedTest
    @EnumSource
    void khongGhiGiThiKhongRollback(KieuDoc kieu) {
        giaoDich.executeWithoutResult(s -> {
            kieu.doc.accept(this);
            luongKhac(() -> kieu.doi.accept(this));
        });
    }

    /**
     * Mỗi bên thấy bảng kia còn trống mới ghi vào bảng của mình. Chạy lần lượt thì chỉ một bên ghi được;
     * không có kiểm tra cuối thì cả hai cùng ghi vì không bên nào khóa dòng của bên nào.
     */
    @Test
    void haiBenDocCheoGhiCheoKhongBaoGioCungQua() throws Exception {
        int cungHong = 0;
        for (int i = 0; i < 40; i++) {
            don();
            var cungDocXong = new CyclicBarrier(2);
            var so = new AtomicInteger();
            GiaoDichNopTienTest.chayCungLucBatLoi(2, () -> {
                boolean benA = so.getAndIncrement() == 0;
                giaoDich.executeWithoutResult(s -> {
                    boolean trong = (benA ? db.hoi(new MoiKhoanThu()) : db.hoi(new MoiCanHo())).isEmpty();
                    cho(cungDocXong);
                    if (!trong) return;
                    if (benA) themCanHo("A");
                    else db.them(new KhoanThu("B", "B", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, BigDecimal.TEN, null, "admin", LocalDateTime.now()));
                });
                return null;
            });
            long a = soCanHo("A"), b = jdbc.queryForObject("select count(*) from khoan_thu", Long.class);
            assertThat(a + b).as("lần %d", i).isLessThanOrEqualTo(1);
            if (a + b == 0) cungHong++;
        }
        assertThat(cungHong).as("luôn có một bên đi tiếp được").isZero();
    }

    /** Quanh mốc 500 dòng, cách giữ đổi từ khóa từng dòng sang giữ cổng cả bảng: dòng cuối cùng cũng phải được so. */
    @ParameterizedTest
    @ValueSource(ints = {499, 500, 501, 1001})
    void docNhieuDongMaDongCuoiBiDoiThiRollback(int soDong) {
        List<Long> ids = nhieuCanHo(soDong);
        assertThatThrownBy(() -> ThaoTacThu.chay(() -> giaoDich.executeWithoutResult(s -> {
            ids.forEach(id -> db.tim(CanHo.class, id));
            luongKhac(() -> jdbc.update("update can_ho set ghi_chu = 'khác' where id = ?", ids.getLast()));
            db.layDeSua(KhoanThu.class, phi);
            themKhoanThu();
        }))).isInstanceOf(PessimisticLockingFailureException.class);
        assertThat(jdbc.queryForObject("select count(*) from khoan_thu", Long.class)).isOne();
    }

    /** A xem mọi căn hộ rồi ghi khoản thu, B xem khoản thu rồi sửa căn hộ cuối. Chạy lần lượt thì chỉ một bên ghi. */
    @ParameterizedTest
    @ValueSource(ints = {499, 500, 501})
    void docCheoNhieuDongKhongBaoGioCungGhi(int soDong) throws Exception {
        List<Long> ids = nhieuCanHo(soDong);
        int coBenDuoc = 0;
        for (int i = 0; i < 6; i++) {
            jdbc.update("update can_ho set ghi_chu = null");
            jdbc.update("update khoan_thu set ghi_chu = null");
            var cungDocXong = new CyclicBarrier(2);
            var so = new AtomicInteger();
            GiaoDichNopTienTest.chayCungLucBatLoi(2, () -> {
                boolean benA = so.getAndIncrement() == 0;
                ThaoTacThu.chay(() -> giaoDich.executeWithoutResult(s -> {
                    if (benA) ids.forEach(id -> db.tim(CanHo.class, id));
                    String thay = benA ? db.tim(CanHo.class, ids.getLast()).getGhiChu() : db.tim(KhoanThu.class, phi).getGhiChu();
                    cho(cungDocXong);
                    if (thay != null) return;
                    Object dong = benA ? db.layDeSua(KhoanThu.class, phi) : db.layDeSua(CanHo.class, ids.getLast());
                    ReflectionTestUtils.setField(dong, "ghiChu", "đã ghi");
                }));
                return null;
            });
            long daGhi = jdbc.queryForObject("select (select count(*) from can_ho where ghi_chu is not null) + (select count(*) from khoan_thu where ghi_chu is not null)", Long.class);
            assertThat(daGhi).as("%d dòng, lần %d", soDong, i).isLessThanOrEqualTo(1);
            coBenDuoc += (int) daGhi;
        }
        assertThat(coBenDuoc).as("không phải lần nào cũng cùng hỏng").isPositive();
    }

    private List<Long> nhieuCanHo(int n) {
        jdbc.batchUpdate("insert into can_ho (ma_can_ho, tang, dien_tich) values (?, 1, 50)",
                IntStream.range(1, n).mapToObj(i -> new Object[]{"N%04d".formatted(i)}).toList());
        List<Long> ids = jdbc.queryForList("select id from can_ho order by id", Long.class);
        assertThat(ids).hasSize(n);
        return ids;
    }

    /** Hỏi khi đã ghi dở, rồi ghi tiếp dựa vào câu trả lời: từ lúc hỏi tới lúc commit không ai chen vào bảng đó được. */
    @Test
    void hoiGiuaHaiLanGhiThiKhongAiChenDuoc() throws Exception {
        var ngu = SecurityContextHolder.getContext();
        try (var luong = Executors.newSingleThreadExecutor()) {
            var chen = giaoDich.execute(s -> {
                themCanHo("GHI1");
                assertThat(db.hoi(new MoiKhoanThu())).hasSize(1);
                var f = luong.submit(() -> {
                    SecurityContextHolder.setContext(ngu);
                    giaoDich.executeWithoutResult(x -> themKhoanThu());
                });
                assertThatThrownBy(() -> f.get(400, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
                themCanHo("GHI2");
                return f;
            });
            chen.get(5, TimeUnit.SECONDS);
        }
        assertThat(soCanHo("GHI2")).isOne();
    }

    private void themKhoanThu() {
        db.them(new KhoanThu("CHEN", "Chen", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, BigDecimal.TEN, null, "admin", LocalDateTime.now()));
    }

    private void themCanHo(String ma) {
        db.them(new CanHo(ma, 1, BigDecimal.TEN, null));
    }

    private long soCanHo(String ma) {
        return jdbc.queryForObject("select count(*) from can_ho where ma_can_ho = ?", Long.class, ma);
    }

    private void luongKhac(Runnable viec) {
        var ngu = SecurityContextHolder.getContext();
        try (var luong = Executors.newSingleThreadExecutor()) {
            luong.submit(() -> {
                SecurityContextHolder.setContext(ngu);
                giaoDich.executeWithoutResult(s -> viec.run());
            }).get(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void cho(CyclicBarrier b) {
        try {
            b.await(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
