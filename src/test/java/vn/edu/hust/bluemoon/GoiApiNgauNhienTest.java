package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import tools.jackson.databind.ObjectMapper;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;

/**
 * Tự tìm mọi API đang có rồi gọi với giá trị ngẫu nhiên, phần lớn hợp lý, một phần kỳ quặc. Không biết trước API nào có luật gì,
 * nên API thêm sau cũng tự được thử. Hai điều phải luôn đúng: không bao giờ trả lỗi 5xx, và {@link BatBien} còn nguyên.
 */
@SpringBootTest
@AutoConfigureMockMvc
@VoiQuyenQuanTri
class GoiApiNgauNhienTest {

    private static final String[] CHU_LA = {"", " ", "\t\n", "x".repeat(256), "x".repeat(70_000), "😀", "\u0000", "\u00a0", "\u200b", "\u3000 \u0001", "' or 1=1 --", "%", "_", "null",
            "<script>", "\u202e", "Nguyễn Văn A", "a\uFFFFb", "_x0041_", "dòng 1\r\ndòng 2", "<b>&\"'", "=1+1", "0012", "-1", "NaN"};
    private static final String[] TIEN = {"1.000", "7.000", "30.000", "1000", "490.000", "500", "0", "-5.000", "1,5", "1.5", "1e9", "999999999999999",
            "99999999999999999999999", "٣٠٠٠", "+5", " 5.000 ", "0,01"};
    private static final String[] NGAY_LA = {"2026-02-30", "0000-00-00", "0001-01-01", "9999-12-31", "+999999999-12-31", "-0001-01-01", "24/12/2026", "2026-1-1"};

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping duongDi;
    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;

    @Autowired CacheManager cache;

    private List<Map<String, Object>> vaiTroGoc;
    private Random r;
    private String token;
    private Long hoDangXet;
    private final Map<String, List<Long>> id = new TreeMap<>();

    private record Api(HttpMethod kieu, String duong, HandlerMethod ham) {}

