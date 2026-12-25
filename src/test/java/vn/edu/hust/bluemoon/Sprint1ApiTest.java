package vn.edu.hust.bluemoon;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Kiểm thử REST API + JWT của Sprint 1 (US-001, US-002, US-004, US-005, US-016, US-017) với COMMIT thật. */
@SpringBootTest
@AutoConfigureMockMvc
class Sprint1ApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired CacheManager cacheManager;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void xoaCache() {
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
    }

    @AfterEach
    void donDep() {
        jdbc.update("delete from bien_dong");
        jdbc.update("delete from tam_tru_tam_vang");
        jdbc.update("delete from nhan_khau");
        jdbc.update("delete from ho");
        jdbc.update("delete from can_ho");
        jdbc.update("delete from tai_khoan where ten_dang_nhap <> 'admin'");
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
    }

    private String login(String user, String pass) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"" + user + "\",\"matKhau\":\"" + pass + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode node = mapper.readTree(r.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    @Test
    void US016_dangNhapJwtVaChanChuaDangNhap() throws Exception {
        // Chưa có JWT -> 401 JSON
        mvc.perform(get("/api/can-ho")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.thongBao").isNotEmpty());

        // Sai mật khẩu và sai tên đăng nhập -> cùng 1 thông báo 401
        String msg1 = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"admin\",\"matKhau\":\"sai\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String msg2 = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"khong-co\",\"matKhau\":\"admin12345\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(msg1).isEqualTo(msg2);

        // Đúng mật khẩu -> lấy được /api/auth/me
        String token = login("admin", "admin12345");
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nguoiDung.tenDangNhap").value("admin"))
                .andExpect(jsonPath("$.tongQuan.soTaiKhoan").value(1));

        // Tham số sai kiểu (400) phải trả đúng 400 JSON, không bị chuyển thành 401 làm đăng xuất người dùng
        mvc.perform(get("/api/can-ho/khong-phai-so").header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.thongBao").isNotEmpty());
    }

    @Test
    void US017_phanQuyenVaKhoaTaiKhoanThuHoiJwtNgayLapTuc() throws Exception {
        String adminToken = login("admin", "admin12345");

        // Tạo tài khoản chỉ xem
        MvcResult created = mvc.perform(post("/api/tai-khoan")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"xem_api\",\"hoTen\":\"Người xem\",\"matKhau\":\"matkhau123\",\"vaiTro\":\"CHI_XEM\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.matKhau").doesNotExist())
                .andReturn();
        long xemId = mapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        String xemToken = login("xem_api", "matkhau123");
        // Chỉ xem được GET /api/can-ho, bị chặn 403 khi POST /api/can-ho hoặc GET /api/tai-khoan
        mvc.perform(get("/api/can-ho").header("Authorization", "Bearer " + xemToken)).andExpect(status().isOk());
        mvc.perform(post("/api/can-ho").header("Authorization", "Bearer " + xemToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maCanHo\":\"A101\",\"dienTich\":70}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/tai-khoan").header("Authorization", "Bearer " + xemToken))
                .andExpect(status().isForbidden());

        // Admin khóa tài khoản -> JWT cũ của xem_api mất hiệu lực ngay lập tức (401)
        mvc.perform(post("/api/tai-khoan/{id}/khoa", xemId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mvc.perform(get("/api/can-ho").header("Authorization", "Bearer " + xemToken))
                .andExpect(status().isUnauthorized());

        // US-017 AC4: đúng mật khẩu cũng không đăng nhập được nữa; mở khóa thì vào lại được
        String dung = "{\"tenDangNhap\":\"xem_api\",\"matKhau\":\"matkhau123\"}";
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(dung))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.token").doesNotExist());
        mvc.perform(post("/api/tai-khoan/{id}/mo-khoa", xemId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        login("xem_api", "matkhau123");
    }

    @Test
    void US001_US002_US004_US005_luongDayDuCanHoHoNhanKhauBienDong() throws Exception {
        String token = login("admin", "admin12345");

        // US-001: Thêm & sửa căn hộ (kèm kiểm tra phienBan)
        MvcResult chRes = mvc.perform(post("/api/can-ho")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maCanHo\":\"A1203\",\"tang\":12,\"dienTich\":75.5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maCanHo").value("A1203"))
                .andReturn();
        long canHoId = mapper.readTree(chRes.getResponse().getContentAsString()).get("id").asLong();

        // US-002: Thêm hộ gắn căn hộ
        MvcResult hoRes = mvc.perform(post("/api/ho")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maHo\":\"H001\",\"canHoId\":" + canHoId + ",\"nguoiDaiDien\":\"Nguyễn Văn An\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maHo").value("H001"))
                .andReturn();
        long hoId = mapper.readTree(hoRes.getResponse().getContentAsString()).get("id").asLong();

        // US-003: Sửa hộ (PUT /api/ho/{id}) -> không được lỗi 500 LazyInitializationException khi đọc ho.canHo
        mvc.perform(put("/api/ho/{id}", hoId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nguoiDaiDien\":\"Nguyễn Văn An Mới\",\"soDienThoai\":\"0912345678\",\"phienBan\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nguoiDaiDien").value("Nguyễn Văn An Mới"))
                .andExpect(jsonPath("$.maCanHo").value("A1203"));

        // US-004: Thêm nhân khẩu (thử lỗi validation -> 400 + loi chi tiết theo field)
        mvc.perform(post("/api/ho/{id}/nhan-khau", hoId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maNhanKhau\":\"NK01\",\"hoTen\":\"\",\"ngaySinh\":\"2023-02-30\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.hoTen").isNotEmpty())
                .andExpect(jsonPath("$.loi.ngaySinh").isNotEmpty());

        MvcResult nkRes = mvc.perform(post("/api/ho/{id}/nhan-khau", hoId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maNhanKhau\":\"NK01\",\"hoTen\":\"Nguyễn Văn An\",\"ngaySinh\":\"1990-05-10\",\"gioiTinh\":\"NAM\",\"quanHeChuHo\":\"Chủ hộ\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long nkId = mapper.readTree(nkRes.getResponse().getContentAsString()).get("id").asLong();

        // US-005: Ghi chuyển đi & kiểm tra chi tiết hộ có lịch sử biến động
        mvc.perform(post("/api/ho/{id}/nhan-khau/{nkId}/chuyen-di", hoId, nkId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ngayChuyenDi\":\"" + java.time.LocalDate.now() + "\",\"noiChuyenDen\":\"TP HCM\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("DA_CHUYEN_DI"));

        mvc.perform(get("/api/ho/{id}", hoId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dangO", hasSize(0)))
                .andExpect(jsonPath("$.lichSu", hasSize(2)));
    }
}
