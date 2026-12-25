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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.dao.PessimisticLockingFailureException;
import vn.edu.hust.bluemoon.cauhinh.db.ThaoTacThu;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.thuphi.entity.XungDotMaPhienException;
import java.math.BigDecimal;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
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
    @Autowired DbGateway db;
    @Autowired TransactionTemplate giaoDich;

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

    /**
     * Phải thu 80.000. A xem số đã thu lúc còn bằng 0, B nộp 30.000 rồi A mới nộp 60.000. B commit thì A phải bị từ chối;
     * B rollback thì A nộp được. Trước đây sổ từng ghi 60.000 trong khi hai phiếu cộng lại là 90.000.
     */
    @ParameterizedTest
    @CsvSource({"READ_COMMITTED,true", "READ_COMMITTED,false", "REPEATABLE_READ,true", "REPEATABLE_READ,false"})
    void daXemSoCuThiKhongNopVuotVaKhongMatPhieu(Isolation mucCoLap, boolean benKiaCommit) throws Exception {
        jdbc.update("update khoan_phai_thu set so_phai_thu = 80000 where id = ?", phaiThuId);
        var t = new TransactionTemplate(giaoDich.getTransactionManager());
        t.setIsolationLevel(mucCoLap.value());
        List<Object> loi = new ArrayList<>();
        try {
            ThaoTacThu.chay(() -> t.executeWithoutResult(s -> {
                assertThat(db.tim(KhoanPhaiThu.class, phaiThuId).getSoDaThu()).isEqualByComparingTo("0");
                try {
                    chayCungLuc(1, () -> giaoDich.execute(x -> {
                        nopTienService.ghi(form("30.000"), "thuquy");
                        if (!benKiaCommit) x.setRollbackOnly();
                        return true;
                    }));
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
                nopTienService.ghi(form("60.000"), "thuquy");
            }));
        } catch (NghiepVuException | PessimisticLockingFailureException | PersistenceException e) { // H2 ở REPEATABLE_READ tự báo xung đột
            loi.add(e);
        }
        assertThat(loi).hasSize(benKiaCommit ? 1 : 0);
        BigDecimal dung = new BigDecimal(benKiaCommit ? 30000 : 60000);
        assertThat(layPhaiThu(phaiThuId).getSoDaThu()).isEqualByComparingTo(dung);
        assertThat(jdbc.queryForObject("select sum(so_tien) from lan_nop where trang_thai = 'HOP_LE'", BigDecimal.class)).isEqualByComparingTo(dung);
    }

    /** Mất phản hồi rồi gửi lại: cùng nội dung thì báo đã lưu, khác nội dung thì từ chối; tiền chỉ tính một lần. */
    @Test
    void guiLaiCungMaPhienNhungKhacSoTienThiTuChoi() {
        NopTienForm f = form("100.000");
        nopTienService.ghi(f, "thuquy");
        assertThat(nopTienService.ghi(f, "thuquy").ghiTrung()).isTrue();
        f.setSoTien("200.000");
        assertThatThrownBy(() -> nopTienService.ghi(f, "thuquy")).isInstanceOf(XungDotMaPhienException.class);
        assertThat(layPhaiThu(phaiThuId).getSoDaThu()).isEqualByComparingTo("100000");
        assertThat(jdbc.queryForObject("select count(*) from lan_nop", Long.class)).isOne();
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
        return db.tim(KhoanPhaiThu.class, id);
    }
}