    @BeforeEach
    void chuanBi() {
        don();
        for (int i = 0; i < 5; i++) {
            Long h = hoService.tao(CuDanTest.ho("NN" + i, canHoService.tao(CuDanTest.canHo("NN" + i, "70")).getId(), "Chủ")).getId();
            for (int j = 0; j < 3; j++) nhanKhauService.them(h, CuDanTest.nhanKhau("NN" + i + j, "Người " + j, "1990-01-01"), "admin");
        }
        canHoService.tao(CuDanTest.canHo("TRONG", "50"));
        Long phi = khoanThuService.tao(ThuPhiTest.khoanThu("NNP", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7.000"), "admin").getId();
        kyThuService.lapKy(phi, ThuPhiTest.thang(11, 2026), "admin");
        Long quy = khoanThuService.tao(ThuPhiTest.khoanThu("NNQ", LoaiKhoanThu.TU_NGUYEN, null, null), "admin").getId();
        var f = new DotDongGopForm();
        f.setTenDot("Đợt");
        f.setNgayBatDau(LocalDate.now().toString());
        f.setNgayKetThuc(LocalDate.now().toString());
        khoanThuService.moDot(quy, f, "admin");
    }

    @AfterEach
    void don() {
        for (String bang : List.of("dong_gop", "dot_dong_gop", "lan_nop", "khoan_phai_thu", "ky_thu", "don_gia_khoan_thu", "khoan_thu",
                "tam_tru_tam_vang", "bien_dong")) jdbc.update("delete from " + bang);
        jdbc.update("update ho set chu_ho_id = null");
        for (String bang : List.of("nhan_khau", "ho", "can_ho", "nhat_ky_kiem_toan")) jdbc.update("delete from " + bang);
        jdbc.update("delete from tai_khoan where ten_dang_nhap <> 'admin'");
        jdbc.update("delete from vai_tro where mac_dinh = false");
        // API sửa vai trò đổi được cả vai trò mặc định; không trả lại thì test chạy sau bị 403.
        if (vaiTroGoc == null) vaiTroGoc = jdbc.queryForList("select id, ten_vai_tro, quyen_chuoi from vai_tro");
        vaiTroGoc.forEach(v -> jdbc.update("update vai_tro set ten_vai_tro = ?, quyen_chuoi = ? where id = ?", v.get("ten_vai_tro"), v.get("quyen_chuoi"), v.get("id")));
        cache.getCacheNames().forEach(n -> cache.getCache(n).clear());
        jdbc.update("update tai_khoan set ho_ten = 'Quản trị viên', so_dien_thoai = null where ten_dang_nhap = 'admin'");
    }

    private String dangNhap(String ten) throws Exception {
        var kq = mvc.perform(request(HttpMethod.POST, "/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("tenDangNhap", ten, "matKhau", "admin12345")))).andReturn();
        return json.readTree(kq.getResponse().getContentAsString()).get("token").asString();
    }

    @Test
    void khongLoi5xxVaKhongPhaBatBien() throws Exception {
        var admin = SecurityContextHolder.getContext(); // gọi MockMvc xong là danh tính của luồng test bị xóa
        long hat = Long.getLong("api.hat", System.nanoTime());
        r = new Random(hat);
        token = dangNhap("admin");
        List<Api> cacApi = cacApi();
        assertThat(cacApi).as("tự tìm được API").hasSizeGreaterThan(50);
        Map<String, String> loi = new TreeMap<>();
        Map<String, String> lyDo = new TreeMap<>();
        Map<String, Integer> xong = new TreeMap<>();
        int goi = 0;
        long het = System.nanoTime() + Integer.getInteger("api.giay", 10) * 1_000_000_000L;
        while (System.nanoTime() < het) {
            Api a = cacApi.get(r.nextInt(cacApi.size()));
            napId();
            String duong = duong(a);
            String than = than(a);
            goi++;
            var yeuCau = request(a.kieu(), java.net.URI.create(duong)).contentType(MediaType.APPLICATION_JSON).header("Authorization", "Bearer " + token);
            if (than != null) yeuCau.content(than);
            int ma;
            String chiTiet = "";
            try {
                var kq = mvc.perform(yeuCau).andReturn();
                ma = kq.getResponse().getStatus();
                if (ma >= 400) lyDo.put(a.kieu() + " " + a.duong(), cat(kq.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8), 150));
                if (kq.getResolvedException() != null) chiTiet = goc(kq.getResolvedException());
            } catch (Exception e) {
                ma = 599;
                chiTiet = goc(e);
            }
            assertThat(ma).as("token của admin phải luôn dùng được").isNotEqualTo(401);
            String ten = a.kieu() + " " + a.duong();
            if (ma < 300) xong.merge(ten, 1, Integer::sum);
            if (ma >= 500) loi.putIfAbsent(ten + " → " + cat(chiTiet, 160), ma + " " + cat(duong, 200) + " " + cat(than, 300));
            if (goi % 1500 == 0) { // dữ liệu cạn dần (hộ đóng hết, kỳ hủy hết) thì dựng lại
                SecurityContextHolder.setContext(admin);
                chuanBi();
            }
            if (goi % 25 == 0) {
                var sai = BatBien.viPham(jdbc);
                if (!sai.isEmpty()) {
                    loi.putIfAbsent("BẤT BIẾN " + sai.keySet(), "trong 25 lần gọi gần nhất, gần nhất là " + ten + " " + cat(than, 300) + " " + sai);
                    SecurityContextHolder.setContext(admin);
                    chuanBi();
                }
            }
        }
        System.out.printf("API hat=%d goi=%d api=%d tungXong=%d%n", hat, goi, cacApi.size(), xong.size());
        System.out.println("CHUAXONG " + cacApi.stream().map(a -> a.kieu() + " " + a.duong()).filter(t -> !xong.containsKey(t))
                .map(t -> t + " " + lyDo.get(t)).collect(java.util.stream.Collectors.joining("\nCHUAXONG ")));
        assertThat(loi.entrySet().stream().map(e -> e.getKey() + "\n      " + e.getValue()).toList()).as("hạt %d", hat).isEmpty();
        assertThat(xong.size()).as("phải đi qua được đa số API, nếu không thì chưa thử gì").isGreaterThan(cacApi.size() * 2 / 3);
    }

    @Test
    void khongDangNhapThiKhongVaoDuocApiNao() throws Exception {
        r = new Random(1);
        napId();
        List<String> lot = new ArrayList<>();
        for (Api a : cacApi()) {
            if (a.duong().equals("/api/health")) continue; // cho máy giám sát hỏi
            for (String kem : new String[]{null, "Bearer ", "Bearer a.b.c", "Basic YWRtaW46YWRtaW4="}) {
                var yeuCau = request(a.kieu(), java.net.URI.create(duong(a))).contentType(MediaType.APPLICATION_JSON).content("{}").with(anonymous());
                if (kem != null) yeuCau.header("Authorization", kem);
                int ma = mvc.perform(yeuCau).andReturn().getResponse().getStatus();
                if (ma != 401) lot.add(a.kieu() + " " + a.duong() + " " + kem + " → " + ma);
            }
        }
        assertThat(lot).isEmpty();
    }

    @Test
    void suaHoSoThiVanDangNhapConDoiQuyenHayMatKhauThiKhong() throws Exception {
        String admin = dangNhap("admin");
        goi(HttpMethod.POST, "/api/tai-khoan", admin, Map.of("tenDangNhap", "phien", "matKhau", "admin12345", "nhapLai", "admin12345",
                "hoTen", "Phiên", "vaiTro", "CHI_XEM"));
        Long so = jdbc.queryForObject("select id from tai_khoan where ten_dang_nhap = 'phien'", Long.class);
        String cu = dangNhap("phien");
        assertThat(goi(HttpMethod.PUT, "/api/ca-nhan/thong-tin", cu, Map.of("hoTen", "Tên Mới", "soDienThoai", "0912345678"))).isEqualTo(200);
        assertThat(goi(HttpMethod.GET, "/api/auth/me", cu, null)).as("sửa số điện thoại").isEqualTo(200);

        assertThat(goi(HttpMethod.PUT, "/api/tai-khoan/" + so + "/vai-tro", admin, Map.of("vaiTro", "THU_QUY"))).isEqualTo(200);
        assertThat(goi(HttpMethod.GET, "/api/auth/me", cu, null)).as("đổi vai trò").isEqualTo(401);

        cu = dangNhap("phien");
        assertThat(goi(HttpMethod.POST, "/api/tai-khoan/" + so + "/khoa", admin, null)).isLessThan(300);
        assertThat(goi(HttpMethod.POST, "/api/tai-khoan/" + so + "/mo-khoa", admin, null)).isLessThan(300);
        assertThat(goi(HttpMethod.GET, "/api/auth/me", cu, null)).as("khóa rồi mở, phiên cũ vẫn phải mất").isEqualTo(401);
    }

    private int goi(HttpMethod kieu, String duong, String token, Object than) throws Exception {
        var yeuCau = request(kieu, java.net.URI.create(duong)).contentType(MediaType.APPLICATION_JSON).header("Authorization", "Bearer " + token);
        return mvc.perform(than == null ? yeuCau : yeuCau.content(json.writeValueAsString(than))).andReturn().getResponse().getStatus();
    }

    /** Không dựa vào khai báo quyền của từng API: chỉ nhìn CSDL trước và sau. */
    @Test
    void nguoiChiXemKhongDoiDuocDongNao() throws Exception {
        r = new Random(Long.getLong("api.hat", System.nanoTime()));
        token = dangNhap("admin");
        mvc.perform(request(HttpMethod.POST, "/api/tai-khoan").contentType(MediaType.APPLICATION_JSON).header("Authorization", "Bearer " + token)
                .content(json.writeValueAsString(Map.of("tenDangNhap", "chixem", "matKhau", "admin12345", "nhapLai", "admin12345",
                        "hoTen", "Chỉ xem", "vaiTro", "CHI_XEM"))));
        token = dangNhap("chixem");
        napId();
        Map<String, List<Map<String, Object>>> truoc = toanBo();
        List<String> xong = new ArrayList<>();
        for (Api a : cacApi()) {
            // Hồ sơ của chính mình thì ai cũng sửa được.
            if (a.duong().startsWith("/api/ca-nhan") || a.kieu() == HttpMethod.GET) continue;
            for (int i = 0; i < 25; i++) {
                String duong = duong(a), than = than(a);
                var yeuCau = request(a.kieu(), java.net.URI.create(duong)).contentType(MediaType.APPLICATION_JSON).header("Authorization", "Bearer " + token);
                int ma = mvc.perform(than == null ? yeuCau : yeuCau.content(than)).andReturn().getResponse().getStatus();
                if (ma < 300 || ma == 401 || ma >= 500) xong.add(a.kieu() + " " + a.duong() + " → " + ma);
            }
        }
        assertThat(xong).isEmpty();
        assertThat(toanBo()).isEqualTo(truoc);
    }

    /** Cột trong bảng "Vai trò và quyền" của README. API mới chưa có trong đây thì test đỏ, để người viết phải chọn ai được dùng. */
    private static String cotQuyen(Api a) {
        String d = a.duong();
        boolean doc = a.kieu() == HttpMethod.GET;
        if (d.matches("/api/(health|auth/me|ca-nhan.*)")) return "Ai cũng dùng";
        if (d.matches("/api/(tai-khoan|vai-tro|nhat-ky).*")) return "Quản trị tài khoản";
        if (d.matches("/api/(ho|nhan-khau)/xuat")) return "Xuất danh sách cư dân";
        if (d.matches("/api/(ho|can-ho|nhan-khau|tam-tru)(/.*)?")) return doc ? "Xem, tra cứu cư dân" : "Sửa cư dân";
        if (d.equals("/api/cong-no/xuat")) return "Xuất hộ còn thiếu";
        if (d.matches("/api/(thong-ke|dong-gop/dot/\\{dotId})/xuat")) return "Ghi nộp tiền, đóng góp, xuất xác nhận, xuất thống kê";
        if (d.equals("/api/ky-thu/{id}/mo-chot")) return "Mở lại kỳ đã chốt";
        if (d.matches("/api/(khoan-thu|ky-thu|phai-thu)(/.*)?")) return doc ? "Xem thu phí, công nợ, thống kê" : "Lập khoản thu, kỳ thu";
        if (d.matches("/api/(nop-tien|dong-gop|xac-nhan)(/.*)?") && !doc) return "Ghi nộp tiền, đóng góp, xuất xác nhận, xuất thống kê";
        if (d.matches("/api/(nop-tien|dong-gop|xac-nhan|cong-no|thong-ke|thong-bao-phi)(/.*)?")) return "Xem thu phí, công nợ, thống kê";
        return null;
    }

    /** Vai trò → các cột có dấu ✓. */
    private static Map<String, java.util.Set<String>> bangQuyenReadme() throws Exception {
        Map<String, java.util.Set<String>> kq = new LinkedHashMap<>();
        List<String> cot = null;
        for (String dong : java.nio.file.Files.readAllLines(java.nio.file.Path.of("README.md"))) {
            List<String> o = java.util.Arrays.stream(dong.split("\\|", -1)).map(String::strip).toList();
            if (dong.startsWith("| Vai trò |")) cot = o;
            else if (cot != null && !dong.startsWith("|")) break;
            else if (cot != null && !dong.startsWith("|---")) {
                java.util.Set<String> co = new java.util.TreeSet<>(List.of("Ai cũng dùng"));
                for (int i = 2; i < o.size(); i++) if (o.get(i).equals("✓")) co.add(cot.get(i));
                kq.put(o.get(1), co);
            }
        }
        return kq;
    }

    /** README là lời hứa với người dùng; API là thứ chạy thật. Hai bên lệch nhau ở đâu thì in ra ở đó. */
    @Test
    void tungVaiTroDungBangQuyenTrongReadme() throws Exception {
        r = new Random(Long.getLong("api.hat", System.nanoTime()));
        String admin = dangNhap("admin");
        var bang = bangQuyenReadme();
        assertThat(bang).hasSize(5);
        List<String> lech = new ArrayList<>();
        for (Api a : cacApi()) if (cotQuyen(a) == null) lech.add("chưa xếp vào cột nào: " + a.kieu() + " " + a.duong());
        int soThu = 0;
        for (var v : jdbc.queryForList("select ma_vai_tro, ten_vai_tro from vai_tro where mac_dinh = true")) {
            String ma = v.get("ma_vai_tro").toString(), ten = "v." + ma.toLowerCase();
            assertThat(goi(HttpMethod.POST, "/api/tai-khoan", admin, Map.of("tenDangNhap", ten, "matKhau", "admin12345", "hoTen", ma, "vaiTro", ma))).isEqualTo(201);
            token = dangNhap(ten);
            var duoc = bang.get(v.get("ten_vai_tro").toString());
            for (Api a : cacApi()) {
                boolean cho = cotQuyen(a) != null && duoc.contains(cotQuyen(a));
                if (cho && ma.equals("QUAN_TRI") && a.kieu() != HttpMethod.GET) continue; // sẽ tự khóa mình; bài gọi ngẫu nhiên đã thử admin
                java.util.Set<String> sai = new java.util.TreeSet<>();
                for (int i = 0; i < Integer.getInteger("api.lan", 12); i++) {
                    napId();
                    String than = than(a);
                    var yc = request(a.kieu(), java.net.URI.create(duong(a))).contentType(MediaType.APPLICATION_JSON).header("Authorization", "Bearer " + token);
                    int kq = mvc.perform(than == null ? yc : yc.content(than)).andReturn().getResponse().getStatus();
                    soThu++;
                    if (cho ? kq == 403 || kq == 401 : kq < 300) sai.add(String.valueOf(kq));
                }
                if (!sai.isEmpty()) lech.add(ma + (cho ? " phải dùng được " : " không được dùng ") + a.kieu() + " " + a.duong() + " → " + sai);
            }
        }
        System.out.println("QUYEN thu=" + soThu);
        assertThat(lech).isEmpty();
    }

    /** Trộn dữ liệu bằng lời gọi ngẫu nhiên rồi so từng tệp Excel với trang có cùng bộ lọc: cùng dòng, cùng số. Thứ tự thì khác: tệp đọc từng lô theo id. */
    @Test
    void tepExcelKhopVoiTrang() throws Exception {
        var admin = SecurityContextHolder.getContext();
        long hat = Long.getLong("api.hat", System.nanoTime());
        r = new Random(hat);
        List<Api> ghi = cacApi().stream().filter(a -> a.kieu() != HttpMethod.GET && !a.duong().matches("/api/(ca-nhan|vai-tro|tai-khoan).*")).toList();
        int soSo = 0, soDong = 0;
        for (int vong = 0; vong < Integer.getInteger("api.vong", 6); vong++) {
            SecurityContextHolder.setContext(admin);
            chuanBi();
            token = dangNhap("admin");
            for (int i = 0; i < 400; i++) {
                napId();
                Api a = ghi.get(r.nextInt(ghi.size()));
                String than = than(a);
                var yc = request(a.kieu(), java.net.URI.create(duong(a))).contentType(MediaType.APPLICATION_JSON).header("Authorization", "Bearer " + token);
                mvc.perform(than == null ? yc : yc.content(than));
            }
            napId();
            for (int i = 0; i < 6; i++) {
                String loc = i == 0 ? "" : "hoTen=" + ma(chon("Chữ", "Người", "=", "_", "%", "<b>")) + "&" + (r.nextBoolean() ? "" : "maHo=" + ma(chon("NN1", "M", "nn"))) + "&loai=" + chon("THUONG_TRU", "TAM_TRU", "TAM_VANG");
                soDong += so("/api/nhan-khau", loc, null, "maNhanKhau", "hoTen", "ngaySinh", "tenGioiTinh", "soCccd", "quanHeChuHo", "maHo", "maCanHo", "tenLoai", "thoiHan", "diaDiem");
                loc = i == 0 ? "" : "q=" + ma(chon("NN", "M1", "1", "_", "%", "Chữ")) + (r.nextBoolean() ? "" : "&kieu=" + chon("DUNG_MA", "DAU_MA"));
                soDong += so("/api/ho", loc, null, "maHo", "maCanHo", "dienTich", "nguoiDaiDien", "soDienThoai");
                loc = "thang=" + (i == 0 ? 11 : 1 + r.nextInt(12)) + "&nam=2026&chiQuaHan=" + r.nextBoolean();
                soDong += so("/api/cong-no", loc, "tongConThieu", "maHo", "nguoiDaiDien", "soDienThoai", "maCanHo", "tenKhoanThu", "hanNop", null, "soPhaiThu", "soDaThu", "soConThieu");
                for (Long dot : id.get("dot_dong_gop")) {
                    soDong += so("/api/dong-gop/dot/" + dot, "", "tong", null, "thoiDiem", "maHo", "maCanHo", "chuHo", "nguoiDong", "tenHinhThuc", "soTien");
                }
                soSo++;
            }
            var tk = json.readTree(tai("/api/thong-ke"));
            var tep = DocExcel.doc(tai("/api/thong-ke/xuat"));
            assertThat(new BigDecimal(tep.getLast().get(4))).as("tổng thống kê, hạt %d", hat).isEqualByComparingTo(tk.get("tongCong").asString());
            assertThat(tep).as("thống kê, hạt %d", hat).hasSize(4 + tk.get("batBuoc").size() + tk.get("tuNguyen").size());
        }
        System.out.printf("EXCEL hat=%d so=%d dong=%d%n", hat, soSo, soDong);
        assertThat(soDong).as("có dữ liệu để so").isGreaterThan(50);
    }

    private String chon(String... ds) {
        return ds[r.nextInt(ds.length)];
    }

    private static String ma(String s) {
        return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8);
    }

    private byte[] tai(String duong) throws Exception {
        var kq = mvc.perform(request(HttpMethod.GET, java.net.URI.create(duong)).header("Authorization", "Bearer " + token)).andReturn().getResponse();
        assertThat(kq.getStatus()).as(duong).isEqualTo(200);
        return kq.getContentAsByteArray();
    }

    /** @param tong tên trường tổng, tệp có thêm một dòng tổng ở cuối; null nếu không có @param truong trường JSON theo thứ tự cột, null là bỏ qua */
    private int so(String goc, String loc, String tong, String... truong) throws Exception {
        List<List<String>> trang = new ArrayList<>();
        String soTong = null;
        for (int p = 0; ; p++) {
            var j = json.readTree(tai(goc + "?page=" + p + "&size=7&" + loc));
            var ds = j.isArray() ? j : j.get("ds");
            if (tong != null && soTong == null) soTong = j.get(tong).asString();
            for (var d : ds) trang.add(oTuTrang(d, truong));
            if (ds.size() != 7 || goc.contains("/dot/")) break;
        }
        var tep = new ArrayList<>(DocExcel.doc(tai(goc + "/xuat?" + loc)));
        tep.removeFirst();
        if (tong != null) assertThat(new BigDecimal(tep.removeLast().stream().filter(o -> o.matches("-?[0-9.]+")).findFirst().orElseThrow()))
                .as("tổng của %s?%s", goc, loc).isEqualByComparingTo(soTong);
        var cuaTep = tep.stream().map(d -> {
            List<String> o = new ArrayList<>();
            for (int i = 0; i < truong.length; i++) if (truong[i] != null) o.add(gon(i < d.size() ? d.get(i) : ""));
            return o;
        }).sorted(java.util.Comparator.comparing(Object::toString)).toList();
        trang.sort(java.util.Comparator.comparing(Object::toString));
        for (int i = 0; i < Math.min(cuaTep.size(), trang.size()); i++) assertThat(cuaTep.get(i)).as("%s?%s dòng %d", goc, loc, i).isEqualTo(trang.get(i));
        assertThat(cuaTep).as("%s?%s", goc, loc).hasSameSizeAs(trang);
        return trang.size();
    }

    private static List<String> oTuTrang(tools.jackson.databind.JsonNode d, String... truong) {
        List<String> o = new ArrayList<>();
        for (String t : truong) {
            if (t == null) continue;
            assertThat(d.has(t)).as("trường %s trong %s", t, d).isTrue();
            String v = d.get(t).isNull() ? "" : d.get(t).asString();
            if (t.equals("ngaySinh")) v = v.substring(8) + "/" + v.substring(5, 7) + "/" + v.substring(0, 4);
            o.add(gon(v.replaceAll("[\uFFFE\uFFFF\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "")));
        }
        return o;
    }

    /** 70 và 70.00 là một số; 06.3 và 06.300 giây là một lúc. */
    private static String gon(String s) {
        if (s.matches("\\d{4}-\\d\\d-\\d\\dT[\\d:.]+")) return java.time.LocalDateTime.parse(s).toString();
        return s.matches("-?\\d+\\.\\d+") ? new BigDecimal(s).stripTrailingZeros().toPlainString() : s;
    }

    private Map<String, List<Map<String, Object>>> toanBo() {
        Map<String, List<Map<String, Object>>> m = new TreeMap<>();
        for (String bang : id.keySet()) m.put(bang, jdbc.queryForList("select * from " + bang + " order by id"));
        return m;
    }

    private List<Api> cacApi() {
        List<Api> kq = new ArrayList<>();
        duongDi.getHandlerMethods().forEach((k, ham) -> {
            if (!ham.getBeanType().getName().startsWith("vn.edu.hust.bluemoon.api.")) return;
            for (String d : k.getPatternValues()) {
                // Luồng SSE không bao giờ kết thúc; đăng nhập có giới hạn số lần riêng.
                if (d.startsWith("/api/live") || d.startsWith("/api/auth/login")) continue;
                k.getMethodsCondition().getMethods().forEach(m -> kq.add(new Api(m.asHttpMethod(), d, ham)));
            }
        });
        return kq.stream().sorted(java.util.Comparator.comparing(a -> a.duong() + a.kieu())).toList();
    }

    private void napId() {
        for (String b : List.of("ho", "can_ho", "nhan_khau", "khoan_thu", "ky_thu", "khoan_phai_thu", "lan_nop", "dong_gop", "dot_dong_gop",
                "tam_tru_tam_vang", "vai_tro")) {
            id.put(b, jdbc.queryForList("select id from " + b + " order by id desc limit 20", Long.class));
        }
        // Tài khoản admin là người đang gọi, đừng để bị khóa.
        id.put("tai_khoan", jdbc.queryForList("select id from tai_khoan where ten_dang_nhap <> 'admin'", Long.class));
    }

    // ---- Sinh giá trị ----

    private Long id(String goiY) {
        if (r.nextInt(12) == 0) return List.of(-1L, 0L, Long.MAX_VALUE, 999_999_999L).get(r.nextInt(4));
        String g = goiY.toLowerCase().replaceAll("[^a-z]", "");
        String bang = g.contains("nhankhau") ? "nhan_khau" : g.contains("canho") ? "can_ho" : g.contains("tamtru") ? "tam_tru_tam_vang"
                : g.contains("khoanphaithu") || g.contains("phaithu") ? "khoan_phai_thu" : g.contains("khoanthu") ? "khoan_thu"
                : g.contains("kythu") ? "ky_thu" : g.contains("noptien") ? "lan_nop" : g.contains("dot") ? "dot_dong_gop"
                : g.contains("donggop") ? "dong_gop" : g.contains("vaitro") ? "vai_tro" : g.contains("taikhoan") ? "tai_khoan"
                : g.contains("ho") ? "ho" : null;
        List<Long> cac = bang == null ? List.of() : id.get(bang);
        // Phần lớn nhân khẩu trong một yêu cầu nên thuộc đúng hộ ở đường dẫn, nếu không thì chẳng bao giờ qua được bước đầu.
        if ("nhan_khau".equals(bang) && hoDangXet != null && r.nextInt(6) > 0) {
            cac = jdbc.queryForList("select id from nhan_khau where ho_id = ? and trang_thai = 'DANG_O'", Long.class, hoDangXet);
        }
        return cac.isEmpty() ? (long) r.nextInt(50) : cac.get(r.nextInt(cac.size()));
    }

    private String duong(Api a) {
        String kq = a.duong();
        hoDangXet = null;
        List<String> thamSo = new ArrayList<>();
        for (Parameter p : a.ham().getMethod().getParameters()) {
            if (p.isAnnotationPresent(PathVariable.class)) {
                int i = kq.indexOf("{" + p.getName() + "}");
                String truoc = kq.substring(0, Math.max(i, 0)).replaceAll(".*/([a-z-]+)/$", "$1");
                Long so = id(p.getName().equals("id") ? truoc : p.getName());
                if (truoc.equals("ho")) hoDangXet = so;
                kq = kq.replace("{" + p.getName() + "}", r.nextInt(40) == 0 ? "abc" : String.valueOf(so));
            } else if (p.isAnnotationPresent(RequestParam.class)) {
                if (r.nextInt(3) == 0) continue;
                Object v = giaTri(p.getName(), p.getParameterizedType(), 0);
                if (v != null) thamSo.add(p.getName() + "=" + java.net.URLEncoder.encode(cat(String.valueOf(v), 2000), java.nio.charset.StandardCharsets.UTF_8));
            }
        }
        return thamSo.isEmpty() ? kq : kq + "?" + String.join("&", thamSo);
    }

    private String than(Api a) {
        for (var p : a.ham().getMethod().getParameters()) {
            if (!p.isAnnotationPresent(RequestBody.class)) continue;
            int la = r.nextInt(100);
            if (la == 0) return "{";
            if (la == 1) return "null";
            if (la == 2) return "[]";
            return json.writeValueAsString(doiTuong(p.getType(), 0));
        }
        return null;
    }

    private Map<String, Object> doiTuong(Class<?> loai, int sau) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (Class<?> c = loai; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.isSynthetic()) continue;
                if (r.nextInt(15) == 0) continue;
                m.put(f.getName(), r.nextInt(80) == 0 ? List.of(Map.of("a", 1)) : giaTri(f.getName(), f.getGenericType(), sau));
            }
        }
        return m;
    }

    private Object giaTri(String ten, Type kieu, int sau) {
        if (r.nextInt(18) == 0) return null;
        if (kieu instanceof ParameterizedType pt && pt.getRawType() instanceof Class<?> c && Collection.class.isAssignableFrom(c)) {
            List<Object> l = new ArrayList<>();
            for (int i = r.nextInt(4); i > 0 && sau < 3; i--) l.add(giaTri(ten, pt.getActualTypeArguments()[0], sau + 1));
            return l;
        }
        if (!(kieu instanceof Class<?> c)) return "x";
        if (c.isEnum()) return r.nextInt(20) == 0 ? "KHONG_CO" : c.getEnumConstants()[r.nextInt(c.getEnumConstants().length)].toString();
        if (c == boolean.class || c == Boolean.class) return r.nextBoolean();
        if (c == Long.class || c == long.class) return ten.toLowerCase().contains("phienban") ? r.nextInt(3) == 0 ? (Object) (long) r.nextInt(3) : null : id(ten);
        if (c == Integer.class || c == int.class) {
            return ten.equals("nam") ? List.of(2026, 2025, 0, -1, Integer.MAX_VALUE, 10_000).get(r.nextInt(6))
                    : List.of(1, 5, 12, 0, -1, 13, 200, Integer.MAX_VALUE, Integer.MIN_VALUE).get(r.nextInt(9));
        }
        if (c == BigDecimal.class) return List.of("70", "0", "-1", "0.001", "123456789012", "99999.99", "1e400").get(r.nextInt(7));
        if (c == LocalDate.class) return ngay();
        if (c == YearMonth.class) return "2026-" + String.format("%02d", 1 + r.nextInt(12));
        if (c == String.class) return chu(ten.toLowerCase());
        return doiTuong(c, sau + 1);
    }

    private String ngay() {
        return r.nextInt(6) == 0 ? NGAY_LA[r.nextInt(NGAY_LA.length)] : LocalDate.now().plusDays(r.nextInt(5) == 0 ? r.nextInt(800) - 400 : r.nextInt(3) - 1).toString();
    }

    private String chu(String ten) {
        if (r.nextInt(8) == 0) return CHU_LA[r.nextInt(CHU_LA.length)];
        if (ten.contains("ngaysinh")) return r.nextInt(6) == 0 ? ngay() : "19" + (10 + r.nextInt(90)) + "-02-03";
        if (ten.contains("ngay") || ten.contains("han")) return ngay();
        if (ten.contains("maphien")) return UUID.randomUUID().toString();
        if (ten.contains("tien") || ten.contains("gia") || ten.contains("phaithu") && !ten.contains("id")) return TIEN[r.nextInt(TIEN.length)];
        if (ten.contains("cccd")) return String.format("0010900%05d", r.nextInt(12));
        if (ten.contains("dienthoai")) return "09123456" + (10 + r.nextInt(80));
        if (ten.equals("thang")) return "2026-" + (1 + r.nextInt(12));
        if (ten.contains("matkhau") || ten.equals("nhaplai")) return "Thu-nghiem-1";
        if (ten.startsWith("ma") || ten.contains("tendangnhap")) return "M" + r.nextInt(40);
        if (ten.contains("gioitinh")) return r.nextBoolean() ? "Nam" : "Nữ";
        if (ten.contains("hinhthuc")) return List.of("TIEN_MAT", "CHUYEN_KHOAN").get(r.nextInt(2));
        if (ten.contains("vaitro")) return List.of("THU_QUY", "CHI_XEM", "QUAN_TRI", "M1").get(r.nextInt(4));
        if (ten.contains("quyenchuoi")) return List.of("ho:r", "can_ho:rw,ho:r", "*:rwe", "khong_co:r").get(r.nextInt(4));
        if (ten.contains("quanhe")) return List.of("Vợ", "Con", "Chủ hộ", "Khác").get(r.nextInt(4));
        if (ten.contains("loai")) return List.of("TAM_TRU", "TAM_VANG", "BAT_BUOC", "TU_NGUYEN").get(r.nextInt(4));
        return "Chữ " + r.nextInt(100);
    }

    private static String goc(Throwable e) {
        while (e.getCause() != null && e.getCause() != e) e = e.getCause();
        String o = java.util.Arrays.stream(e.getStackTrace()).filter(s -> s.getClassName().startsWith("vn.edu.hust.bluemoon.") && !s.getClassName().endsWith("Test")
                && !s.getClassName().contains("$$")).limit(2).map(s -> s.getFileName() + ":" + s.getLineNumber()).toList().toString();
        return e.getClass().getSimpleName() + " " + o + " " + String.valueOf(e.getMessage()).replaceAll("\\d+", "N").replaceAll("\\s+", " ");
    }

    private static String cat(String s, int n) {
        return s == null || s.length() <= n ? s : s.substring(0, n) + "…";
    }
}
