package vn.edu.hust.bluemoon;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.LinkedHashMap;
import java.util.Map;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

/**
 * Kiểm thử hộp đen tầng REST API cho ràng buộc đầu vào và hợp đồng lỗi:
 * - Giá trị biên độ dài theo cột CSDL: đúng giới hạn thì nhận, vượt 1 ký tự thì trả 400 kèm lỗi đúng trường
 *   (không được để CSDL từ chối rồi thành 500).
 * - Gom nhiều lỗi trong một lần gửi, mã trùng không phân biệt hoa thường.
 * - Mã trạng thái 400/401/404/405 luôn trả JSON có "thongBao" để giao diện hiển thị được.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RangBuocDauVaoApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired CacheManager cacheManager;
    @Autowired JdbcTemplate jdbc;

    private String token;
    private long canHoId;
    private long hoId;

    @BeforeEach
    void chuanBi() throws Exception {
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
        token = dangNhap("admin", "admin12345");
        canHoId = taoId("/api/can-ho", Map.of("maCanHo", "RB01", "tang", 1, "dienTich", 50));
        hoId = taoId("/api/ho", Map.of("maHo", "HRB01", "canHoId", canHoId, "nguoiDaiDien", "Nguyễn Văn An"));
    }

    @AfterEach
    void donDep() {
        for (String bang : new String[]{"lan_nop", "dong_gop", "khoan_phai_thu", "ky_thu", "dot_dong_gop", "khoan_thu",
                "tam_tru_tam_vang", "bien_dong", "nhan_khau", "ho", "can_ho"}) {
            jdbc.update("delete from " + bang);
        }
        jdbc.update("delete from tai_khoan where ten_dang_nhap <> 'admin'");
        jdbc.update("delete from vai_tro where mac_dinh = false");
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
    }

    // ===================== Hợp đồng lỗi chung =====================

    @Test
    void jsonHongTra400CoThongBao() throws Exception {
        mvc.perform(post("/api/can-ho").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"maCanHo\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.thongBao").isNotEmpty());
    }

    @Test
    void saiKieuDuLieuTrongJsonTra400() throws Exception {
        gui(post("/api/can-ho"), "{\"maCanHo\":\"RB02\",\"tang\":\"tầng hai\",\"dienTich\":50}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.thongBao").isNotEmpty());
    }

    @Test
    void idKhongTonTaiTra404CoThongBao() throws Exception {
        for (String url : new String[]{"/api/can-ho/999999", "/api/ho/999999", "/api/khoan-thu/999999",
                "/api/ky-thu/999999", "/api/nop-tien/999999", "/api/xac-nhan/nop-tien/999999"}) {
            mvc.perform(get(url).header("Authorization", "Bearer " + token))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.thongBao").isNotEmpty());
        }
    }

    @Test
    void duongDanKhongTonTaiTra404Json() throws Exception {
        mvc.perform(get("/api/khong-ton-tai").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.thongBao").isNotEmpty());
    }

    @Test
    void saiPhuongThucTra405Json() throws Exception {
        mvc.perform(delete("/api/can-ho/" + canHoId).header("Authorization", "Bearer " + token))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.thongBao").isNotEmpty());
    }

    @Test
    void tokenRacHoacBiSuaTra401() throws Exception {
        mvc.perform(get("/api/can-ho").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
        // đổi 1 ký tự trong phần chữ ký -> chữ ký không khớp
        char cuoi = token.charAt(token.length() - 2);
        String biSua = token.substring(0, token.length() - 2) + (cuoi == 'A' ? 'B' : 'A') + token.charAt(token.length() - 1);
        mvc.perform(get("/api/can-ho").header("Authorization", "Bearer " + biSua))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/can-ho").header("Authorization", token))
                .andExpect(status().isUnauthorized());
    }

    // ===================== Gom lỗi, trùng mã =====================

    @Test
    void formRongBaoDuMoiTruongBatBuoc() throws Exception {
        gui(post("/api/ho/" + hoId + "/nhan-khau"), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.maNhanKhau").isNotEmpty())
                .andExpect(jsonPath("$.loi.hoTen").isNotEmpty())
                .andExpect(jsonPath("$.loi.ngaySinh").isNotEmpty());
        gui(post("/api/can-ho"), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.maCanHo").isNotEmpty())
                .andExpect(jsonPath("$.loi.dienTich").isNotEmpty());
    }

    @Test
    void chiCoKhoangTrangCoiNhuChuaNhap() throws Exception {
        guiMap(post("/api/ho"), Map.of("maHo", "   ", "canHoId", canHoId, "nguoiDaiDien", "\t "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.maHo").isNotEmpty())
                .andExpect(jsonPath("$.loi.nguoiDaiDien").isNotEmpty());
    }

    @Test
    void maTrungKhongPhanBietHoaThuong() throws Exception {
        guiMap(post("/api/can-ho"), Map.of("maCanHo", " rb01 ", "dienTich", 40))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.maCanHo").value("Mã căn hộ đã tồn tại"));
    }

    // ===================== Giá trị biên độ dài: căn hộ, hộ =====================

    @Test
    void bienMaCanHo20KyTu() throws Exception {
        guiMap(post("/api/can-ho"), Map.of("maCanHo", chuoi(20), "dienTich", 50)).andExpect(status().isCreated());
        guiMap(post("/api/can-ho"), Map.of("maCanHo", "X" + chuoi(20), "dienTich", 50))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.maCanHo").isNotEmpty());
    }

    @Test
    void bienGhiChuCanHo255KyTu() throws Exception {
        guiMap(post("/api/can-ho"), Map.of("maCanHo", "RB03", "dienTich", 50, "ghiChu", chuoi(255))).andExpect(status().isCreated());
        guiMap(post("/api/can-ho"), Map.of("maCanHo", "RB04", "dienTich", 50, "ghiChu", chuoi(256)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.ghiChu").isNotEmpty());
    }

    @Test
    void dienTichVuotCotDecimal8_2() throws Exception {
        guiMap(post("/api/can-ho"), Map.of("maCanHo", "RB05", "dienTich", 999999.99)).andExpect(status().isCreated());
        guiMap(post("/api/can-ho"), Map.of("maCanHo", "RB06", "dienTich", 1000000))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.dienTich").isNotEmpty());
    }

    @Test
    void bienMaHo20KyTu() throws Exception {
        long ch2 = taoId("/api/can-ho", Map.of("maCanHo", "RB07", "dienTich", 50));
        long ch3 = taoId("/api/can-ho", Map.of("maCanHo", "RB08", "dienTich", 50));
        guiMap(post("/api/ho"), Map.of("maHo", chuoi(20), "canHoId", ch2, "nguoiDaiDien", "A")).andExpect(status().isCreated());
        guiMap(post("/api/ho"), Map.of("maHo", "X" + chuoi(20), "canHoId", ch3, "nguoiDaiDien", "A"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.maHo").isNotEmpty());
    }

    @Test
    void taoHoKiemTraNguoiDaiDienVaSoDienThoaiNhuKhiSua() throws Exception {
        long ch2 = taoId("/api/can-ho", Map.of("maCanHo", "RB09", "dienTich", 50));
        guiMap(post("/api/ho"), Map.of("maHo", "HRB09", "canHoId", ch2, "nguoiDaiDien", chuoi(101)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.nguoiDaiDien").isNotEmpty());
        guiMap(post("/api/ho"), Map.of("maHo", "HRB09", "canHoId", ch2, "nguoiDaiDien", "A", "soDienThoai", "gọi tôi đi"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.soDienThoai").isNotEmpty());
    }

    @Test
    void suaHoBienNguoiDaiDien100KyTu() throws Exception {
        guiMap(put("/api/ho/" + hoId), Map.of("nguoiDaiDien", chuoi(100))).andExpect(status().isOk());
        guiMap(put("/api/ho/" + hoId), Map.of("nguoiDaiDien", chuoi(101)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.nguoiDaiDien").isNotEmpty());
    }

    // ===================== Giá trị biên độ dài: nhân khẩu =====================

    @Test
    void bienHoTenNhanKhau100KyTu() throws Exception {
        guiMap(post("/api/ho/" + hoId + "/nhan-khau"), nhanKhau("NKRB01", Map.of("hoTen", chuoi(100)))).andExpect(status().isCreated());
        guiMap(post("/api/ho/" + hoId + "/nhan-khau"), nhanKhau("NKRB02", Map.of("hoTen", chuoi(101))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.hoTen").isNotEmpty());
    }

    @Test
    void bienMaNhanKhau20KyTu() throws Exception {
        guiMap(post("/api/ho/" + hoId + "/nhan-khau"), nhanKhau(chuoi(20), Map.of())).andExpect(status().isCreated());
        guiMap(post("/api/ho/" + hoId + "/nhan-khau"), nhanKhau("X" + chuoi(20), Map.of()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.maNhanKhau").isNotEmpty());
    }

    @Test
    void soCccdVaQuanHeVuotGioiHan() throws Exception {
        guiMap(post("/api/ho/" + hoId + "/nhan-khau"), nhanKhau("NKRB03", Map.of("soCccd", "0".repeat(21))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.soCccd").isNotEmpty());
        guiMap(post("/api/ho/" + hoId + "/nhan-khau"), nhanKhau("NKRB04", Map.of("quanHeChuHo", chuoi(51))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.quanHeChuHo").isNotEmpty());
    }

    @Test
    void ngaySinhKhongTonTaiHoacTuongLai() throws Exception {
        guiMap(post("/api/ho/" + hoId + "/nhan-khau"), nhanKhau("NKRB05", Map.of("ngaySinh", "2023-02-29")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.ngaySinh").value("Ngày sinh không tồn tại"));
        guiMap(post("/api/ho/" + hoId + "/nhan-khau"), nhanKhau("NKRB05", Map.of("ngaySinh", "2999-01-01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.ngaySinh").value("Ngày sinh không được ở tương lai"));
    }

    // ===================== Giá trị biên độ dài: tài khoản, vai trò =====================

    @Test
    void bienHoTenTaiKhoan100KyTu() throws Exception {
        guiMap(post("/api/tai-khoan"), Map.of("tenDangNhap", "rb_tk1", "hoTen", chuoi(100), "matKhau", "matkhau123", "vaiTro", "CHI_XEM"))
                .andExpect(status().isCreated());
        guiMap(post("/api/tai-khoan"), Map.of("tenDangNhap", "rb_tk2", "hoTen", chuoi(101), "matKhau", "matkhau123", "vaiTro", "CHI_XEM"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.hoTen").isNotEmpty());
    }

    @Test
    void bienTenDangNhap3Den50KyTu() throws Exception {
        guiMap(post("/api/tai-khoan"), Map.of("tenDangNhap", "ab", "hoTen", "A", "matKhau", "matkhau123", "vaiTro", "CHI_XEM"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.tenDangNhap").isNotEmpty());
        guiMap(post("/api/tai-khoan"), Map.of("tenDangNhap", "a".repeat(50), "hoTen", "A", "matKhau", "matkhau123", "vaiTro", "CHI_XEM"))
                .andExpect(status().isCreated());
        guiMap(post("/api/tai-khoan"), Map.of("tenDangNhap", "b".repeat(51), "hoTen", "A", "matKhau", "matkhau123", "vaiTro", "CHI_XEM"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.tenDangNhap").isNotEmpty());
    }

    @Test
    void bienTenVaiTro100KyTu() throws Exception {
        guiMap(post("/api/vai-tro"), Map.of("maVaiTro", "RB_VT1", "tenVaiTro", chuoi(100), "quyenChuoi", "ho:r"))
                .andExpect(status().is2xxSuccessful());
        guiMap(post("/api/vai-tro"), Map.of("maVaiTro", "RB_VT2", "tenVaiTro", chuoi(101), "quyenChuoi", "ho:r"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.tenVaiTro").isNotEmpty());
    }

    @Test
    void chuoiQuyenSaiCuPhapTra400DungTruong() throws Exception {
        guiMap(post("/api/vai-tro"), Map.of("maVaiTro", "RB_VT3", "tenVaiTro", "Thử", "quyenChuoi", "ho:x"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.quyenChuoi").isNotEmpty());
    }

    // ===================== Giá trị biên: khoản thu, nộp tiền =====================

    @Test
    void bienMaVaTenKhoanThu() throws Exception {
        guiMap(post("/api/khoan-thu"), khoanThu(chuoi(20), chuoi(100))).andExpect(status().isCreated());
        guiMap(post("/api/khoan-thu"), khoanThu("X" + chuoi(20), "Phí"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.maKhoanThu").isNotEmpty());
        guiMap(post("/api/khoan-thu"), khoanThu("RBKT2", chuoi(101)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.tenKhoanThu").isNotEmpty());
    }

    @Test
    void nopTienBienSoTienVaDoDai() throws Exception {
        long ktId = taoId("/api/khoan-thu", khoanThu("RBKT", "Phí dịch vụ"));
        mvc.perform(post("/api/khoan-thu/" + ktId + "/ky").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"thang\":12,\"nam\":2026}"))
                .andExpect(status().isCreated());
        Long phaiThuId = jdbc.queryForObject("select id from khoan_phai_thu where ho_id = ?", Long.class, hoId);
        // 50 m² x 7.000 = 350.000 đ

        guiMap(post("/api/nop-tien"), nopTien(phaiThuId, "0", Map.of()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.loi.soTien").value("Số tiền phải lớn hơn 0"));
        guiMap(post("/api/nop-tien"), nopTien(phaiThuId, "-1.000", Map.of()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.loi.soTien").value("Số tiền phải lớn hơn 0"));
        guiMap(post("/api/nop-tien"), nopTien(phaiThuId, "1,5", Map.of()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.loi.soTien").isNotEmpty());
        guiMap(post("/api/nop-tien"), nopTien(phaiThuId, "350.001", Map.of()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.loi.soTien").isNotEmpty());
        guiMap(post("/api/nop-tien"), nopTien(phaiThuId, "1", Map.of("nguoiNop", chuoi(101))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.loi.nguoiNop").isNotEmpty());
        guiMap(post("/api/nop-tien"), nopTien(phaiThuId, "1", Map.of("ghiChu", chuoi(256))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.loi.ghiChu").isNotEmpty());
        // biên trên: nộp đúng bằng số còn thiếu, tên và ghi chú dài đúng giới hạn
        guiMap(post("/api/nop-tien"), nopTien(phaiThuId, "350.000", Map.of("nguoiNop", chuoi(100), "ghiChu", chuoi(255))))
                .andExpect(status().isCreated());
        // đã nộp đủ: thêm 1 đồng cũng bị từ chối
        guiMap(post("/api/nop-tien"), nopTien(phaiThuId, "1", Map.of()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.loi.soTien").isNotEmpty());
    }

    @Test
    void maPhienQuaDaiBiTuChoi() throws Exception {
        guiMap(post("/api/nop-tien"), Map.of("khoanPhaiThuId", 1, "maPhien", "x".repeat(37), "soTien", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.thongBao").isNotEmpty());
    }

    // ===================== Tiện ích =====================

    private String dangNhap(String user, String pass) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("tenDangNhap", user, "matKhau", pass))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("token").asText();
    }

    private ResultActions gui(MockHttpServletRequestBuilder req, String json) throws Exception {
        return mvc.perform(req.header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions guiMap(MockHttpServletRequestBuilder req, Map<String, ?> body) throws Exception {
        return gui(req, mapper.writeValueAsString(body));
    }

    private long taoId(String url, Map<String, ?> body) throws Exception {
        String kq = guiMap(post(url), body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(kq).get("id").asLong();
    }

    /** Chuỗi tiếng Việt có dấu đúng n ký tự (độ dài cột VARCHAR tính theo ký tự). */
    private static String chuoi(int n) {
        String mau = "Nguyễn Thị Ánh Tuyết ";
        StringBuilder sb = new StringBuilder();
        while (sb.length() < n) sb.append(mau);
        String s = sb.substring(0, n);
        return s.endsWith(" ") ? s.substring(0, n - 1) + "x" : s;
    }

    private static Map<String, Object> nhanKhau(String ma, Map<String, Object> ghiDe) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maNhanKhau", ma);
        m.put("hoTen", "Trần Văn Bình");
        m.put("ngaySinh", "1990-01-01");
        m.put("gioiTinh", "NAM");
        m.putAll(ghiDe);
        return m;
    }

    private static Map<String, Object> khoanThu(String ma, String ten) {
        return Map.of("maKhoanThu", ma, "tenKhoanThu", ten, "loai", "BAT_BUOC", "cachTinh", "THEO_DIEN_TICH", "donGia", "7.000");
    }

    private static Map<String, Object> nopTien(Long phaiThuId, String soTien, Map<String, Object> ghiDe) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("khoanPhaiThuId", phaiThuId);
        m.put("maPhien", UUID.randomUUID().toString());
        m.put("soTien", soTien);
        m.putAll(ghiDe);
        return m;
    }
}
