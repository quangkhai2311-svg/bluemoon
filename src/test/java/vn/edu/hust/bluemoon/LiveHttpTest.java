package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.hust.bluemoon.cauhinh.baomat.JwtService;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;

/** Kênh cập nhật trực tiếp qua kết nối thật: người dùng đóng tab, rớt mạng lúc nào cũng được. */
@VoiQuyenQuanTri
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class LiveHttpTest {

    @LocalServerPort int cong;
    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    private int so;
    @Autowired JwtService jwt;
    @Autowired JdbcTemplate jdbc;

    @AfterEach
    void don() {
        DonCsdl.nghiepVu(jdbc);
    }

    private final class Tab implements AutoCloseable {
        final Socket s = new Socket("127.0.0.1", cong);
        final StringBuffer nhan = new StringBuffer();

        Tab(String token) throws Exception {
            s.getOutputStream().write(("GET /api/live HTTP/1.1\r\nHost: localhost\r\nAccept: text/event-stream\r\nAuthorization: Bearer " + token + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            Thread.startVirtualThread(() -> {
                byte[] b = new byte[4096];
                try {
                    for (int n; (n = s.getInputStream().read(b)) > 0; ) nhan.append(new String(b, 0, n, StandardCharsets.UTF_8));
                } catch (java.io.IOException daDong) {
                    // tab đã đóng
                }
            });
            cho("ket-noi");
        }

        void cho(String chu) throws InterruptedException {
            for (int i = 0; i < 500 && nhan.indexOf(chu) < 0; i++) Thread.sleep(10);
            assertThat(nhan.toString()).contains(chu);
        }

        /** Đóng ngang (RST) như khi rớt mạng, hoặc đóng êm như khi tắt tab. */
        void dong(boolean ngang) throws Exception {
            if (ngang) s.setSoLinger(true, 0);
            s.close();
        }

        @Override public void close() throws Exception { s.close(); }
    }

    @Test
    void dongTabLucNaoCungKhongLamLoiVaNguoiConLaiVanNhan(CapturedOutput nhatKy) throws Exception {
        long hat = System.nanoTime();
        Random r = new Random(hat);
        String token = jwt.taoToken("admin", jdbc.queryForObject("select phien_ban_xac_thuc from tai_khoan where ten_dang_nhap = 'admin'", Long.class));
        List<Tab> mo = new ArrayList<>();
        try (Tab oLai = new Tab(token)) {
            for (int i = 0; i < 80; i++) {
                switch (r.nextInt(3)) {
                    case 0 -> mo.add(new Tab(token));
                    case 1 -> { if (!mo.isEmpty()) mo.remove(r.nextInt(mo.size())).dong(r.nextBoolean()); }
                    default -> canHoService.tao(CuDanTest.canHo("LV" + ++so, "50"));
                }
                Thread.sleep(r.nextInt(5));
            }
            for (int i = 0; i < 5; i++) { // vài lần ghi thì hệ điều hành mới báo đầu kia đã đóng
                canHoService.tao(CuDanTest.canHo("LV" + ++so, "50"));
                Thread.sleep(40);
            }
            mo.add(oLai);
            mo.forEach(t -> t.nhan.setLength(0));
            hoService.tao(CuDanTest.ho("LV", canHoService.tao(CuDanTest.canHo("LV", "50")).getId(), "Chủ"));
            for (Tab t : mo) t.cho("\"HO\"");
            Thread.sleep(200);
        } finally {
            for (Tab t : mo) t.close();
        }
        assertThat(nhatKy.getOut().lines().filter(d -> d.contains(" ERROR ") || d.contains("Exception:")).toList()).as("hạt " + hat).isEmpty();
    }
}
