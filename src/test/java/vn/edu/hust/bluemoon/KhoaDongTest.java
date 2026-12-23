package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canDua;

import jakarta.persistence.EntityManager;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.ThaoTacThu;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;

/** Giữ đúng hành vi của DbGateway.lay qua các lần nâng cấp Hibernate; NhanKhau không có @Version để đỡ. */
@SpringBootTest
@VoiQuyenQuanTri
class KhoaDongTest {

    @Autowired DbGateway db;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate tx;
    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;

    private Long hoId;
    private Long id;

    @BeforeEach
    void chuanBi() {
        don();
        hoId = hoService.tao(CuDanTest.ho("KD1", canHoService.tao(CuDanTest.canHo("KD1", "50")).getId(), "An")).getId();
        id = nhanKhauService.them(hoId, CuDanTest.nhanKhau("KD01", "An", "1990-01-01"), "admin").getId();
    }

    @AfterEach
    void don() {
        for (String bang : new String[]{"bien_dong", "nhan_khau", "ho", "can_ho"}) jdbc.update("delete from " + bang);
    }

    /** Sửa ở một kết nối khác và commit ngay. */
    private void nguoiKhacGhi(String quanHe) {
        CompletableFuture.runAsync(() -> jdbc.update("update nhan_khau set quan_he_chu_ho = ? where id = ?", quanHe, id))
                .orTimeout(10, TimeUnit.SECONDS).join();
    }

    private static void trongGiaoDich(TransactionTemplate t, Runnable viec) {
        ThaoTacThu.chay(() -> t.executeWithoutResult(s -> viec.run()));
    }

    private String trongCsdl() {
        return jdbc.queryForObject("select quan_he_chu_ho from nhan_khau where id = ?", String.class, id);
    }

    @Test
    void daDocTruocThiKhoaXongPhaiThayDuLieuMoiNhat() {
        for (int mucCoLap : new int[]{TransactionDefinition.ISOLATION_READ_COMMITTED, TransactionDefinition.ISOLATION_REPEATABLE_READ}) {
            var t = new TransactionTemplate(tx.getTransactionManager());
            t.setIsolationLevel(mucCoLap);
            // H2 báo xung đột thay vì đọc bản mới nhất ở REPEATABLE_READ.
            if (mucCoLap == TransactionDefinition.ISOLATION_REPEATABLE_READ && laH2()) continue;
            trongGiaoDich(t, () -> {
                NhanKhau cu = em.find(NhanKhau.class, id);
                nguoiKhacGhi("Mới " + mucCoLap);
                NhanKhau khoa = db.layDeSua(NhanKhau.class, id);
                assertThat(khoa).isSameAs(cu);
                assertThat(khoa.getQuanHeChuHo()).isEqualTo("Mới " + mucCoLap);
            });
        }
    }

    private boolean laH2() {
        return jdbc.execute((java.sql.Connection c) -> c.getMetaData().getDatabaseProductName()).equals("H2");
    }

    @Test
    void suaTruocKhiKhoaThiTuChoiVaKhongGhiDe() {
        assertThatThrownBy(() -> trongGiaoDich(tx, () -> {
            NhanKhau n = em.find(NhanKhau.class, id);
            nguoiKhacGhi("Của người khác");
            n.datQuanHeChuHo("Của tôi");
            db.layDeSua(NhanKhau.class, id);
        })).hasStackTraceContaining("khi chưa khóa");
        assertThat(trongCsdl()).isEqualTo("Của người khác");
    }

    @Test
    void khoaLaiDongDangSuaThiKhongMatThayDoi() {
        trongGiaoDich(tx, () -> {
            db.layDeSua(NhanKhau.class, id).datQuanHeChuHo("Lần 1");
            assertThat(db.layDeSua(NhanKhau.class, id).getQuanHeChuHo()).isEqualTo("Lần 1");
            em.flush();
            NhanKhau n = db.layDeSua(NhanKhau.class, id);
            n.datQuanHeChuHo("Lần 2");
            assertThat(db.layDeSua(NhanKhau.class, id).getQuanHeChuHo()).isEqualTo("Lần 2");
        });
        assertThat(trongCsdl()).isEqualTo("Lần 2");
    }

    @Test
    void suaDongKhacKhongCanTroVaKhongBiMat() {
        trongGiaoDich(tx, () -> {
            em.find(NhanKhau.class, id);
            Ho ho = db.layDeSua(Ho.class, hoId);
            ho.capNhat("Bình", null);
            assertThat(db.layDeSua(NhanKhau.class, id)).isNotNull();
            assertThat(ho.getNguoiDaiDien()).isEqualTo("Bình");
        });
        assertThat(jdbc.queryForObject("select nguoi_dai_dien from ho where id = ?", String.class, hoId)).isEqualTo("Bình");
    }

    @Test
    void dongKhongCoThiBao404TheoTenGoi() {
        assertThatThrownBy(() -> trongGiaoDich(tx, () -> db.layDeSua(NhanKhau.class, -1L)))
                .isInstanceOf(KhongTimThayException.class).hasMessage("Không tìm thấy nhân khẩu");
    }

    @Test
    void khoaThatSuGiuDongToiHetGiaoDich() {
        trongGiaoDich(tx, () -> {
            db.layDeSua(NhanKhau.class, id);
            var cho = CompletableFuture.runAsync(() -> jdbc.update("update nhan_khau set quan_he_chu_ho = 'Sau' where id = ?", id));
            assertThatThrownBy(() -> cho.get(400, TimeUnit.MILLISECONDS)).isInstanceOf(java.util.concurrent.TimeoutException.class);
        });
    }

    /** Hibernate tự lưu entity bị sửa lúc commit; lấy ra để đọc rồi lỡ sửa thì phải bị chặn, không âm thầm ghi xuống. */
    @Test
    void suaDongChiLayDeDocThiBiChan() {
        assertThatThrownBy(() -> trongGiaoDich(tx, () ->
                db.tim(NhanKhau.class, id).datQuanHeChuHo("Lỡ sửa")))
                .hasStackTraceContaining("Sửa NhanKhau " + id + " khi chưa khóa");
        assertThatThrownBy(() -> trongGiaoDich(tx, () ->
                db.lay(canDua(Ho.class, hoId)).mot(Ho.class, hoId).capNhat("Lỡ sửa", null)))
                .as("chỉ khóa đọc cũng không được sửa; H2 không có khóa đọc nên hai loại như nhau")
                .satisfies(e -> assertThat(e).hasStackTraceContaining("khi chưa khóa"));
        assertThat(trongCsdl()).isNotEqualTo("Lỡ sửa");
    }
}
