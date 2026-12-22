package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.cudan.service.TamTruService;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.KyThuForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.DotDongGop;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.KyThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;

/**
 * Kiểm thử HTTP end-to-end (MockMvc + phân quyền vai trò + JSON + file Excel POI) cho toàn bộ API nghiệp vụ mở rộng:
 * hình thức thanh toán, đếm in bản sao, điều chỉnh & hủy phiếu thu, chốt/mở sổ kỳ thu, thông báo phí, xuất Excel công nợ & đóng góp, tạm trú sắp hết hạn.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional(isolation = Isolation.REPEATABLE_READ)
@VoiQuyenQuanTri
class NghiepVuMoRongApiTest {

    @Autowired MockMvc mvc;
    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired TamTruService tamTruService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;

    private static UserRequestPostProcessor quanTri() {
        return user("admin").authorities(() -> "perm:*:r", () -> "perm:*:w", () -> "perm:*:e");
    }

    private static UserRequestPostProcessor canBoThuPhi() {
        return user("canbothu").authorities(
                () -> "perm:khoan_thu:r", () -> "perm:khoan_thu:w",
                () -> "perm:ky_thu:r", () -> "perm:ky_thu:w", () -> "perm:ky_thu:e",
                () -> "perm:khoan_phai_thu:r", () -> "perm:khoan_phai_thu:w", () -> "perm:khoan_phai_thu:e",
                () -> "perm:lan_nop:r", () -> "perm:dong_gop:r");
    }

    private static UserRequestPostProcessor thuQuy() {
        return user("thuquy").authorities(
                () -> "perm:ho:r", () -> "perm:khoan_phai_thu:r", () -> "perm:khoan_phai_thu:w",
                () -> "perm:ky_thu:r", () -> "perm:dot_dong_gop:r",
                () -> "perm:lan_nop:r", () -> "perm:lan_nop:w",
                () -> "perm:dong_gop:r", () -> "perm:dong_gop:w");
    }

    private static String docSheetXml(byte[] xlsx) throws Exception {
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(xlsx))) {
            ZipEntry e;
            while ((e = zis.getNextEntry()) != null) {
                if ("xl/worksheets/sheet1.xml".equals(e.getName())) {
                    return new String(zis.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }
        return "";
    }

    @Test
    void luongThuPhiDieuChinhHuyInBanSaoVaChotMoSoQuaHttp() throws Exception {
        var ch = canHoService.tao(CuDanTest.canHo("AP101", "75"));
        Ho ho = hoService.tao(CuDanTest.ho("HAP1", ch.getId(), "Nguyễn Văn API"));
        KhoanThu kt = khoanThuService.tao(ThuPhiTest.khoanThu("API_DV", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "500.000"), "admin");
        KyThuForm kf = new KyThuForm();
        kf.setThang(8);
        kf.setNam(2026);
        kf.setHanNop(LocalDate.now().minusDays(2).toString());
        KyThu ky = kyThuService.lapKy(kt.getId(), kf, "admin").kyThu();
        KhoanPhaiThu pt = kyThuService.dsPhaiThu(ky.getId()).stream()
                .filter(p -> p.getHo().getId().equals(ho.getId())).findFirst().orElseThrow();

        // 1. Thủ quỹ ghi nộp tiền bằng Chuyển khoản -> 201 Created
        String bodyNop = """
                {"khoanPhaiThuId":%d,"hoId":%d,"maPhien":"%s","soTien":"200.000","hinhThuc":"CHUYEN_KHOAN","nguoiNop":"Nguyễn Văn API"}
                """.formatted(pt.getId(), ho.getId(), UUID.randomUUID());
        String respNop = mvc.perform(post("/api/nop-tien").with(thuQuy())
                        .contentType(MediaType.APPLICATION_JSON).content(bodyNop))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lanNop.hinhThuc").value("CHUYEN_KHOAN"))
                .andExpect(jsonPath("$.lanNop.trangThai").value("HOP_LE"))
                .andReturn().getResponse().getContentAsString();
        long lanNopId = Long.parseLong(respNop.replaceAll(".*\"id\":(\\d+).*", "$1"));

        // 2. Đếm số lần in: lần 1 bản gốc, lần 2 BẢN SAO
        mvc.perform(post("/api/xac-nhan/nop-tien/" + lanNopId + "/in").with(thuQuy()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.soLanIn").value(1))
                .andExpect(jsonPath("$.laBanSao").value(false));
        mvc.perform(post("/api/xac-nhan/nop-tien/" + lanNopId + "/in").with(thuQuy()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.soLanIn").value(2))
                .andExpect(jsonPath("$.laBanSao").value(true));
        mvc.perform(get("/api/xac-nhan/nop-tien/" + lanNopId).with(thuQuy()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.laBanSao").value(true))
                .andExpect(jsonPath("$.tenHinhThuc").value("Chuyển khoản"))
                .andExpect(jsonPath("$.soTienBangChu").isNotEmpty());

        // 3. Kiểm soát chéo: Cán bộ thu phí KHÔNG được điều chỉnh hay hủy phiếu thu (403)
        mvc.perform(post("/api/nop-tien/" + lanNopId + "/dieu-chinh").with(canBoThuPhi())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"soTienMoi\":\"300.000\",\"lyDo\":\"Thử vượt quyền\"}"))
                .andExpect(status().isForbidden());

        // 4. Thủ quỹ điều chỉnh phiếu thu 200k -> 300k
        String respDc = mvc.perform(post("/api/nop-tien/" + lanNopId + "/dieu-chinh").with(thuQuy())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"soTienMoi\":\"300.000\",\"hinhThuc\":\"TIEN_MAT\",\"lyDo\":\"Sửa biên lai\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.soTien").value(300000))
                .andExpect(jsonPath("$.hinhThuc").value("TIEN_MAT"))
                .andReturn().getResponse().getContentAsString();
        long lanMoiId = Long.parseLong(respDc.replaceAll(".*\"id\":(\\d+).*", "$1"));

        // 5. Phiếu thông báo phí kỳ 8/2026 hiển thị còn thiếu 200k và quá hạn
        mvc.perform(get("/api/thong-bao-phi/ho/" + ho.getId() + "?thang=8&nam=2026").with(quanTri()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tongConThieu").value(200000))
                .andExpect(jsonPath("$.khoanBatBuoc[0].quaHan").value(true))
                .andExpect(jsonPath("$.tongConThieuBangChu").isNotEmpty());

        // 6. Xuất Excel công nợ quá hạn trả file .xlsx hợp lệ chứa đúng dữ liệu
        byte[] xlsxBytes = mvc.perform(get("/api/cong-no/xuat?thang=8&nam=2026&chiQuaHan=true").with(canBoThuPhi()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andReturn().getResponse().getContentAsByteArray();
        String sheetCongNo = docSheetXml(xlsxBytes);
        assertThat(sheetCongNo).contains("HAP1").contains("Quá hạn");

        // 7. Cán bộ thu phí chốt sổ kỳ thu -> khóa hủy/nộp; nhưng KHÔNG được mở chốt (chỉ Quản trị viên mới được)
        mvc.perform(post("/api/ky-thu/" + ky.getId() + "/chot").with(canBoThuPhi()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.daChot").value(true));
        mvc.perform(get("/api/nop-tien/" + lanMoiId).with(quanTri()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coTheSuaHuy").value(false))
                .andExpect(jsonPath("$.kyDaChot").value(true));
        mvc.perform(get("/api/nop-tien/ho/" + ho.getId()).param("chiPhaiThu", "true").with(thuQuy()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phaiThu[0].coTheNop").value(false));
        mvc.perform(post("/api/nop-tien/" + lanMoiId + "/huy").with(thuQuy())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"lyDo\":\"Hủy sau chốt\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/ky-thu/" + ky.getId() + "/mo-chot").with(canBoThuPhi()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/ky-thu/" + ky.getId() + "/mo-chot").with(quanTri()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.daChot").value(false));

        // 8. Sau khi mở chốt: Thủ quỹ khác (thuquy2) KHÔNG được hủy phiếu của thuquy (400), còn thuquy hoặc Quản trị viên hủy được
        UserRequestPostProcessor thuQuyKhac = user("thuquy2").authorities(
                () -> "perm:ho:r", () -> "perm:khoan_phai_thu:r", () -> "perm:khoan_phai_thu:w",
                () -> "perm:lan_nop:r", () -> "perm:lan_nop:w");
        mvc.perform(get("/api/nop-tien/" + lanMoiId).with(thuQuy()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coTheSuaHuy").value(true));
        mvc.perform(get("/api/nop-tien/" + lanMoiId).with(thuQuyKhac))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coTheSuaHuy").value(false))
                .andExpect(jsonPath("$.lyDoKhongSuaHuy").isNotEmpty());
        mvc.perform(get("/api/nop-tien/ho/" + ho.getId()).param("chiPhaiThu", "true").with(thuQuy()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phaiThu[0].coTheNop").value(true));
        mvc.perform(post("/api/nop-tien/" + lanMoiId + "/huy").with(thuQuyKhac)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"lyDo\":\"Hủy hộ người khác\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/nop-tien/" + lanMoiId + "/huy").with(thuQuy())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"lyDo\":\"Hủy hợp lệ\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("DA_HUY"));
        mvc.perform(get("/api/nhat-ky").with(thuQuy()))
                .andExpect(status().isForbidden());
    }

    @Test
    void xuatExcelDotDongGopVaTamTruSapHetHanQuaHttp() throws Exception {
        var ch = canHoService.tao(CuDanTest.canHo("AP102", "65"));
        Ho ho = hoService.tao(CuDanTest.ho("HAP2", ch.getId(), "Trần Thị API"));
        KhoanThu ktTn = khoanThuService.tao(ThuPhiTest.khoanThu("API_TN", LoaiKhoanThu.TU_NGUYEN, null, null), "admin");
        DotDongGopForm df = new DotDongGopForm();
        df.setTenDot("Quỹ mùa đông");
        df.setNgayBatDau(LocalDate.now().minusDays(1).toString());
        df.setNgayKetThuc(LocalDate.now().plusDays(15).toString());
        DotDongGop dot = khoanThuService.moDot(ktTn.getId(), df, "admin");

        // Tạo tạm trú sắp hết hạn trong 7 ngày tới trước khi gọi MockMvc
        NhanKhau nk = nhanKhauService.them(ho.getId(), CuDanTest.nhanKhau("NKAP1", "Lê Tạm Trú", "1992-02-02"), "admin");
        TamTruForm tt = new TamTruForm();
        tt.setNhanKhauId(nk.getId());
        tt.setLoai(LoaiTamTru.TAM_TRU);
        tt.setTuNgay(LocalDate.now().minusDays(3).toString());
        tt.setDenNgay(LocalDate.now().plusDays(4).toString());
        tt.setDiaDiem("Đà Nẵng");
        tamTruService.ghi(ho.getId(), tt, "admin");

        String bodyDg = """
                {"dotId":%d,"hoId":%d,"maPhien":"%s","soTien":"250.000","hinhThuc":"CHUYEN_KHOAN","nguoiDong":"Trần Thị API"}
                """.formatted(dot.getId(), ho.getId(), UUID.randomUUID());
        String respDg = mvc.perform(post("/api/dong-gop").with(thuQuy())
                        .contentType(MediaType.APPLICATION_JSON).content(bodyDg))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long dgId = Long.parseLong(respDg.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mvc.perform(get("/api/dong-gop/dot/" + dot.getId()).with(thuQuy()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ds[0].coTheSuaHuy").value(true));
        var chiXemDot = user("chixem").authorities(() -> "perm:dot_dong_gop:r", () -> "perm:dong_gop:r");
        mvc.perform(get("/api/dong-gop/dot/" + dot.getId()).with(chiXemDot))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ds[0].coTheSuaHuy").value(false));
        mvc.perform(post("/api/dong-gop/" + dgId + "/huy").with(thuQuy())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"lyDo\":\"Ghi nhầm đợt\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("DA_HUY"));

        byte[] xlsx = mvc.perform(get("/api/dong-gop/dot/" + dot.getId() + "/xuat").with(quanTri()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andReturn().getResponse().getContentAsByteArray();
        String sheetDot = docSheetXml(xlsx);
        assertThat(sheetDot).contains("HAP2").contains("Đã hủy");

        mvc.perform(get("/api/tam-tru/sap-het-han?soNgay=7").with(quanTri()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.maNhanKhau == 'NKAP1')]").exists());
    }
}
