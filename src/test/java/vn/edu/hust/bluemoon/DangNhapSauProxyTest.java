package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;

/** Chạy Tomcat thật với cấu hình khi đứng sau nginx, vì MockMvc không đi qua bước đọc X-Forwarded-For. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"BLUEMOON_FORWARD_HEADERS=native", "server.forward-headers-strategy=${BLUEMOON_FORWARD_HEADERS:none}",
                "bluemoon.bao-mat.gioi-han-dang-nhap-phut=3"})
@ExtendWith(OutputCaptureExtension.class)
class DangNhapSauProxyTest {

    @Value("${local.server.port}") int cong;
    @Autowired JdbcTemplate jdbc;
    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    @AfterEach
    void don() {
        jdbc.update("delete from nhat_ky_kiem_toan where hanh_dong in ('DANG_NHAP_SAI', 'CHAN_DANG_NHAP')");
    }

    private int dangNhap(String ip, String ten, String matKhau) throws Exception {
        var req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + cong + "/api/auth/login"))
                .header("Content-Type", "application/json").header("X-Forwarded-For", ip)
                .POST(HttpRequest.BodyPublishers.ofString("{\"tenDangNhap\":\"" + ten + "\",\"matKhau\":\"" + matKhau + "\"}")).build();
        return http.send(req, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @Test
    void doMatKhauTuMotMayKhongKhoaDuocAdminOMayKhac() throws Exception {
        for (int i = 0; i < 3; i++) assertThat(dangNhap("203.0.113.9", "admin", "sai")).isEqualTo(401);
        assertThat(dangNhap("203.0.113.9", "admin", "sai")).isEqualTo(429);
        assertThat(dangNhap("203.0.113.9", "admin", "admin12345")).as("đang bị chặn thì đúng mật khẩu cũng không vào").isEqualTo(429);
        assertThat(dangNhap("198.51.100.7", "admin", "admin12345")).as("admin thật ở máy khác vẫn vào được").isEqualTo(200);
        assertThat(dangNhap("192.168.1.20", "admin", "admin12345")).as("máy trong mạng nội bộ").isEqualTo(200);

        List<String> ds = jdbc.queryForList("select concat(hanh_dong, '|', doi_tuong, '|', chi_tiet) from nhat_ky_kiem_toan where hanh_dong in ('DANG_NHAP_SAI', 'CHAN_DANG_NHAP') order by id", String.class);
        assertThat(ds).containsExactly("DANG_NHAP_SAI|admin|Từ địa chỉ 203.0.113.9", "DANG_NHAP_SAI|admin|Từ địa chỉ 203.0.113.9",
                "DANG_NHAP_SAI|admin|Từ địa chỉ 203.0.113.9", "CHAN_DANG_NHAP|admin|Từ địa chỉ 203.0.113.9");
    }

    @Test
    void tenKhongTonTaiThiKhongGhiTenRaDau(CapturedOutput log) throws Exception {
        String goNham = "MatKhau" + UUID.randomUUID();
        assertThat(dangNhap("203.0.113.10", goNham, "x")).isEqualTo(401);
        assertThat(jdbc.queryForObject("select count(*) from nhat_ky_kiem_toan where hanh_dong = 'DANG_NHAP_SAI'", Integer.class)).isZero();
        assertThat(log.getAll()).contains("203.0.113.10").doesNotContainIgnoringCase(goNham);
    }
}
