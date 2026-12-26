package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/** Tải lại trang hoặc mở thẳng địa chỉ: trình duyệt chưa gửi token, nên mọi trang của giao diện phải cho GET tự do; API thì không. */
@SpringBootTest
@AutoConfigureMockMvc
class DuongDanTrangTest {

    @Autowired MockMvc mvc;

    @Test
    void moiTrangTrongGiaoDienDeuTaiLaiDuoc() throws Exception {
        String app = Files.readString(Path.of("frontend/src/App.jsx"));
        List<String> trang = Pattern.compile("path=\"(/[^\"]*)\"").matcher(app).results()
                .map(m -> m.group(1).replaceAll(":\\w+", "1")).distinct().toList();
        assertThat(trang).hasSizeGreaterThan(10).contains("/vai-tro", "/ho/1");
        for (String t : trang) {
            assertThat(mvc.perform(get(t)).andReturn().getResponse().getStatus()).as(t).isNotIn(401, 403);
        }
        for (String api : List.of("/api/vai-tro", "/api/tai-khoan", "/api/ho", "/trang-la")) {
            assertThat(mvc.perform(get(api)).andReturn().getResponse().getStatus()).as(api).isEqualTo(401);
        }
    }
}
