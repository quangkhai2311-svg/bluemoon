package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.function.IntFunction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.thuphi.*;

/**
 * NFR-002 (US-003 AC5, rủi ro R-08): ≥ 95/100 lần tìm hộ phản hồi ≤ 2 giây, với 500 hộ và 12.000 giao dịch.
 * Đo trọn yêu cầu web (truy vấn CSDL và dựng trang), CSDL H2 trong bộ nhớ.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HieuNangTest {

    static final int SO_HO = 500;
    static final int SO_THANG = 12;
    static final long NGUONG_MS = 2000;

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuRepository kyThuRepo;

    final RequestPostProcessor thuQuy = user("thuquy").authorities(() -> "XEM_CU_DAN", () -> "XEM_THU_PHI", () -> "GHI_NOP_TIEN");

    /** 500 căn hộ và hộ; 2 khoản × 12 tháng = 24 kỳ; mỗi hộ mỗi kỳ một lần nộp: 500 × 24 = 12.000 giao dịch. */
    @BeforeEach
    void napDuLieu() {
        long g = 1_000_000;
        List<Object[]> canHo = new ArrayList<>(), ho = new ArrayList<>();
        for (int i = 1; i <= SO_HO; i++) {
            canHo.add(new Object[]{g + i, "T%02d%02d".formatted(1 + (i - 1) / 21, 1 + (i - 1) % 21), 1 + (i - 1) / 21,
                    new BigDecimal(50 + i % 70)});
            ho.add(new Object[]{g + i, "H%04d".formatted(i), g + i, "Chủ hộ số " + i, LocalDate.of(2026, 1, 1)});
        }
        jdbc.batchUpdate("insert into can_ho (id, ma_can_ho, tang, dien_tich) values (?,?,?,?)", canHo);
        jdbc.batchUpdate("insert into ho (id, ma_ho, can_ho_id, nguoi_dai_dien, ngay_lap) values (?,?,?,?,?)", ho);

        List<Long> kyIds = new ArrayList<>();
        for (String ma : new String[]{"PDV", "PQL"}) {
            KhoanThu k = khoanThuService.tao(ThuPhiTest.khoanThu(ma, LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7.000"), "canbothu");
            for (int t = 1; t <= SO_THANG; t++) {
                kyIds.add(kyThuRepo.save(new KyThu(k, 2026, t, null, "canbothu", LocalDateTime.now())).getId());
            }
        }
        kyThuRepo.flush();

        List<Object[]> phaiThu = new ArrayList<>(), lanNop = new ArrayList<>();
        long id = g;
        for (Long ky : kyIds) {
            for (int i = 1; i <= SO_HO; i++) {
                id++;
                BigDecimal so = new BigDecimal((50 + i % 70) * 7000);
                phaiThu.add(new Object[]{id, ky, g + i, new BigDecimal(50 + i % 70), so, so, "DA_LAP"});
                lanNop.add(new Object[]{id, UUID.randomUUID().toString(), id, so, "thuquy",
                        Timestamp.valueOf(LocalDateTime.of(2026, 1, 1, 8, 0).plusMinutes(id - g))});
            }
        }
        jdbc.batchUpdate("insert into khoan_phai_thu (id, ky_thu_id, ho_id, dien_tich, so_phai_thu, so_da_thu, trang_thai) values (?,?,?,?,?,?,?)", phaiThu);
        jdbc.batchUpdate("insert into lan_nop (id, ma_phien, khoan_phai_thu_id, so_tien, nguoi_thu, thoi_diem) values (?,?,?,?,?,?)", lanNop);
    }

    @Test
    void NFR002_timHo() throws Exception {
        assertThat(jdbc.queryForObject("select count(*) from lan_nop", Long.class)).isEqualTo(12_000L);
        Random r = new Random(2026);
        // trộn các kiểu tìm: mã hộ, mã căn hộ, tên người đại diện, một phần mã (nhiều kết quả)
        long[] ms = do100Lan(i -> switch (i % 4) {
            case 0 -> get("/ho").param("q", "H%04d".formatted(1 + r.nextInt(SO_HO)));
            case 1 -> get("/ho").param("q", "T%02d%02d".formatted(1 + r.nextInt(23), 1 + r.nextInt(21)));
            case 2 -> get("/ho").param("q", "Chủ hộ số " + (1 + r.nextInt(SO_HO)));
            default -> get("/ho").param("q", "H0" + r.nextInt(5));
        });
        baoCao("Tìm hộ (US-003 AC5)", ms);
    }

    /** Thủ quỹ mở trang khoản phải thu và lịch sử nộp của một hộ (24 khoản, 24 lần nộp). */
    @Test
    void NFR002_xemCongNoCuaHo() throws Exception {
        Random r = new Random(7);
        long[] ms = do100Lan(i -> get("/nop-tien/ho/{id}", 1_000_000 + 1 + r.nextInt(SO_HO)));
        baoCao("Khoản phải thu, lịch sử nộp của hộ", ms);
    }

    long[] do100Lan(IntFunction<MockHttpServletRequestBuilder> yeuCau) throws Exception {
        mvc.perform(yeuCau.apply(0).with(thuQuy)).andExpect(status().isOk()); // khởi động (biên dịch trang lần đầu)
        long[] ms = new long[100];
        for (int i = 0; i < 100; i++) {
            MockHttpServletRequestBuilder rq = yeuCau.apply(i).with(thuQuy);
            long t = System.nanoTime();
            mvc.perform(rq).andExpect(status().isOk());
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
