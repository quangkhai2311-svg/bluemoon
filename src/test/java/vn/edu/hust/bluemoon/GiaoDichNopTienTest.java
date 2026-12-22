package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuRepository;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.thuphi.dto.KetQuaGhiNop;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.repo.LanNopRepository;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;

/**
 * Ghi nộp chạy thật trong giao dịch CSDL riêng (lớp test không bọc @Transactional), để thấy được
 * rollback khi lỗi (US-010 AC4) và hai lần lưu đến cùng lúc (US-011, rủi ro R-03).
 */
@SpringBootTest
@VoiQuyenQuanTri
class GiaoDichNopTienTest {

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired NopTienService nopTienService;
    @Autowired LanNopRepository lanNopRepo;
    @Autowired JdbcTemplate jdbc;
    @Autowired KhoanPhaiThuRepository phaiThuRepo;
    @Autowired DbGateway db;

    Long phaiThuId;

    @BeforeEach
    void chuanBi() {
        CanHo c = canHoService.tao(CuDanTest.canHo("A1203", "75.5"));
        hoService.tao(CuDanTest.ho("H001", c.getId(), "Nguyễn Văn An"));
        KhoanThu k = khoanThuService.tao(ThuPhiTest.khoanThu("PDV", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7.000"), "canbothu");
        KyThu ky = kyThuService.lapKy(k.getId(), ThuPhiTest.thang(12, 2026), "canbothu").kyThu();
        phaiThuId = kyThuService.dsPhaiThu(ky.getId()).getFirst().getId();
    }

    @AfterEach
    void donDep() {
        for (String bang : new String[]{"lan_nop", "khoan_phai_thu", "ky_thu", "dot_dong_gop", "khoan_thu",
                "tam_tru_tam_vang", "bien_dong", "nhan_khau", "ho", "can_ho"}) {
            jdbc.update("delete from " + bang);
        }
    }

    NopTienForm form(String soTien) {
        NopTienForm f = new NopTienForm();
        f.setKhoanPhaiThuId(phaiThuId);
        f.setMaPhien(UUID.randomUUID().toString());
        f.setSoTien(soTien);
        return f;
    }

    /**
     * Số đã thu được cộng trước, rồi mới ghi dòng lần nộp. Ở đây CSDL từ chối dòng lần nộp
     * (tên người thu dài quá cột 50 ký tự), tức là lỗi xảy ra sau khi đã cộng tiền.
     */
    @Test
    void US010_AC4_loiGiuaChungThiKhongGhiGiVaSoConThieuGiuNguyen() {
        assertThatThrownBy(() -> nopTienService.ghi(form("100.000"), "x".repeat(60)))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.queryForObject("select count(*) from lan_nop", Long.class)).isZero();
        KhoanPhaiThu p = layPhaiThu(phaiThuId);
        assertThat(p.getSoDaThu()).isEqualByComparingTo("0");
        assertThat(p.getSoConThieu()).isEqualByComparingTo("528500");
    }

    /** Hai yêu cầu lưu cùng một lần nộp đến gần như cùng lúc (bấm đúp, mạng chậm): chỉ một lần được ghi. */
    @Test
    void US011_haiLanLuuCungLucChiGhiMotLan() throws Exception {
        NopTienForm f = form("528.500");
        List<KetQuaGhiNop> kq = chayCungLuc(4, () -> nopTienService.ghi(f, "thuquy"));
        assertThat(kq).filteredOn(k -> !k.ghiTrung()).hasSize(1);
        assertThat(jdbc.queryForObject("select count(*) from lan_nop", Long.class)).isEqualTo(1);
        assertThat(layPhaiThu(phaiThuId).getSoDaThu()).isEqualByComparingTo("528500");
    }

    /** Hai lần nộp khác nhau đến cùng lúc, tổng vượt số còn thiếu: lần sau bị từ chối, không thu thừa (AC5). */
    @Test
    void US010_AC5_haiLanNopKhacNhauCungLucKhongVuotSoConThieu() throws Exception {
        List<Object> kq = chayCungLucBatLoi(2, () -> nopTienService.ghi(form("300.000"), "thuquy"));
        assertThat(kq).filteredOn(o -> o instanceof KetQuaGhiNop).hasSize(1);
        assertThat(jdbc.queryForObject("select count(*) from lan_nop", Long.class)).isEqualTo(1);
        assertThat(layPhaiThu(phaiThuId).getSoDaThu()).isEqualByComparingTo("300000");
    }

    static <T> List<T> chayCungLuc(int soLuong, Callable<T> viec) throws Exception {
        List<T> kq = new ArrayList<>();
        for (Object o : chayCungLucBatLoi(soLuong, viec)) {
            if (o instanceof Exception e) throw e;
            @SuppressWarnings("unchecked") T t = (T) o;
            kq.add(t);
        }
        return kq;
    }

    static List<Object> chayCungLucBatLoi(int soLuong, Callable<?> viec) throws Exception {
        SecurityContext ctx = SecurityContextHolder.getContext();
        ExecutorService pool = Executors.newFixedThreadPool(soLuong);
        CountDownLatch xuatPhat = new CountDownLatch(1);
        try {
            List<Future<Object>> ds = new ArrayList<>();
            for (int i = 0; i < soLuong; i++) {
                ds.add(pool.submit(() -> {
                    SecurityContextHolder.setContext(ctx);
                    try {
                        xuatPhat.await();
                        return viec.call();
                    } catch (Exception e) {
                        return e;
                    } finally {
                        SecurityContextHolder.clearContext();
                        vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen.donDepLuong();
                    }
                }));
            }
            xuatPhat.countDown();
            List<Object> kq = new ArrayList<>();
            for (Future<Object> f : ds) kq.add(f.get());
            return kq;
        } finally {
            pool.shutdownNow();
        }
    }

    private KhoanPhaiThu layPhaiThu(Long id) {
        return db.doc(KhoanPhaiThu.class, () -> phaiThuRepo.findById(id)).orElseThrow();
    }
}
