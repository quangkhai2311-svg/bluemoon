package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import vn.edu.hust.bluemoon.api.live.LiveService;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService;

/**
 * Mất Redis thật, qua một cầu nối nằm giữa ứng dụng và Redis. Chạy khi có Redis: -Dbluemoon.redis.enabled=true -Dspring.data.redis.port=...
 * Máy khác đổi dữ liệu mà máy này không nghe được, giả bằng cách sửa thẳng CSDL và mã đợt trên Redis nhưng không gửi tin.
 */
@SpringBootTest
@EnabledIfSystemProperty(named = "bluemoon.redis.enabled", matches = "true")
@DirtiesContext
@VoiQuyenQuanTri
class MatRedisThatTest {

    static final CauNoi CAU = new CauNoi(System.getProperty("spring.data.redis.host", "127.0.0.1"), Integer.getInteger("spring.data.redis.port", 6379));

    @DynamicPropertySource
    static void quaCauNoi(DynamicPropertyRegistry r) {
        r.add("spring.data.redis.host", () -> "127.0.0.1");
        r.add("spring.data.redis.port", CAU::cong);
    }

    @Autowired TaiKhoanCacheService cache;
    @Autowired CanHoService canHoService;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean LiveService live;

    private String tenCu;

    @BeforeEach
    void chuanBi() {
        tenCu = jdbc.queryForObject("select ho_ten from tai_khoan where ten_dang_nhap = 'admin'", String.class);
        cho(Duration.ofSeconds(10), this::cacheDangDuocDung);
    }

    @AfterEach
    void don() {
        CAU.cat();
        doiTen(tenCu);
        CAU.noi();
        jdbc.update("delete from can_ho where ma_can_ho like 'MR%'");
        cho(Duration.ofSeconds(10), () -> hoTen().equals(tenCu));
    }

    @AfterAll
    static void dong() {
        CAU.cat();
    }

    /** true: đường mạng im lặng, không ai báo là đã đứt. */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void khongNgheDuocLenhXoaThiKhongTraBanCuQuaBonGiay(boolean imLang) {
        if (imLang) CAU.imLang = true;
        else CAU.cat();
        doiTen("Tên mới");
        assertThat(cho(Duration.ofSeconds(20), () -> hoTen().equals("Tên mới"))).isLessThan(Duration.ofSeconds(4).plusMillis(500));
    }

    @Test
    void matRedisThiGhiVanNhanh() throws Exception {
        CAU.cat();
        Thread.sleep(200);
        long t = System.nanoTime();
        for (int i = 0; i < 5; i++) canHoService.tao(CuDanTest.canHo("MR" + i, "50"));
        assertThat(Duration.ofNanos(System.nanoTime() - t)).isLessThan(Duration.ofSeconds(2));
    }

    @Test
    void redisSongLaiThiDungLaiCacheMaKhongTraMucCu() {
        CAU.cat();
        doiTen("Đổi lúc đứt");
        CAU.noi();
        assertThat(cho(Duration.ofSeconds(20), () -> hoTen().equals("Đổi lúc đứt"))).isLessThan(Duration.ofSeconds(5));
        assertThat(cho(Duration.ofSeconds(20), this::cacheDangDuocDung)).isLessThan(Duration.ofSeconds(6));
    }

    @Test
    void manHinhOMayNayVanDuocBaoKhiMatRedisVaTaiLaiHetKhiNgheLai() {
        var canHo = new LiveService.SuKienLive("CAN_HO");
        clearInvocations(live);
        canHoService.tao(CuDanTest.canHo("MR7", "50"));
        verify(live, after(500).times(1)).dayXuongTrinhDuyet(canHo); // tin của chính mình quay về không được báo lần nữa
        CAU.cat();
        canHoService.tao(CuDanTest.canHo("MR8", "50"));
        verify(live, times(2)).dayXuongTrinhDuyet(canHo);
        CAU.noi();
        verify(live, timeout(5000)).dayXuongTrinhDuyet(new LiveService.SuKienLive("ALL"));
    }

    private String hoTen() {
        return cache.lay("admin").orElseThrow().hoTen();
    }

    /** Hai lần hỏi ra cùng một đối tượng nghĩa là lấy từ RAM. */
    private boolean cacheDangDuocDung() {
        return cache.lay("admin").orElseThrow() == cache.lay("admin").orElseThrow();
    }

    private void doiTen(String ten) {
        jdbc.update("update tai_khoan set ho_ten = ? where ten_dang_nhap = 'admin'", ten);
        CAU.thangToiRedis("SET bluemoon:dot-cache:taiKhoanAuth " + UUID.randomUUID());
    }

    private static Duration cho(Duration toiDa, BooleanSupplier xong) {
        long t = System.nanoTime();
        while (!xong.getAsBoolean()) {
            assertThat(Duration.ofNanos(System.nanoTime() - t)).isLessThan(toiDa);
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }
        return Duration.ofNanos(System.nanoTime() - t);
    }

    static final class CauNoi {
        private final String mayRedis;
        private final int congRedis;
        private final int cong;
        private volatile ServerSocket cua;
        private final Set<Socket> dangMo = ConcurrentHashMap.newKeySet();
        volatile boolean imLang;

        CauNoi(String mayRedis, int congRedis) {
            this.mayRedis = mayRedis;
            this.congRedis = congRedis;
            cong = mo(0);
        }

        int cong() {
            return cong;
        }

        /** Một lệnh của máy khác, không đi qua cầu. */
        void thangToiRedis(String lenh) {
            try (Socket s = new Socket(mayRedis, congRedis)) {
                s.getOutputStream().write((lenh + "\r\n").getBytes(StandardCharsets.US_ASCII));
                assertThat(s.getInputStream().read()).isEqualTo('+');
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }

        private int mo(int congMuon) {
            try {
                ServerSocket moi = new ServerSocket();
                moi.setReuseAddress(true);
                moi.bind(new InetSocketAddress("127.0.0.1", congMuon));
                cua = moi;
                Thread.ofVirtual().start(() -> don(moi));
                return moi.getLocalPort();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }

        /** Đóng cả cổng nên nối lại bị từ chối, như khi Redis đã chết. */
        void cat() {
            try {
                cua.close();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            dangMo.forEach(CauNoi::dongLai);
            dangMo.clear();
        }

        /** Hết im lặng thì kết nối cũ coi như hỏng, giống tường lửa đã quên nó. */
        void noi() {
            if (imLang) cat();
            imLang = false;
            if (cua.isClosed()) mo(cong);
        }

        private void don(ServerSocket cuaNay) {
            while (!cuaNay.isClosed()) {
                try {
                    Socket a = cuaNay.accept();
                    Socket b = new Socket(mayRedis, congRedis);
                    dangMo.add(a);
                    dangMo.add(b);
                    Thread.ofVirtual().start(() -> chep(a, b));
                    Thread.ofVirtual().start(() -> chep(b, a));
                } catch (IOException e) {
                    // cửa đã đóng hoặc Redis chưa sẵn sàng
                }
            }
        }

        private void chep(Socket tu, Socket den) {
            byte[] dem = new byte[8192];
            try {
                for (int n; (n = tu.getInputStream().read(dem)) >= 0; ) if (!imLang) den.getOutputStream().write(dem, 0, n);
            } catch (IOException e) {
                // bị cắt
            }
            dongLai(tu);
            dongLai(den);
        }

        private static void dongLai(Socket s) {
            try {
                s.close();
            } catch (IOException e) {
                // đã đóng
            }
        }
    }
}
