package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cache.CacheManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import tools.jackson.databind.ObjectMapper;

/**
 * Benchmark hiệu năng thực tế qua Tomcat HTTP thật (RANDOM_PORT) với nhiều người dùng đồng thời:
 * - Dữ liệu NFR-002: 500 căn hộ, 500 hộ, 12.000 giao dịch.
 * - 20 người dùng ảo chạy song song bằng Virtual Threads qua HTTP thật + JWT Bearer.
 * - Đo cả 2 chế độ:
 *   1. Thuần server thật (Tomcat + Virtual Threads + JWT + Caffeine + CQRS Read + Composite Index).
 *   2. Có mô phỏng độ trễ mạng Internet (28–38 ms theo ping 1.1.1.1) + đọc trang đĩa SSD khi miss RAM (2–6 ms).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HieuNangThucTeTest {

    static final int SO_HO = 500;
    static final int SO_THANG = 12;
    static final int SO_NGUOI_DUNG_DONG_THOI = Integer.getInteger("bluemoon.bench.vu", 20);
    static final int TONG_REQUEST = Integer.getInteger("bluemoon.bench.req", 200);
    static final long NGUONG_MS = 2000;

    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper mapper;
    @Autowired CacheManager cacheManager;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping anhXa;

    HttpClient http;
    String token;

    @BeforeEach
    void chuanBi() throws Exception {
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
        donDepDb();
        nap500Ho12000GiaoDich();
        http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        token = dangNhap("admin", "admin12345");
    }

    @AfterEach
    void donDep() {
        donDepDb();
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
    }

    private void donDepDb() {
        for (String bang : new String[]{"dong_gop", "lan_nop", "khoan_phai_thu", "ky_thu", "dot_dong_gop",
                "khoan_thu", "tam_tru_tam_vang", "bien_dong", "nhan_khau", "ho", "can_ho"}) {
            jdbc.update("delete from " + bang);
        }
    }

    private void nap500Ho12000GiaoDich() {
        long g = 2_000_000;
        List<Object[]> canHo = new ArrayList<>(), ho = new ArrayList<>();
        for (int i = 1; i <= SO_HO; i++) {
            canHo.add(new Object[]{g + i, "T%02d%02d".formatted(1 + (i - 1) / 21, 1 + (i - 1) % 21),
                    1 + (i - 1) / 21, new BigDecimal(50 + i % 70)});
            ho.add(new Object[]{g + i, "H%04d".formatted(i), g + i, g + i, "Chủ hộ số " + i, LocalDate.of(2026, 1, 1)});
        }
        jdbc.batchUpdate("insert into can_ho (id, ma_can_ho, tang, dien_tich) values (?,?,?,?)", canHo);
        jdbc.batchUpdate("insert into ho (id, ma_ho, can_ho_id, can_ho_dang_o_id, nguoi_dai_dien, ngay_lap) values (?,?,?,?,?,?)", ho);

        jdbc.update("insert into khoan_thu (id, ma_khoan_thu, ten_khoan_thu, loai, cach_tinh, don_gia, nguoi_tao, thoi_diem_tao) values (?,?,?,?,?,?,?,?)",
                g + 1, "PDV", "Phí dịch vụ", "BAT_BUOC", "THEO_DIEN_TICH", new BigDecimal("7000"), "admin", Timestamp.valueOf(LocalDateTime.now()));
        jdbc.update("insert into khoan_thu (id, ma_khoan_thu, ten_khoan_thu, loai, cach_tinh, don_gia, nguoi_tao, thoi_diem_tao) values (?,?,?,?,?,?,?,?)",
                g + 2, "PQL", "Phí quản lý", "BAT_BUOC", "THEO_DIEN_TICH", new BigDecimal("7000"), "admin", Timestamp.valueOf(LocalDateTime.now()));

        List<Long> kyIds = new ArrayList<>();
        long kySeq = g;
        for (long ktId : new long[]{g + 1, g + 2}) {
            for (int t = 1; t <= SO_THANG; t++) {
                kySeq++;
                jdbc.update("insert into ky_thu (id, khoan_thu_id, nam, thang, don_gia, cach_tinh, nguoi_lap, thoi_diem_lap) values (?,?,?,?,?,?,?,?)",
                        kySeq, ktId, 2026, t, new BigDecimal("7000"), "THEO_DIEN_TICH", "admin", Timestamp.valueOf(LocalDateTime.now()));
                kyIds.add(kySeq);
            }
        }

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

    private String dangNhap(String user, String pass) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"tenDangNhap\":\"" + user + "\",\"matKhau\":\"" + pass + "\"}"))
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        assertThat(res.statusCode()).isEqualTo(200);
        return mapper.readTree(res.body()).get("token").asText();
    }

    @Test
    void benchmarkNhieuNguoiDungQuaTomcatThatVaMoPhongMangDia() throws Exception {
        // Warm-up 5 request để JIT & HikariCP nóng máy
        for (int i = 0; i < 5; i++) goiApi("/api/ho?q=H0001");

        // 1. Đo thuần Tomcat HTTP thật + 20 người dùng đồng thời (không delay mạng/đĩa giả)
        chayBenchmark("Tomcat HTTP thật (LAN/Loopback)", false);

        // 2. Đo có mô phỏng mạng Internet (28–38 ms theo ping 1.1.1.1) + đọc trang đĩa SSD miss RAM (2–6 ms)
        chayBenchmark("Mô phỏng thực tế (Internet 28-38ms + SSD I/O 2-6ms)", true);
    }

    /**
     * Mở một trang danh sách không được lội qua cả bảng giao dịch: chậm dần theo năm tháng và khi đông người thì kéo mọi màn hình khác chậm theo.
     * Tự tìm mọi địa chỉ có phân trang nên màn hình mới cũng bị xét. Đếm số dòng CSDL phải đọc nên không phụ thuộc máy nhanh hay chậm.
     */
    @Test
    void moMotTrangKhongDocCaBangGiaoDich() throws Exception {
        assumeTrue(jdbc.execute((java.sql.Connection c) -> c.getMetaData().getDatabaseProductName()).equals("MySQL"), "chỉ MySQL đếm được số dòng đã đọc");
        jdbc.execute("analyze table lan_nop, khoan_phai_thu, ky_thu, khoan_thu, ho, can_ho");
        TreeSet<String> duong = new TreeSet<>();
        anhXa.getHandlerMethods().forEach((m, ham) -> {
            if (!m.getMethodsCondition().getMethods().contains(RequestMethod.GET)) return;
            if (Arrays.stream(ham.getMethodParameters()).noneMatch(p -> p.hasParameterAnnotation(RequestParam.class)
                    && "size".equals(p.getParameter().getName()))) return;
            m.getPatternValues().forEach(d -> duong.add(d.replace("/ky-thu/{id}", "/ky-thu/2000001")));
        });
        duong.removeIf(d -> d.contains("{"));
        assertThat(duong).contains("/api/nop-tien", "/api/cong-no", "/api/ho", "/api/ky-thu/2000001");
        Map<String, Long> quaNhieu = new TreeMap<>();
        for (String d : duong) {
            String url = d + "?page=0&size=20" + (d.equals("/api/cong-no") ? "&thang=6&nam=2026" : "");
            long truoc = soDongDaDoc();
            assertThat(goiApi(url)).as(url).isEqualTo(200);
            long doc = soDongDaDoc() - truoc;
            if (doc > SO_HO * SO_THANG) quaNhieu.put(url, doc);
        }
        assertThat(quaNhieu).as("số dòng đọc cho một trang 20 dòng").isEmpty();
    }

    private long soDongDaDoc() {
        return jdbc.queryForObject("select sum(count_fetch) from performance_schema.table_io_waits_summary_by_table where object_schema = database()", Long.class);
    }

    private void chayBenchmark(String ten, boolean moPhongMangVaDia) throws Exception {
        long[] latenciesMs = new long[TONG_REQUEST];
        int[] loi = {0};
        Semaphore gioiHanVu = new Semaphore(SO_NGUOI_DUNG_DONG_THOI);
        long batDauTong = System.nanoTime();

        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> futures = new ArrayList<>(TONG_REQUEST);
            for (int i = 0; i < TONG_REQUEST; i++) {
                final int idx = i;
                futures.add(pool.submit(() -> {
                    gioiHanVu.acquireUninterruptibly();
                    try {
                        ThreadLocalRandom r = ThreadLocalRandom.current();
                        String path = switch (idx % 4) {
                            case 0 -> "/api/ho?q=H%04d".formatted(1 + r.nextInt(SO_HO));
                            case 1 -> "/api/ho?q=T%02d%02d".formatted(1 + r.nextInt(23), 1 + r.nextInt(21));
                            case 2 -> "/api/can-ho?page=0&size=50";
                            default -> "/api/auth/me";
                        };
                        long t0 = System.nanoTime();
                        if (moPhongMangVaDia) {
                            // Mô phỏng RTT mạng Internet (28–38 ms) + SSD page-miss I/O (2–6 ms)
                            Thread.sleep(r.nextInt(28, 39) + r.nextInt(2, 7));
                        }
                        int status = goiApi(path);
                        latenciesMs[idx] = (System.nanoTime() - t0) / 1_000_000;
                        if (status != 200) {
                            synchronized (loi) { loi[0]++; }
                        }
                    } catch (Exception e) {
                        synchronized (loi) { loi[0]++; }
                    } finally {
                        gioiHanVu.release();
                    }
                }));
            }
            for (Future<?> f : futures) f.get();
        }

        double tongGiay = (System.nanoTime() - batDauTong) / 1_000_000_000.0;
        double rps = TONG_REQUEST / tongGiay;
        long[] s = latenciesMs.clone();
        Arrays.sort(s);
        long dat = Arrays.stream(s).filter(x -> x <= NGUONG_MS).count();
        System.out.printf("[BENCHMARK] %s | %d req (%d VU) | lỗi=%d | RPS=%.1f req/s | p50=%d ms, p95=%d ms, p99=%d ms, max=%d ms | đạt NFR-002: %d/%d%n",
                ten, TONG_REQUEST, SO_NGUOI_DUNG_DONG_THOI, loi[0], rps, s[s.length / 2], s[(int) (s.length * 0.95)],
                s[(int) (s.length * 0.99)], s[s.length - 1], dat, TONG_REQUEST);

        assertThat(loi[0]).as("không có lỗi HTTP").isZero();
        assertThat(dat * 100.0 / TONG_REQUEST).as("tỷ lệ phản hồi ≤ 2 giây").isGreaterThanOrEqualTo(95.0);
    }

    private int goiApi(String path) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .header("Authorization", "Bearer " + token)
                .GET()
                .build();
        return http.send(req, HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
