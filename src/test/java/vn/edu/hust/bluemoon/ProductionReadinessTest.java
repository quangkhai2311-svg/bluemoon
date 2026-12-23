package vn.edu.hust.bluemoon;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.hust.bluemoon.taikhoan.dto.VaiTroRequest;
import vn.edu.hust.bluemoon.taikhoan.service.VaiTroService;

/** Kiểm chứng 3 trụ cột Production Readiness: Actuator + X-Request-Id, Rate Limit đăng nhập (429), Audit Log bất biến. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ProductionReadinessTest {

    @Autowired MockMvc mvc;
    @Autowired VaiTroService vaiTroService;

    @Test
    void actuatorHealthMoCongKhaiVaCoRequestIdHeader() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.status").value("UP"));

        // /actuator/metrics bị chặn với user chưa đăng nhập
        mvc.perform(get("/actuator/metrics"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void chanBruteForceDangNhapBangHttp429() throws Exception {
        String body = "{\"tenDangNhap\":\"bruteforce_user\",\"matKhau\":\"sai_mat_khau\"}";
        for (int i = 0; i < 20; i++) {
            mvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isUnauthorized());
        }
        // Lần thứ 21 trong cùng 1 phút phải bị chặn 429 Too Many Requests
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.thongBao").exists());
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"perm:*:r", "perm:*:w", "perm:*:e"})
    void ghiVaDocNhatKyKiemToanChoQuanTri() throws Exception {
        vaiTroService.tao(new VaiTroRequest("KIEM_TOAN_TEST", "Kiểm toán thử", "can_ho:r", null));

        mvc.perform(get("/api/nhat-ky")
                        .with(user("admin").authorities(() -> "perm:*:r", () -> "perm:*:w", () -> "perm:*:e")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$[0].hanhDong").value("TAO_VAI_TRO"))
                .andExpect(jsonPath("$[0].doiTuong").value("KIEM_TOAN_TEST"));
    }

    @Test
    void nguoiThuongKhongDocDuocNhatKyKiemToan() throws Exception {
        mvc.perform(get("/api/nhat-ky")
                        .with(user("xem").authorities(() -> "perm:can_ho:r")))
                .andExpect(status().isForbidden());
    }
}
