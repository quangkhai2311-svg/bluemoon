package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.DynamicPropertyRegistry;
import java.util.Properties;
import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;
import vn.edu.hust.bluemoon.cauhinh.baomat.QuyenChuoi;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.SoTien;
import vn.edu.hust.bluemoon.chung.XuatExcel;
import vn.edu.hust.bluemoon.cudan.dto.NgungHoatDongHoForm;
import vn.edu.hust.bluemoon.cudan.dto.KetThucTamTruForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.service.BienDongHoService;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.cudan.service.TamTruService;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;

/** Kiểm thử hồi quy cho các lỗi bảo mật, RBAC, SSE ticket, thu phí, cư dân và tiện ích đã khắc phục. */
@SpringBootTest
@AutoConfigureMockMvc
@VoiQuyenQuanTri
class HoiQuySuaLoiTest {

    /** File cấu hình của test che file thật, nên lấy đúng các dòng management.* đang chạy thật; không lấy gì khác, để khỏi trỏ vào CSDL thật. */
    @DynamicPropertySource
    static void cauHinhGiamSatThat(DynamicPropertyRegistry dangKy) throws IOException {
        var that = new Properties();
        try (var doc = Files.newBufferedReader(Path.of("src/main/resources/application.properties"))) {
            that.load(doc);
        }
        that.stringPropertyNames().stream().filter(k -> k.startsWith("management."))
                .forEach(k -> dangKy.add(k, () -> that.getProperty(k)));
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired CacheManager cache;
    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired BienDongHoService bienDongHoService;
    @Autowired TamTruService tamTruService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired NopTienService nopTienService;

    @BeforeEach
    void chuanBi() {
        don();
    }

    @AfterEach
    void don() {
        for (String bang : List.of("lan_nop", "khoan_phai_thu", "ky_thu", "dong_gop", "dot_dong_gop",
                "don_gia_khoan_thu", "khoan_thu", "tam_tru_tam_vang", "bien_dong")) {
            jdbc.update("delete from " + bang);
        }
        jdbc.update("update ho set chu_ho_id = null");
        for (String bang : List.of("nhan_khau", "ho", "can_ho", "nhat_ky_kiem_toan")) {
            jdbc.update("delete from " + bang);
        }
        jdbc.update("delete from tai_khoan where ten_dang_nhap <> 'admin'");
        jdbc.update("delete from vai_tro where mac_dinh = false");
        cache.getCacheNames().forEach(n -> cache.getCache(n).clear());
    }

    private ResultActions http(MockHttpServletRequestBuilder req) throws Exception {
        var ctx = SecurityContextHolder.getContext();
        try {
            return mvc.perform(req);
        } finally {
            SecurityContextHolder.setContext(ctx);
        }
    }

    private static UserRequestPostProcessor quyen(String ten, String... ds) {
        return user(ten).authorities(Arrays.stream(ds)
                .<GrantedAuthority>map(q -> new SimpleGrantedAuthority("perm:" + q)).toList());
    }

    private String dangNhap(String ten, String mk) throws Exception {
        String body = http(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("tenDangNhap", ten, "matKhau", mk))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("token").asString();
    }

    @Test
    void chanLeoThangQuyenRbacQuaVaiTroVaTaiKhoan() throws Exception {
        // Tạo 1 quản trị viên phụ và 1 tài khoản thường để thử tấn công leo thang
        http(post("/api/tai-khoan").with(quyen("admin", "*:r", "*:w", "*:e"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tenDangNhap\":\"admin2\",\"hoTen\":\"QT 2\",\"matKhau\":\"matkhau123\",\"vaiTro\":\"QUAN_TRI\"}"))
                .andExpect(status().isCreated());
        http(post("/api/tai-khoan").with(quyen("admin", "*:r", "*:w", "*:e"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tenDangNhap\":\"nguoi1\",\"hoTen\":\"Người 1\",\"matKhau\":\"matkhau123\",\"vaiTro\":\"CHI_XEM\"}"))
                .andExpect(status().isCreated());
        Long admin2Id = jdbc.queryForObject("select id from tai_khoan where ten_dang_nhap = 'admin2'", Long.class);
        Long nguoi1Id = jdbc.queryForObject("select id from tai_khoan where ten_dang_nhap = 'nguoi1'", Long.class);
        Long chiXemVtId = jdbc.queryForObject("select id from vai_tro where ma_vai_tro = 'CHI_XEM'", Long.class);

        var keTanCong = quyen("hr", "tai_khoan:r", "tai_khoan:w", "tai_khoan:e", "vai_tro:r", "vai_tro:w");
        // Không thể tự tạo vai trò có quyền mình không có (*:rwe hoặc lan_nop:w)
        http(post("/api/vai-tro").with(keTanCong).contentType(MediaType.APPLICATION_JSON)
                .content("{\"maVaiTro\":\"SIEU_QT\",\"tenVaiTro\":\"S\",\"quyenChuoi\":\"*:rwe\"}"))
                .andExpect(status().isForbidden());
        http(post("/api/vai-tro").with(keTanCong).contentType(MediaType.APPLICATION_JSON)
                .content("{\"maVaiTro\":\"LEO_THANG\",\"tenVaiTro\":\"L\",\"quyenChuoi\":\"lan_nop:w\"}"))
                .andExpect(status().isForbidden());
        // Không thể sửa vai trò sẵn có để tự cấp thêm quyền vượt phạm vi
        http(put("/api/vai-tro/" + chiXemVtId).with(keTanCong).contentType(MediaType.APPLICATION_JSON)
                .content("{\"tenVaiTro\":\"Chỉ xem\",\"quyenChuoi\":\"*:rwe\"}"))
                .andExpect(status().isForbidden());
        // Không thể tạo tài khoản QUAN_TRI hoặc nâng cấp người khác lên QUAN_TRI
        http(post("/api/tai-khoan").with(keTanCong).contentType(MediaType.APPLICATION_JSON)
                .content("{\"tenDangNhap\":\"hackqt\",\"hoTen\":\"H\",\"matKhau\":\"matkhau123\",\"vaiTro\":\"QUAN_TRI\"}"))
                .andExpect(status().isForbidden());
        http(put("/api/tai-khoan/" + nguoi1Id + "/vai-tro").with(keTanCong).contentType(MediaType.APPLICATION_JSON)
                .content("{\"vaiTro\":\"QUAN_TRI\"}"))
                .andExpect(status().isForbidden());
        // Không thể khóa hoặc cấp lại mật khẩu cho quản trị viên phụ
        http(post("/api/tai-khoan/" + admin2Id + "/khoa").with(keTanCong)).andExpect(status().isForbidden());
        http(post("/api/tai-khoan/" + admin2Id + "/mat-khau").with(keTanCong).contentType(MediaType.APPLICATION_JSON)
                .content("{\"matKhauMoi\":\"matkhaumoi123\"}"))
                .andExpect(status().isForbidden());

        // Cấm tạo tài khoản tên "system" và ghi nhật ký khi tạo tài khoản hợp lệ
        http(post("/api/tai-khoan").with(quyen("admin", "*:r", "*:w", "*:e")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"tenDangNhap\":\"System\",\"hoTen\":\"Sys\",\"matKhau\":\"matkhau123\",\"vaiTro\":\"CHI_XEM\"}"))
                .andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("select count(*) from nhat_ky_kiem_toan where hanh_dong = 'TAO_TAI_KHOAN'", Integer.class))
                .isGreaterThanOrEqualTo(2);
    }

    @Test
    void actuatorNhanJwtQuanTriVaHealthKhongLoThongTinNoiBo() throws Exception {
        String adminTok = dangNhap("admin", "admin12345");
        http(post("/api/tai-khoan").header("Authorization", "Bearer " + adminTok).contentType(MediaType.APPLICATION_JSON)
                .content("{\"tenDangNhap\":\"viewer1\",\"hoTen\":\"Xem\",\"matKhau\":\"matkhau123\",\"vaiTro\":\"CHI_XEM\"}"))
                .andExpect(status().isCreated());
        String viewerTok = dangNhap("viewer1", "matkhau123");

        http(get("/actuator/metrics")).andExpect(status().isUnauthorized());
        http(get("/actuator/metrics").header("Authorization", "Bearer " + viewerTok)).andExpect(status().isForbidden());
        http(get("/actuator/metrics").header("Authorization", "Bearer " + adminTok)).andExpect(status().isOk());

        http(get("/actuator")).andExpect(status().isUnauthorized());
        http(get("/actuator").header("Authorization", "Bearer " + viewerTok)).andExpect(status().isForbidden());
        http(get("/actuator").header("Authorization", "Bearer " + adminTok)).andExpect(status().isOk());

        // Ai cũng hỏi được "còn sống không", nhưng CSDL và ổ đĩa thì chỉ người đọc được mọi thứ mới thấy.
        http(get("/actuator/health").header("Authorization", "Bearer " + viewerTok)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP")).andExpect(jsonPath("$.components").doesNotExist());
        http(get("/actuator/health/db").header("Authorization", "Bearer " + viewerTok)).andExpect(status().isNotFound());
        http(get("/actuator/health").header("Authorization", "Bearer " + adminTok)).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.db.details.database").exists());

        http(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("UP"))
                .andExpect(jsonPath("$.mayChu").doesNotExist())
                .andExpect(jsonPath("$.redis").doesNotExist());
    }

    @Test
    void doiMatKhauTraTokenMoiGhiNhatKyVaThuHoiTokenCu() throws Exception {
        String adminTok = dangNhap("admin", "admin12345");
        http(post("/api/tai-khoan").header("Authorization", "Bearer " + adminTok).contentType(MediaType.APPLICATION_JSON)
                .content("{\"tenDangNhap\":\"nguoidoi\",\"hoTen\":\"Người Đổi\",\"matKhau\":\"matkhau123\",\"vaiTro\":\"CHI_XEM\"}"))
                .andExpect(status().isCreated());
        String tokCu = dangNhap("nguoidoi", "matkhau123");

        String body = http(put("/api/ca-nhan/mat-khau").header("Authorization", "Bearer " + tokCu)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"matKhauCu\":\"matkhau123\",\"matKhauMoi\":\"matkhaumoi9\",\"nhapLai\":\"matkhaumoi9\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String tokMoi = json.readTree(body).get("token").asString();

        http(get("/api/auth/me").header("Authorization", "Bearer " + tokCu)).andExpect(status().isUnauthorized());
        http(get("/api/auth/me").header("Authorization", "Bearer " + tokMoi)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select count(*) from nhat_ky_kiem_toan where hanh_dong = 'DOI_MAT_KHAU' and doi_tuong = 'nguoidoi'", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void sseDungVeNganHanMotLanVaTuChoiJwtTrenUrl() throws Exception {
        String adminTok = dangNhap("admin", "admin12345");
        http(post("/api/live/ticket")).andExpect(status().isUnauthorized());
        // Raw JWT trên query string ?token= bị từ chối
        http(get("/api/live?token=" + adminTok)).andExpect(status().isUnauthorized());

        String ticketJson = http(post("/api/live/ticket").header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticket").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String ticket = json.readTree(ticketJson).get("ticket").asString();

        // Dùng lần đầu hợp lệ, dùng lại lần hai bị từ chối 401
        http(get("/api/live?ticket=" + ticket)).andExpect(status().isOk());
        http(get("/api/live?ticket=" + ticket)).andExpect(status().isUnauthorized());
    }

    @Test
    void chanMatKhauQua72ByteUtf8TenCoDauContentTypeSaiVaRequestIdDocHai() throws Exception {
        String adminTok = dangNhap("admin", "admin12345");
        String mkTiengVietDai = "ệ".repeat(30); // 30 ký tự nhưng 90 byte UTF-8
        http(post("/api/tai-khoan").header("Authorization", "Bearer " + adminTok).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("tenDangNhap", "tvdai", "hoTen", "TV", "matKhau", mkTiengVietDai, "vaiTro", "CHI_XEM"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.loi.matKhau").value(containsString("72 byte")));

        // Tên đăng nhập có dấu không khớp admin
        http(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"tenDangNhap\":\"ádmîn\",\"matKhau\":\"admin12345\"}"))
                .andExpect(status().isUnauthorized());

        // 415 và 406 trả mã chuẩn, không trả 500
        http(post("/api/auth/login").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType());
        http(get("/api/health").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable());

        // X-Request-Id chứa ký tự lạ bị thay bằng mã an toàn
        String reqId = http(get("/api/health").header("X-Request-Id", "bad value/with/slashes"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getHeader("X-Request-Id");
        assertThat(reqId).matches("[A-Za-z0-9._-]{1,36}").doesNotContain("bad");
    }

    @Test
    void lanNopDaHuyKhacNoiDungTra409VaBanSaoInPhieuChinhXac() throws Exception {
        Long canId = canHoService.tao(CuDanTest.canHo("HQ1", "50")).getId();
        Ho ho = hoService.tao(CuDanTest.ho("HHQ1", canId, "Nguyễn Văn A"));
        KhoanThu phi = khoanThuService.tao(ThuPhiTest.khoanThu("HQ_DV", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "100.000"), "admin");
        Long kyId = kyThuService.lapKy(phi.getId(), ThuPhiTest.thang(12, 2026), "admin").kyThu().getId();
        KhoanPhaiThu p = kyThuService.dsPhaiThu(kyId).getFirst();

        NopTienForm f = ThuPhiTest.nop(p, "100.000");
        f.setMaPhien("phien-trung-409");
        Long lanId = nopTienService.ghi(f, "admin").lanNop().getId();

        // Xem trước khi chưa in -> laBanSao=false; in lần 1 -> soLanIn=1, laBanSao=false; xem lại -> laBanSao=true; in lần 2 -> laBanSao=true
        String adminTok = dangNhap("admin", "admin12345");
        http(get("/api/xac-nhan/nop-tien/" + lanId).header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk()).andExpect(jsonPath("$.soLanIn").value(0)).andExpect(jsonPath("$.laBanSao").value(false));
        http(post("/api/xac-nhan/nop-tien/" + lanId + "/in").header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk()).andExpect(jsonPath("$.soLanIn").value(1)).andExpect(jsonPath("$.laBanSao").value(false));
        http(get("/api/xac-nhan/nop-tien/" + lanId).header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk()).andExpect(jsonPath("$.soLanIn").value(1)).andExpect(jsonPath("$.laBanSao").value(true));
        http(post("/api/xac-nhan/nop-tien/" + lanId + "/in").header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk()).andExpect(jsonPath("$.soLanIn").value(2)).andExpect(jsonPath("$.laBanSao").value(true));

        // Hủy phiếu rồi gửi lại cùng maPhien nhưng KHÁC số tiền -> phải trả 409 (không bị 400 che mất xung đột)
        HuyGiaoDichForm huy = new HuyGiaoDichForm();
        huy.setLyDo("Nhập sai");
        nopTienService.huy(lanId, huy, "admin");
        http(post("/api/xac-nhan/nop-tien/" + lanId + "/in").header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk()).andExpect(jsonPath("$.soLanIn").value(3))
                .andExpect(jsonPath("$.trangThai").value("DA_HUY"))
                .andExpect(jsonPath("$.lyDoHuy").value("Nhập sai"))
                .andExpect(jsonPath("$.maGiaoDich").isNotEmpty());
        http(post("/api/nop-tien").header("Authorization", "Bearer " + adminTok).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("khoanPhaiThuId", p.getId(), "maPhien", "phien-trung-409", "soTien", "50.000"))))
                .andExpect(status().isConflict());
    }

    @Test
    void moDotVaLapKyKhongDoiQuyenGhiKhoanThuVaChuaLapDuocChanDongHo() throws Exception {
        Long canId = canHoService.tao(CuDanTest.canHo("HQ2", "1")).getId();
        jdbc.update("update can_ho set dien_tich = 0 where id = ?", canId);
        Ho ho = hoService.tao(CuDanTest.ho("HHQ2", canId, "Trần Văn B"));
        KhoanThu batBuoc = khoanThuService.tao(ThuPhiTest.khoanThu("HQ_BB", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7.000"), "admin");
        KhoanThu tuNguyen = khoanThuService.tao(ThuPhiTest.khoanThu("HQ_TN", LoaiKhoanThu.TU_NGUYEN, null, null), "admin");

        // Quyền lập kỳ KHÔNG có khoan_thu:w vẫn lập kỳ được; quyền mở đợt KHÔNG có khoan_thu:w vẫn mở đợt được
        var chiLapKy = quyen("lapky", "khoan_thu:r", "ho:r", "ky_thu:r", "ky_thu:w", "ky_thu:e", "khoan_phai_thu:r", "khoan_phai_thu:w");
        http(post("/api/khoan-thu/" + batBuoc.getId() + "/ky").with(chiLapKy).contentType(MediaType.APPLICATION_JSON)
                .content("{\"thang\":12,\"nam\":2026}"))
                .andExpect(status().isCreated());
        var chiMoDot = quyen("modot", "khoan_thu:r", "dot_dong_gop:w");
        LocalDate nay = LocalDate.now();
        http(post("/api/khoan-thu/" + tuNguyen.getId() + "/dot").with(chiMoDot).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("tenDot", "Đợt 1", "ngayBatDau", nay.toString(), "ngayKetThuc", nay.plusDays(5).toString()))))
                .andExpect(status().isCreated());

        // Hộ đang có khoản CHUA_LAP_DUOC thì không được đóng hộ
        NgungHoatDongHoForm dong = new NgungHoatDongHoForm();
        dong.setNgayDong(nay.toString());
        assertThatThrownBy(() -> bienDongHoService.ngungHoatDongHo(ho.getId(), dong, "admin"))
                .isInstanceOf(NghiepVuException.class)
                .hasMessageContaining("chưa nộp đủ");
    }

    @Test
    void tamTruKhongHoiSinhDotCuVaChanKetThucTrenHoDaDong() {
        Long canId = canHoService.tao(CuDanTest.canHo("HQ3", "60")).getId();
        Ho ho = hoService.tao(CuDanTest.ho("HHQ3", canId, "Lê Thị C"));
        NhanKhau nk = nhanKhauService.them(ho.getId(), CuDanTest.nhanKhau("HQNK1", "Lê Thị C", "1995-01-01"), "admin");
        LocalDate nay = LocalDate.now();

        // Đợt 1: TAM_TRU đã hết hạn; Đợt 2: TAM_VANG mới hơn đã dừng sớm -> không được hồi sinh "Hết hạn tạm trú" từ Đợt 1
        TamTruForm d1 = new TamTruForm();
        d1.setNhanKhauId(nk.getId());
        d1.setLoai(LoaiTamTru.TAM_TRU);
        d1.setTuNgay(nay.minusDays(20).toString());
        d1.setDenNgay(nay.minusDays(10).toString());
        tamTruService.ghi(ho.getId(), d1, "admin");

        TamTruForm d2 = new TamTruForm();
        d2.setNhanKhauId(nk.getId());
        d2.setLoai(LoaiTamTru.TAM_VANG);
        d2.setTuNgay(nay.minusDays(5).toString());
        d2.setDenNgay(nay.plusDays(5).toString());
        Long d2Id = tamTruService.ghi(ho.getId(), d2, "admin").getId();
        tamTruService.ketThuc(ho.getId(), d2Id, new KetThucTamTruForm(nay.minusDays(1).toString()));

        assertThat(tamTruService.cuTru(ho.getId(), nay)).doesNotContainKey(nk.getId());

        // Đóng hộ rồi thì không gọi ketThuc lên đợt của hộ đó được nữa
        TamTruForm d3 = new TamTruForm();
        d3.setNhanKhauId(nk.getId());
        d3.setLoai(LoaiTamTru.TAM_TRU);
        d3.setTuNgay(nay.plusDays(2).toString());
        d3.setDenNgay(nay.plusDays(10).toString());
        Long d3Id = tamTruService.ghi(ho.getId(), d3, "admin").getId();

        NgungHoatDongHoForm dong = new NgungHoatDongHoForm();
        dong.setNgayDong(nay.toString());
        bienDongHoService.ngungHoatDongHo(ho.getId(), dong, "admin");

        assertThatThrownBy(() -> tamTruService.ketThuc(ho.getId(), d3Id, new KetThucTamTruForm(nay.plusDays(3).toString())))
                .isInstanceOf(NghiepVuException.class);
    }

    @Test
    void tienIchSoTienQuyenChuoiVaXuatExcelXuLyBienDung() throws Exception {
        assertThat(SoTien.bangChuTong(new BigDecimal("1001000000000")))
                .isEqualTo("Một nghìn không trăm linh một tỷ đồng");
        assertThat(SoTien.doc("1\u00A0000")).isEqualByComparingTo("1000");
        assertThat(SoTien.doc("1,000.000")).isNull();

        assertThatThrownBy(() -> QuyenChuoi.chuanHoaVaKiemTra("ho:r:extra")).isInstanceOf(NghiepVuException.class);
        assertThatThrownBy(() -> QuyenChuoi.chuanHoaVaKiemTra("ho-bad:r")).isInstanceOf(NghiepVuException.class);
        assertThat(QuyenChuoi.chuanHoaVaKiemTra("ho:r,nhan_khau:rw")).isEqualTo("ho:r,nhan_khau:rw");

        var out = new ByteArrayOutputStream();
        XuatExcel.ghiStream(out, "'History'", List.of("Cot1", "Cot2"), w -> w.ghi(List.of("ok", Double.NaN)));
        assertThat(out.toByteArray()).isNotEmpty();
    }
}
