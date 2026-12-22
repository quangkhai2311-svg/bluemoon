package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuRepository;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.LanNopDto;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;

/**
 * Kiểm thử xung đột đồng thời thực tế (không dùng @Transactional để mỗi luồng chạy giao dịch CSDL riêng):
 * - 4 luồng cùng hủy 1 phiếu -> chỉ 1 thành công, số đã thu không bao giờ bị trừ 2 lần hay âm.
 * - 1 luồng hủy + 1 luồng điều chỉnh cùng 1 phiếu -> chỉ 1 thao tác thành công và tổng tiền luôn khớp tuyệt đối.
 */
@SpringBootTest
@VoiQuyenQuanTri
class XungDotHuyDieuChinhTest {

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired NopTienService nopTienService;
    @Autowired JdbcTemplate jdbc;
    @Autowired KhoanPhaiThuRepository phaiThuRepo;
    @Autowired DbGateway db;

    Long phaiThuId;
    Long lanNopId;

    @BeforeEach
    void chuanBi() {
        donSach();
        CanHo c = canHoService.tao(CuDanTest.canHo("XD101", "80"));
        Ho h = hoService.tao(CuDanTest.ho("HXD1", c.getId(), "Nguyễn Xung Đột"));
        KhoanThu k = khoanThuService.tao(ThuPhiTest.khoanThu("XD_DV", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "500.000"), "admin");
        KyThu ky = kyThuService.lapKy(k.getId(), ThuPhiTest.thang(9, 2026), "admin").kyThu();
        phaiThuId = kyThuService.dsPhaiThu(ky.getId()).stream()
                .filter(p -> p.getHo().getId().equals(h.getId())).findFirst().orElseThrow().getId();

        NopTienForm f = new NopTienForm();
        f.setKhoanPhaiThuId(phaiThuId);
        f.setMaPhien(UUID.randomUUID().toString());
        f.setSoTien("200.000");
        lanNopId = nopTienService.ghi(f, "admin").lanNop().getId();
    }

    @AfterEach
    void donSach() {
        for (String bang : List.of("lan_nop", "khoan_phai_thu", "ky_thu", "dong_gop", "dot_dong_gop", "khoan_thu", "ho", "can_ho", "nhat_ky_kiem_toan")) {
            jdbc.update("delete from " + bang);
        }
    }

    @Test
    void bonLuongCungHuyMotPhieuChiMotThanhCongVaSoDaThuKhop() throws Exception {
        List<Object> kq = GiaoDichNopTienTest.chayCungLucBatLoi(4,
                () -> nopTienService.huy(lanNopId, new HuyGiaoDichForm("Hủy đồng thời"), "admin"));

        long thanhCong = kq.stream().filter(o -> o instanceof LanNopDto).count();
        long biTuChoi = kq.stream().filter(o -> o instanceof NghiepVuException).count();
        assertThat(thanhCong).isEqualTo(1);
        assertThat(biTuChoi).isEqualTo(3);

        BigDecimal soDaThu = layPhaiThu(phaiThuId).getSoDaThu();
        BigDecimal tongHopLe = jdbc.queryForObject(
                "select coalesce(sum(so_tien), 0) from lan_nop where khoan_phai_thu_id = ? and trang_thai = 'HOP_LE'",
                BigDecimal.class, phaiThuId);
        assertThat(soDaThu).isEqualByComparingTo("0");
        assertThat(soDaThu).isEqualByComparingTo(tongHopLe);
    }

    @Test
    void huyVaDieuChinhCungLucMotPhieuChiMotThanhCongVaTongTienKhop() throws Exception {
        java.util.concurrent.CountDownLatch sanSang = new java.util.concurrent.CountDownLatch(2);
        java.util.concurrent.CountDownLatch batDau = new java.util.concurrent.CountDownLatch(1);
        var ctx = org.springframework.security.core.context.SecurityContextHolder.getContext();
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var fHuy = pool.submit(() -> {
                org.springframework.security.core.context.SecurityContextHolder.setContext(ctx);
                sanSang.countDown();
                batDau.await();
                try {
                    return (Object) nopTienService.huy(lanNopId, new HuyGiaoDichForm("Hủy song song"), "admin");
                } catch (Exception e) {
                    return e;
                } finally {
                    org.springframework.security.core.context.SecurityContextHolder.clearContext();
                }
            });
            var fDc = pool.submit(() -> {
                org.springframework.security.core.context.SecurityContextHolder.setContext(ctx);
                sanSang.countDown();
                batDau.await();
                try {
                    return (Object) nopTienService.dieuChinh(lanNopId, new DieuChinhGiaoDichForm("350.000", "Điều chỉnh song song"), "admin");
                } catch (Exception e) {
                    return e;
                } finally {
                    org.springframework.security.core.context.SecurityContextHolder.clearContext();
                }
            });
            sanSang.await();
            batDau.countDown();
            List<Object> kq = List.of(fHuy.get(), fDc.get());

            long thanhCong = kq.stream().filter(o -> o instanceof LanNopDto).count();
            long biTuChoi = kq.stream().filter(o -> o instanceof NghiepVuException).count();
            assertThat(thanhCong).isEqualTo(1);
            assertThat(biTuChoi).isEqualTo(1);

            BigDecimal soDaThu = layPhaiThu(phaiThuId).getSoDaThu();
            BigDecimal tongHopLe = jdbc.queryForObject(
                    "select coalesce(sum(so_tien), 0) from lan_nop where khoan_phai_thu_id = ? and trang_thai = 'HOP_LE'",
                    BigDecimal.class, phaiThuId);
            assertThat(soDaThu).isEqualByComparingTo(tongHopLe);
            assertThat(soDaThu).satisfiesAnyOf(
                    v -> assertThat(v).isEqualByComparingTo("0"),
                    v -> assertThat(v).isEqualByComparingTo("350000"));
        } finally {
            pool.shutdownNow();
        }
    }

    private KhoanPhaiThu layPhaiThu(Long id) {
        return db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.findById(id)).orElseThrow();
    }
}
