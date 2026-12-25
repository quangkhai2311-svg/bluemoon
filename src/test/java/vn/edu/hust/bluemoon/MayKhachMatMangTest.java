package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.bluemoon.api.ExcelHttp;
import vn.edu.hust.bluemoon.api.live.LiveService;
import vn.edu.hust.bluemoon.cauhinh.baomat.JwtService;

/** Máy khách biến mất mà không đóng kết nối: máy chủ phải tự dọn, và không được cắt nhầm người mạng chậm. */
@VoiQuyenQuanTri
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"server.tomcat.connection-timeout=1500ms", "bluemoon.live.nhip=100ms"})
@Import(MayKhachMatMangTest.TepLon.class)
class MayKhachMatMangTest {

    static final AtomicInteger DANG_GUI = new AtomicInteger();

    @RestController
    static class TepLon {
        @GetMapping("/api/thu/excel")
        void excel(HttpServletResponse r) throws IOException {
            DANG_GUI.incrementAndGet();
            Random n = new Random(1);
            try {
                ExcelHttp.ghi(r, "a.xlsx", "a", List.of("x"), w -> {
                    for (int i = 0; i < 200_000; i++) w.ghi(List.of(Long.toHexString(n.nextLong()) + Long.toHexString(n.nextLong())));
                });
            } finally {
                DANG_GUI.decrementAndGet();
            }
        }
    }

    @LocalServerPort int cong;
    @Autowired JwtService jwt;
    @Autowired JdbcTemplate jdbc;
    @Autowired LiveService live;

    private Socket goi(String duongDan) throws Exception {
        String token = jwt.taoToken("admin", jdbc.queryForObject("select phien_ban_xac_thuc from tai_khoan where ten_dang_nhap = 'admin'", Long.class));
        Socket s = new Socket();
        s.setReceiveBufferSize(8192);
        s.connect(new InetSocketAddress("127.0.0.1", cong));
        s.getOutputStream().write(("GET " + duongDan + " HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\nAuthorization: Bearer " + token + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        return s;
    }

    private int soKenh() {
        return ((List<?>) ReflectionTestUtils.getField(live, "ketNoi")).size();
    }

    private static boolean cho(int giay, BooleanSupplier dung) throws InterruptedException {
        for (int i = 0; i < giay * 50 && !dung.getAsBoolean(); i++) Thread.sleep(20);
        return dung.getAsBoolean();
    }

    @Test
    void kenhChetDuocDonDuKhongAiSuaDuLieuConKenhSongThiGiuNguyen() throws Exception {
        List<Socket> song = new ArrayList<>();
        List<Socket> chet = new ArrayList<>();
        for (int i = 0; i < 6; i++) (i % 2 == 0 ? song : chet).add(goi("/api/live"));
        assertThat(cho(10, () -> soKenh() == 6)).isTrue();
        for (Socket s : chet) {
            s.setSoLinger(true, 0);
            s.close();
        }
        assertThat(cho(10, () -> soKenh() == 3)).as("số kênh còn: %s", soKenh()).isTrue();
        Thread.sleep(2500); // quá thời gian chờ của Tomcat mà vẫn không ai sửa gì
        assertThat(soKenh()).isEqualTo(3);
        for (Socket s : song) {
            String nhan = new String(s.getInputStream().readNBytes(s.getInputStream().available()), StandardCharsets.UTF_8);
            assertThat(nhan).contains("ket-noi").contains(":nhip").doesNotContain("cap-nhat"); // nhịp không bắt trang tải lại
            s.close();
        }
        assertThat(cho(10, () -> soKenh() == 0)).isTrue();
    }

    @Test
    void khongNhanDuLieuThiBiBoConNhanChamThiVanDu() throws Exception {
        try (Socket cham = goi("/api/thu/excel"); Socket ket1 = goi("/api/thu/excel"); Socket ket2 = goi("/api/thu/excel")) {
            assertThat(cho(20, () -> DANG_GUI.get() == 3)).isTrue();
            var nhan = new ByteArrayOutputStream();
            long batDau = System.nanoTime();
            byte[] b = new byte[16 * 1024];
            for (int n; (n = cham.getInputStream().read(b)) > 0; ) { // tổng cộng lâu hơn nhiều so với thời gian chờ
                nhan.write(b, 0, n);
                Thread.sleep(20);
            }
            byte[] tep = nhan.toByteArray();
            assertThat((System.nanoTime() - batDau) / 1_000_000).isGreaterThan(3000);
            // ExcelHttp gửi Content-Length. Đo riêng phần thân để biết tệp bị cắt hay ZIP bị lỗi.
            String dau = new String(tep, 0, Math.min(tep.length, 16384), StandardCharsets.ISO_8859_1);
            int hetDau = dau.indexOf("\r\n\r\n");
            assertThat(hetDau).as("thiếu header HTTP").isPositive();
            String header = dau.substring(0, hetDau);
            assertThat(header).startsWith("HTTP/1.1 200");
            long kichThuoc = header.lines().filter(l -> l.regionMatches(true, 0, "Content-Length:", 0, 15))
                    .mapToLong(l -> Long.parseLong(l.substring(15).trim())).findFirst().orElseThrow();
            assertThat(tep.length - hetDau - 4L).as("số byte XLSX nhận được").isEqualTo(kichThuoc);
            assertThat(kichThuoc).isGreaterThanOrEqualTo(22L);
            assertThat(Arrays.copyOfRange(tep, tep.length - 22, tep.length - 18))
                    .as("thiếu bản ghi kết thúc ZIP").containsExactly(80, 75, 5, 6);
            assertThat(cho(10, () -> DANG_GUI.get() == 0)).as("còn kẹt: %s", DANG_GUI).isTrue();
        }
    }
}
