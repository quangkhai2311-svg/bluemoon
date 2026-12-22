package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.function.IntConsumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.KiemTra;
import vn.edu.hust.bluemoon.cudan.repo.HoRepository;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LanNop;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuRepository;
import vn.edu.hust.bluemoon.thuphi.repo.KyThuRepository;
import vn.edu.hust.bluemoon.thuphi.repo.LanNopRepository;
import vn.edu.hust.bluemoon.thuphi.service.CongNoService;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.ThongKeService;

/**
 * NFR-002 (US-003 AC5, US-014 AC4, rủi ro R-08): ≥ 95/100 lần tìm hộ, lọc hộ còn thiếu phản hồi ≤ 2 giây,
 * với 500 hộ và 12.000 giao dịch.
 */
@SpringBootTest
@Transactional
@VoiQuyenQuanTri
class HieuNangTest {

    static final int SO_HO = 500;
    static final int SO_THANG = 12;
    static final long NGUONG_MS = 2000;

    @Autowired JdbcTemplate jdbc;
    @Autowired HoRepository hoRepo;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KhoanPhaiThuRepository phaiThuRepo;
    @Autowired LanNopRepository lanNopRepo;
    @Autowired CongNoService congNoService;
    @Autowired ThongKeService thongKeService;
    @Autowired KyThuRepository kyThuRepo;
    @Autowired DbGateway dbGateway;

    @BeforeEach
    void napDuLieu() {
        long g = 1_000_000;
        List<Object[]> canHo = new ArrayList<>(), ho = new ArrayList<>();
        for (int i = 1; i <= SO_HO; i++) {
            canHo.add(new Object[]{g + i, "T%02d%02d".formatted(1 + (i - 1) / 21, 1 + (i - 1) % 21), 1 + (i - 1) / 21,
                    new BigDecimal(50 + i % 70)});
            ho.add(new Object[]{g + i, "H%04d".formatted(i), g + i, g + i, "Chủ hộ số " + i, LocalDate.of(2026, 1, 1)});
        }
        jdbc.batchUpdate("insert into can_ho (id, ma_can_ho, tang, dien_tich) values (?,?,?,?)", canHo);
        jdbc.batchUpdate("insert into ho (id, ma_ho, can_ho_id, can_ho_dang_o_id, nguoi_dai_dien, ngay_lap) values (?,?,?,?,?,?)", ho);

        List<Long> kyIds = new ArrayList<>();
        for (String ma : new String[]{"PDV", "PQL"}) {
            KhoanThu k = khoanThuService.tao(ThuPhiTest.khoanThu(ma, LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7.000"), "canbothu");
            for (int t = 1; t <= SO_THANG; t++) {
                int thang = t;
                kyIds.add(dbGateway.ghi(KyThu.class,
                        () -> kyThuRepo.save(new KyThu(k, 2026, thang, null, "canbothu", LocalDateTime.now()))).getId());
            }
        }
        dbGateway.ghi(KyThu.class, kyThuRepo::flush);

        List<Object[]> phaiThu = new ArrayList<>(), lanNop = new ArrayList<>();
        long id = g;
        for (Long ky : kyIds) {
            for (int i = 1; i <= SO_HO; i++) {
                id++;
                BigDecimal so = new BigDecimal((50 + i % 70) * 7000);
                BigDecimal daNop = i % 4 == 0 ? so.divide(BigDecimal.TWO) : so;
                phaiThu.add(new Object[]{id, ky, g + i, new BigDecimal(50 + i % 70), so, daNop, "DA_LAP"});
                lanNop.add(new Object[]{id, UUID.randomUUID().toString(), id, daNop, "thuquy",
                        Timestamp.valueOf(LocalDateTime.of(2026, 1, 1, 8, 0).plusMinutes(id - g))});
            }
        }
        jdbc.batchUpdate("insert into khoan_phai_thu (id, ky_thu_id, ho_id, dien_tich, so_phai_thu, so_da_thu, trang_thai) values (?,?,?,?,?,?,?)", phaiThu);
        jdbc.batchUpdate("insert into lan_nop (id, ma_phien, khoan_phai_thu_id, so_tien, nguoi_thu, thoi_diem) values (?,?,?,?,?,?)", lanNop);
    }

    @Test
    void NFR002_timHo() {
        assertThat(jdbc.queryForObject("select count(*) from lan_nop", Long.class)).isEqualTo(12_000L);
        Random r = new Random(2026);
        long[] ms = do100Lan(i -> {
            String q = switch (i % 4) {
                case 0 -> "H%04d".formatted(1 + r.nextInt(SO_HO));
                case 1 -> "T%02d%02d".formatted(1 + r.nextInt(23), 1 + r.nextInt(21));
                case 2 -> "Chủ hộ số " + (1 + r.nextInt(SO_HO));
                default -> "H0" + r.nextInt(5);
            };
            dbGateway.doc(Ho.class, () -> hoRepo.timKiemDto(KiemTra.mauChua(q), PageRequest.of(0, 50)));
        });
        baoCao("Tìm hộ DTO (US-003 AC5)", ms);
    }

    @Test
    void NFR002_xemCongNoCuaHo() {
        Random r = new Random(7);
        long[] ms = do100Lan(i -> {
            long hoId = 1_000_000 + 1 + r.nextInt(SO_HO);
            dbGateway.doc(KhoanPhaiThu.class, () -> phaiThuRepo.dsDtoCuaHo(hoId));
            dbGateway.doc(LanNop.class, () -> lanNopRepo.cuaHoDto(hoId));
        });
        baoCao("Khoản phải thu, lịch sử nộp DTO của hộ", ms);
    }

    @Test
    void NFR002_locHoConThieu() {
        Random r = new Random(14);
        long[] ms = do100Lan(i -> congNoService.locConThieu(1 + r.nextInt(SO_THANG), 2026, null));
        baoCao("Lọc hộ còn thiếu theo kỳ (US-014 AC4)", ms);
    }

    @Test
    void NFR002_thongKeThucThu() {
        long[] ms = do100Lan(i -> thongKeService.thongKe("2026-01-01", "2026-12-31"));
        baoCao("Thống kê thực thu cả năm (US-015)", ms);
    }

    long[] do100Lan(IntConsumer tacVu) {
        tacVu.accept(0);
        long[] ms = new long[100];
        for (int i = 0; i < 100; i++) {
            long t = System.nanoTime();
            tacVu.accept(i);
            ms[i] = (System.nanoTime() - t) / 1_000_000;
        }
        return ms;
    }

    static void baoCao(String ten, long[] ms) {
        long[] s = ms.clone();
        Arrays.sort(s);
        long dat = Arrays.stream(ms).filter(x -> x <= NGUONG_MS).count();
        System.out.printf("[NFR-002] %s: %d/100 lần ≤ %d ms; trung vị %d ms, p95 %d ms, chậm nhất %d ms%n",
                ten, dat, NGUONG_MS, s[49], s[94], s[99]);
        assertThat(dat).as("số lần phản hồi ≤ 2 giây").isGreaterThanOrEqualTo(95);
    }
}
