package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.util.UUID;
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
import tools.jackson.databind.ObjectMapper;

/**
 * Kiểm thử tích hợp REST API toàn bộ Sprint 2 & Sprint 3:
 * US-006 (tạm trú/vắng), US-007 (tra cứu + Excel), US-008/009 (khoản thu, lập kỳ),
 * US-010/011/012/013 (nộp tiền, đóng góp, phiếu xác nhận), US-014/015 (công nợ, thống kê + Excel), US-018 (cá nhân).
 */
@SpringBootTest
@AutoConfigureMockMvc
class Sprint23ApiTest {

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
        jdbc.update("delete from lan_nop");
        jdbc.update("delete from dong_gop");
        jdbc.update("delete from khoan_phai_thu");
        jdbc.update("delete from ky_thu");
        jdbc.update("delete from dot_dong_gop");
        jdbc.update("delete from khoan_thu");
        jdbc.update("delete from tam_tru_tam_vang");
        jdbc.update("delete from bien_dong");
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
                .andReturn();
        return mapper.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void luongDayDuSprint2VaSprint3QuaRestApi() throws Exception {
        String token = login("admin", "admin12345");
        String homNay = LocalDate.now().toString();
        String sau10Ngay = LocalDate.now().plusDays(10).toString();

        // 1. Tạo căn hộ + hộ + nhân khẩu
        long chId = mapper.readTree(mvc.perform(post("/api/can-ho")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maCanHo\":\"S201\",\"tang\":2,\"dienTich\":80}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        long hoId = mapper.readTree(mvc.perform(post("/api/ho")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maHo\":\"HS201\",\"canHoId\":" + chId + ",\"nguoiDaiDien\":\"Nguyễn Văn An\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        long nkId = mapper.readTree(mvc.perform(post("/api/ho/" + hoId + "/nhan-khau")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maNhanKhau\":\"NKS201\",\"hoTen\":\"Nguyễn Văn An\",\"ngaySinh\":\"1985-05-05\",\"gioiTinh\":\"NAM\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // 2. US-006: Ghi tạm trú + US-007: Tra cứu & xuất Excel
        mvc.perform(post("/api/ho/" + hoId + "/tam-tru")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nhanKhauId\":" + nkId + ",\"loai\":\"TAM_TRU\",\"tuNgay\":\"" + homNay + "\",\"denNgay\":\"" + sau10Ngay + "\",\"diaDiem\":\"Hà Nội\"}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/nhan-khau").param("loai", "TAM_TRU").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].maNhanKhau").value("NKS201"));
        byte[] excelNk = mvc.perform(get("/api/nhan-khau/xuat").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(DocExcel.doc(excelNk).size()).isGreaterThanOrEqualTo(2);
        assertThat(DocExcel.doc(excelNk).getFirst()).hasSize(11);
        var trang = DocExcel.doc(mvc.perform(get("/api/nhan-khau/xuat").param("page", "0").param("size", "1")
                        .param("loai", "TAM_TRU").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray());
        assertThat(trang).hasSize(2);
        assertThat(trang.getFirst()).hasSize(9);
        assertThat(trang.get(1).getFirst()).isEqualTo("NKS201");
        assertThat(trang.get(1).get(6)).isEqualTo("HS201 (S201)");
        var sau = DocExcel.doc(mvc.perform(get("/api/nhan-khau/xuat").param("page", "1").param("size", "1")
                        .param("loai", "TAM_TRU").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray());
        assertThat(sau).hasSize(1);

        // 3. US-008 & US-009: Tạo khoản thu bắt buộc, lập kỳ 12/2026
        long ktId = mapper.readTree(mvc.perform(post("/api/khoan-thu")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maKhoanThu\":\"PDV\",\"tenKhoanThu\":\"Phí dịch vụ\",\"loai\":\"BAT_BUOC\",\"cachTinh\":\"THEO_DIEN_TICH\",\"donGia\":\"7.000\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        long kyId = mapper.readTree(mvc.perform(post("/api/khoan-thu/" + ktId + "/ky")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"thang\":12,\"nam\":2026}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lapMoi").value(1))
                .andReturn().getResponse().getContentAsString()).get("kyThu").get("id").asLong();

        long phaiThuId = mapper.readTree(mvc.perform(get("/api/ky-thu/" + kyId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dsPhaiThu[0].soPhaiThu").value(560000))
                .andReturn().getResponse().getContentAsString()).get("dsPhaiThu").get(0).get("id").asLong();

        // 4. US-010/011: Ghi nộp một phần (200.000) bởi người nộp khác chủ hộ + US-013: Giấy xác nhận in đúng chủ hộ
        String maPhien = UUID.randomUUID().toString();
        long lanNopId = mapper.readTree(mvc.perform(post("/api/nop-tien")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"khoanPhaiThuId\":" + phaiThuId + ",\"maPhien\":\"" + maPhien + "\",\"soTien\":\"200.000\",\"nguoiNop\":\"Trần Văn B\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ghiTrung").value(false))
                .andReturn().getResponse().getContentAsString()).get("lanNop").get("id").asLong();

        mvc.perform(get("/api/xac-nhan/nop-tien/" + lanNopId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maPhieu").value("PT-" + lanNopId))
                .andExpect(jsonPath("$.chuHo").value("Nguyễn Văn An"))
                .andExpect(jsonPath("$.nguoiNop").value("Trần Văn B"))
                .andExpect(jsonPath("$.soTien").value(200000))
                .andExpect(jsonPath("$.soTienBangChu").value("Hai trăm nghìn đồng"));

        // 5. US-012: Khoản tự nguyện + mở đợt + ghi đóng góp
        long qkhId = mapper.readTree(mvc.perform(post("/api/khoan-thu")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maKhoanThu\":\"QKH\",\"tenKhoanThu\":\"Quỹ khuyến học\",\"loai\":\"TU_NGUYEN\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        long dotId = mapper.readTree(mvc.perform(post("/api/khoan-thu/" + qkhId + "/dot")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDot\":\"Đợt 2026\",\"ngayBatDau\":\"" + homNay + "\",\"ngayKetThuc\":\"" + sau10Ngay + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        // Mở chi tiết khoản tự nguyện (GET /api/khoan-thu/{id}) -> không được lỗi 500 LazyInitializationException
        mvc.perform(get("/api/khoan-thu/" + qkhId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dsDot[0].tenDot").value("Đợt 2026"));
        long dongGopId = mapper.readTree(mvc.perform(post("/api/dong-gop")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dotId\":" + dotId + ",\"hoId\":" + hoId + ",\"maPhien\":\"" + UUID.randomUUID() + "\",\"soTien\":\"150.000\",\"nguoiDong\":\"Lê Thị C\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("dongGop").get("id").asLong();

        mvc.perform(get("/api/xac-nhan/dong-gop/" + dongGopId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maPhieu").value("DG-" + dongGopId))
                .andExpect(jsonPath("$.chuHo").value("Nguyễn Văn An"))
                .andExpect(jsonPath("$.nguoiNop").value("Lê Thị C"))
                .andExpect(jsonPath("$.soTien").value(150000))
                .andExpect(jsonPath("$.soTienBangChu").value("Một trăm năm mươi nghìn đồng"));

        // 6. US-014 (Công nợ còn thiếu 360.000) + US-015 (Thống kê tổng 350.000 + Excel)
        mvc.perform(get("/api/cong-no").param("thang", "12").param("nam", "2026")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.soHo").value(1))
                .andExpect(jsonPath("$.tongConThieu").value(360000));

        mvc.perform(get("/api/thong-ke").param("tu", homNay).param("den", homNay)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tongBatBuoc").value(200000))
                .andExpect(jsonPath("$.tongTuNguyen").value(150000))
                .andExpect(jsonPath("$.tongCong").value(350000));

        byte[] excelTk = mvc.perform(get("/api/thong-ke/xuat").param("tu", homNay).param("den", homNay)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(DocExcel.doc(excelTk)).anyMatch(row -> row.getFirst().equals("Tổng thực thu") && row.get(4).equals("350000"));

        // 7. US-018: Cá nhân tự xem và cập nhật họ tên
        mvc.perform(get("/api/ca-nhan").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenDangNhap").value("admin"));

        // 8. Phân quyền xuất Excel: tài khoản CHI_XEM được xem thống kê/công nợ nhưng bị chặn 403 khi xuất Excel
        mvc.perform(post("/api/tai-khoan")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"chixem_test\",\"hoTen\":\"Người chỉ xem\",\"matKhau\":\"MatKhau123\",\"vaiTro\":\"CHI_XEM\"}"))
                .andExpect(status().isCreated());
        String tokenXem = login("chixem_test", "MatKhau123");

        mvc.perform(get("/api/cong-no").param("thang", "12").param("nam", "2026")
                        .header("Authorization", "Bearer " + tokenXem))
                .andExpect(status().isOk());
        mvc.perform(get("/api/thong-ke").param("tu", homNay).param("den", homNay)
                        .header("Authorization", "Bearer " + tokenXem))
                .andExpect(status().isOk());
        mvc.perform(get("/api/thong-ke/xuat").param("tu", homNay).param("den", homNay)
                        .header("Authorization", "Bearer " + tokenXem))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/nhan-khau/xuat")
                        .header("Authorization", "Bearer " + tokenXem))
                .andExpect(status().isForbidden());
    }
}
