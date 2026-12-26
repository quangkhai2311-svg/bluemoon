package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.KetThucTamTruForm;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.dto.NhanKhauForm;
import vn.edu.hust.bluemoon.cudan.dto.TamTruForm;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.LoaiTamTru;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;
import vn.edu.hust.bluemoon.cudan.service.NhanKhauService;
import vn.edu.hust.bluemoon.cudan.service.TamTruService;
import vn.edu.hust.bluemoon.thuphi.dto.DieuChinhPhaiThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.DonGiaForm;
import vn.edu.hust.bluemoon.thuphi.dto.HuyGiaoDichForm;
import vn.edu.hust.bluemoon.thuphi.dto.SuaKhoanThuForm;
import vn.edu.hust.bluemoon.thuphi.dto.ThangNam;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.service.KhoanThuService;
import vn.edu.hust.bluemoon.thuphi.service.KyThuService;
import vn.edu.hust.bluemoon.thuphi.service.NopTienService;

/** Các việc suy ra từ RAW và user story. Không @Transactional để mỗi thao tác commit thật như khi chạy. */
@SpringBootTest
@AutoConfigureMockMvc
@VoiQuyenQuanTri
class BoSungYeuCauTest {

    private static final LocalDate NAY = LocalDate.now();

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired NhanKhauService nhanKhauService;
    @Autowired TamTruService tamTruService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired NopTienService nopTienService;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate tx;
    @Autowired MockMvc mvc;

    private final ExecutorService luong = Executors.newFixedThreadPool(2);
    private Ho ho;
    private KhoanThu phi;

    @BeforeEach
    void chuanBi() {
        don();
        ho = taoHo("BS1", "HBS1", "75.5");
        phi = khoanThuService.tao(
                ThuPhiTest.khoanThu("BS_DV", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7.000"), "admin");
    }

    @AfterEach
    void ketThuc() throws Exception {
        luong.shutdownNow();
        assertThat(luong.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        don();
    }

    private void don() {
        for (String bang : List.of("lan_nop", "khoan_phai_thu", "ky_thu", "dot_dong_gop", "don_gia_khoan_thu", "khoan_thu",
                "tam_tru_tam_vang", "bien_dong", "nhan_khau", "ho", "can_ho", "nhat_ky_kiem_toan")) {
            jdbc.update("delete from " + bang);
        }
        jdbc.update("delete from tai_khoan where ten_dang_nhap = 'quenmk'");
    }

    private Ho taoHo(String maCan, String maHo, String dienTich) {
        Long canId = canHoService.tao(CuDanTest.canHo(maCan, dienTich == null ? "1" : dienTich)).getId();
        if (dienTich == null) jdbc.update("update can_ho set dien_tich = 0 where id = ?", canId);
        HoForm h = CuDanTest.ho(maHo, canId, "Nguyễn Văn An");
        h.setSoDienThoai("0912345678");
        return hoService.tao(h);
    }

    private Long lapKy(int thang, int nam) {
        return kyThuService.lapKy(phi.getId(), ThuPhiTest.thang(thang, nam), "admin").kyThu().getId();
    }

    private KhoanPhaiThu phaiThu(Long kyId) {
        return kyThuService.dsPhaiThu(kyId).stream().filter(p -> p.getHo().getId().equals(ho.getId())).findFirst().orElseThrow();
    }

    private void doiGia(int thang, int nam, String gia) {
        khoanThuService.doiDonGia(phi.getId(), new DonGiaForm(thang, nam, gia, null), "admin");
    }

    private void nop(KhoanPhaiThu p, String so) {
        nopTienService.ghi(ThuPhiTest.nop(p, so), "admin");
    }

    private static DieuChinhPhaiThuForm soMoi(String so, String lyDo) {
        return new DieuChinhPhaiThuForm(so, lyDo, null);
    }

    private String nhatKy(String hanhDong) {
        return jdbc.queryForObject("select max(chi_tiet) from nhat_ky_kiem_toan where hanh_dong = ?", String.class, hanhDong);
    }

    private static UserRequestPostProcessor quyen(String... ds) {
        return user("canbo").authorities(Arrays.stream(ds)
                .<GrantedAuthority>map(q -> new SimpleGrantedAuthority("perm:" + q)).toList());
    }

    private static UserRequestPostProcessor thuQuy() {
        return quyen("ho:r", "khoan_thu:r", "ky_thu:r", "khoan_phai_thu:r", "khoan_phai_thu:w", "lan_nop:r", "lan_nop:w", "lan_nop:e");
    }

    private static UserRequestPostProcessor canBoThuPhi() {
        return quyen("ho:r", "khoan_thu:r", "khoan_thu:w", "ky_thu:r", "ky_thu:w", "ky_thu:e", "khoan_phai_thu:r", "khoan_phai_thu:w", "lan_nop:r");
    }

    private static UserRequestPostProcessor canBoCuDan() {
        return quyen("can_ho:r", "ho:r", "ho:w", "bien_dong:r", "bien_dong:w", "nhan_khau:r", "nhan_khau:w", "nhan_khau:e", "tam_tru_tam_vang:r", "tam_tru_tam_vang:w");
    }

    private static UserRequestPostProcessor chiXem() {
        return quyen("can_ho:r", "ho:r", "bien_dong:r", "nhan_khau:r", "tam_tru_tam_vang:r", "khoan_thu:r", "ky_thu:r", "khoan_phai_thu:r");
    }

    /** MockMvc xóa danh tính của luồng test sau mỗi lần gọi, nên đặt lại để còn gọi thẳng service. */
    private ResultActions http(MockHttpServletRequestBuilder req) throws Exception {
        var ctx = SecurityContextHolder.getContext();
        try {
            return mvc.perform(req);
        } finally {
            SecurityContextHolder.setContext(ctx);
        }
    }

    private ResultActions gui(MockHttpServletRequestBuilder req, UserRequestPostProcessor ai, String json) throws Exception {
        return http(req.with(ai).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    // ----- Đơn giá theo tháng -----

    @Test
    void moiKyDungDonGiaCuaThangDoVaKyDaLapKhongDoi() {
        Long ky9 = lapKy(9, 2026);
        doiGia(11, 2026, "8.000");
        doiGia(1, 2027, "9.000");
        assertThat(phaiThu(ky9).getSoPhaiThu()).as("75,5 m² x 7.000").isEqualByComparingTo("528500");
        assertThat(phaiThu(lapKy(10, 2026)).getSoPhaiThu()).as("lập sau khi đổi giá nhưng cho tháng trước mốc").isEqualByComparingTo("528500");
        assertThat(phaiThu(lapKy(11, 2026)).getSoPhaiThu()).as("đúng tháng bắt đầu").isEqualByComparingTo("604000");
        assertThat(phaiThu(lapKy(12, 2026)).getSoPhaiThu()).isEqualByComparingTo("604000");
        assertThat(phaiThu(lapKy(2, 2027)).getSoPhaiThu()).isEqualByComparingTo("679500");
        assertThat(kyThuService.lapKy(phi.getId(), ThuPhiTest.thang(9, 2026), "admin").soLapMoi()).isZero();
        assertThat(phaiThu(ky9).getSoPhaiThu()).as("lập lại kỳ cũ vẫn theo giá cũ").isEqualByComparingTo("528500");
        assertThat(nhatKy("DOI_DON_GIA")).contains("từ tháng");
    }

    @Test
    void khongDoiGiaTuThangDaCoKy() {
        lapKy(10, 2026);
        for (int thang : new int[] {9, 10}) {
            assertThatThrownBy(() -> doiGia(thang, 2026, "8.000")).isInstanceOf(NghiepVuException.class).hasMessageContaining("Đã lập kỳ");
        }
        doiGia(11, 2026, "8.000");
        doiGia(11, 2026, "8.500");
        assertThat(jdbc.queryForObject("select don_gia from don_gia_khoan_thu", BigDecimal.class))
                .as("sửa lại giá tương lai thì thay chứ không thêm dòng").isEqualByComparingTo("8500");
    }

    @Test
    void donGiaSaiThiBaoLoiTungO() throws Exception {
        String url = "/api/khoan-thu/" + phi.getId() + "/don-gia";
        for (String gia : List.of("0", "-5", "abc", "")) {
            gui(post(url), canBoThuPhi(), "{\"thang\":11,\"nam\":2026,\"donGia\":\"" + gia + "\"}")
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.loi.donGia").isNotEmpty());
        }
        gui(post(url), canBoThuPhi(), "{\"thang\":13,\"nam\":2026,\"donGia\":\"8000\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.loi.thang").isNotEmpty());
        gui(post(url), canBoThuPhi(), "{\"thang\":11,\"nam\":2026,\"donGia\":\"7000\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.loi.donGia").isNotEmpty());
        gui(post(url), thuQuy(), "{\"thang\":11,\"nam\":2026,\"donGia\":\"8000\"}").andExpect(status().isForbidden());
        gui(post(url), canBoThuPhi(), "{\"thang\":1,\"nam\":2020,\"donGia\":\"8000\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.donGia").value(8000));
        http(get("/api/khoan-thu/" + phi.getId()).with(canBoThuPhi())).andExpect(status().isOk())
                .andExpect(jsonPath("$.bangGia.length()").value(2))
                .andExpect(jsonPath("$.bangGia[0].tuThang").value("2020-01-01"))
                .andExpect(jsonPath("$.bangGia[1].donGia").value(7000));
        http(get("/api/khoan-thu").with(canBoThuPhi())).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].donGia").value(8000));
    }

    // ----- Ngừng khoản thu -----

    @Test
    void ngungThiKhongLapKyMoiNhungKyCuVanThu() throws Exception {
        Long ky = lapKy(9, 2026);
        String url = "/api/khoan-thu/" + phi.getId();
        gui(put(url), thuQuy(), "{\"tenKhoanThu\":\"Khoản BS_DV\",\"ngungApDung\":true}").andExpect(status().isForbidden());
        gui(put(url), canBoThuPhi(), "{\"tenKhoanThu\":\"Khoản BS_DV\",\"ghiChu\":\"Hết hợp đồng\",\"ngungApDung\":true}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.ngungApDung").value(true));
        assertThatThrownBy(() -> lapKy(10, 2026)).hasMessageContaining("ngừng áp dụng");
        lapKy(9, 2026);
        nop(phaiThu(ky), "528.500");
        khoanThuService.capNhat(phi.getId(), new SuaKhoanThuForm("Khoản BS_DV", null, false, null));
        lapKy(10, 2026);
    }

    @Test
    void daCoKyThiKhongDoiTenKhoanThu() {
        khoanThuService.capNhat(phi.getId(), new SuaKhoanThuForm("Phí quản lý", null, false, null));
        lapKy(9, 2026);
        assertThatThrownBy(() -> khoanThuService.capNhat(phi.getId(), new SuaKhoanThuForm("Tên khác", null, false, null)))
                .hasMessageContaining("không đổi tên");
        assertThat(khoanThuService.capNhat(phi.getId(), new SuaKhoanThuForm("Phí quản lý", "ghi chú mới", false, null)).getGhiChu())
                .isEqualTo("ghi chú mới");
    }

    // ----- Xem trước -----

    @Test
    void xemTruocKhopVoiKyLapThatVaKhongGhiGi() throws Exception {
        taoHo("BS2", "HBS2", "60.33");
        taoHo("BS3", "HBS3", null);
        lapKy(10, 2026);
        doiGia(11, 2026, "7.777");
        var thu = kyThuService.xemTruoc(phi.getId(), new ThangNam(11, 2026));
        assertThat(jdbc.queryForObject("select count(*) from ky_thu", Integer.class)).isEqualTo(1);
        assertThat(thu.donGia()).isEqualByComparingTo("7777");
        assertThat(thu.soHoLapDuoc()).isEqualTo(2);
        assertThat(thu.canThieuDienTich()).containsExactly("BS3");
        assertThat(thu.kyTruoc().phaiThu()).isEqualByComparingTo("950810");
        assertThat(thu.daLap()).isFalse();
        lapKy(11, 2026);
        assertThat(jdbc.queryForObject("select sum(k.so_phai_thu) from khoan_phai_thu k join ky_thu y on y.id = k.ky_thu_id where y.thang = 11",
                BigDecimal.class)).isEqualByComparingTo(thu.tongDuKien());
        String url = "/api/khoan-thu/" + phi.getId() + "/xem-truoc?thang=11&nam=2026";
        http(get(url).with(canBoThuPhi())).andExpect(status().isOk()).andExpect(jsonPath("$.daLap").value(true));
        http(get(url).with(quyen("khoan_thu:r"))).andExpect(status().isForbidden());
    }

    // ----- Điều chỉnh số phải thu, hủy kỳ -----

    @Test
    void dieuChinhGiuSoBanDauVaChanSoThapHonDaThu() {
        KhoanPhaiThu p = phaiThu(lapKy(9, 2026));
        nop(p, "200.000");
        assertThatThrownBy(() -> kyThuService.dieuChinhPhaiThu(p.getId(), soMoi("199.999", "Giảm"))).hasMessageContaining("đã nộp");
        assertThatThrownBy(() -> kyThuService.dieuChinhPhaiThu(p.getId(), soMoi("300.000", " "))).hasMessageContaining("lý do");
        assertThatThrownBy(() -> kyThuService.dieuChinhPhaiThu(p.getId(), soMoi("528.500", "Giảm"))).hasMessageContaining("trùng");
        kyThuService.dieuChinhPhaiThu(p.getId(), soMoi("300.000", "Miễn giảm hộ chính sách"));
        kyThuService.dieuChinhPhaiThu(p.getId(), soMoi("200.000", "Miễn nốt"));
        KhoanPhaiThu sau = phaiThu(p.getKyThu().getId());
        assertThat(sau.getSoTinhBanDau()).as("giữ số tính lần đầu, không phải số sửa lần trước").isEqualByComparingTo("528500");
        assertThat(sau.getSoConThieu()).isEqualByComparingTo("0");
        assertThat(nhatKy("DIEU_CHINH_PHAI_THU")).contains("Lý do");
        assertThatThrownBy(() -> nop(sau, "1.000")).isInstanceOf(NghiepVuException.class);
    }

    @Test
    void mienToanBoThiKhongConNoVaDongDuocHo() throws Exception {
        Long ky = lapKy(9, 2026);
        kyThuService.dieuChinhPhaiThu(phaiThu(ky).getId(), soMoi("0", "Miễn toàn bộ"));
        http(get("/api/cong-no?thang=9&nam=2026").with(canBoThuPhi())).andExpect(status().isOk())
                .andExpect(jsonPath("$.soHo").value(0)).andExpect(jsonPath("$.tongConThieu").value(0));
        http(get("/api/thong-ke/tinh-hinh?nam=2026").with(canBoThuPhi())).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].phaiThu").value(0)).andExpect(jsonPath("$[0].tyLe").isEmpty());
    }

    /** Nhiều người mở cùng một màn hình rồi cùng bấm lưu: đúng một người được, số còn lại phải biết là mình đang xem bản cũ. */
    @Test
    void cungSuaTuMotManHinhThiChiMotNguoiDuoc() throws Exception {
        Long ky = lapKy(9, 2026);
        long khoan = phaiThu(ky).getId();
        for (int vong = 0; vong < 4; vong++) {
            int v = vong;
            chiMotNguoiDuoc("/api/ky-thu/" + ky, "$.dsPhaiThu[?(@.id==" + khoan + ")].phienBan",
                    i -> post("/api/phai-thu/" + khoan + "/dieu-chinh"), i -> "{\"soPhaiThuMoi\":\"" + (100 + v * 10 + i) + ".000\",\"lyDo\":\"Giảm\",\"phienBan\":%s}");
            chiMotNguoiDuoc("/api/khoan-thu/" + phi.getId(), "$.khoanThu.phienBan", i -> put("/api/khoan-thu/" + phi.getId()),
                    i -> "{\"tenKhoanThu\":\"" + phi.getTenKhoanThu() + "\",\"ghiChu\":\"g" + v + i + "\",\"ngungApDung\":false,\"phienBan\":%s}"); // lưu mà không đổi gì thì không tính là sửa
            chiMotNguoiDuoc("/api/khoan-thu/" + phi.getId(), "$.khoanThu.phienBan", i -> post("/api/khoan-thu/" + phi.getId() + "/don-gia"),
                    i -> "{\"thang\":" + (1 + v) + ",\"nam\":2027,\"donGia\":\"" + (5 + i) + ".000\",\"phienBan\":%s}");
        }
        String cu = phienBan("/api/ky-thu/" + ky, "$.dsPhaiThu[?(@.id==" + khoan + ")].phienBan");
        nop(phaiThu(ky), "1.000");
        gui(post("/api/phai-thu/" + khoan + "/dieu-chinh"), canBoThuPhi(), "{\"soPhaiThuMoi\":\"200.000\",\"lyDo\":\"Giảm\",\"phienBan\":" + cu + "}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.thongBao").value(org.hamcrest.Matchers.containsString("người khác cập nhật")));
    }

    private String phienBan(String url, String duong) throws Exception {
        Object v = com.jayway.jsonpath.JsonPath.read(http(get(url).with(canBoThuPhi())).andReturn().getResponse().getContentAsString(), duong);
        return String.valueOf(v instanceof java.util.List<?> l ? l.getFirst() : v);
    }

    private void chiMotNguoiDuoc(String manHinh, String duong, java.util.function.IntFunction<org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder> goi,
                                 java.util.function.IntFunction<String> noiDung) throws Exception {
        String dangXem = phienBan(manHinh, duong);
        assertThat(dangXem).matches("\\d+");
        var stt = new java.util.concurrent.atomic.AtomicInteger();
        List<Integer> ma = GiaoDichNopTienTest.chayCungLuc(6, () -> {
            int i = stt.getAndIncrement();
            return gui(goi.apply(i), canBoThuPhi(), noiDung.apply(i).formatted(dangXem)).andReturn().getResponse().getStatus();
        });
        assertThat(ma.stream().filter(m -> m < 300)).as("%s: %s", manHinh, ma).hasSize(1);
        assertThat(ma.stream().filter(m -> m == 400 || m == 409)).hasSize(5);
        assertThat(phienBan(manHinh, duong)).isNotEqualTo(dangXem);
    }

    @Test
    void nguoiThuTienKhongTuGiamDuocSoPhaiThu() throws Exception {
        Long ky = lapKy(9, 2026);
        String url = "/api/phai-thu/" + phaiThu(ky).getId() + "/dieu-chinh";
        String json = "{\"soPhaiThuMoi\":\"100.000\",\"lyDo\":\"Giảm\"}";
        gui(post(url), thuQuy(), json).andExpect(status().isForbidden());
        gui(post("/api/ky-thu/" + ky + "/huy"), thuQuy(), "{\"lyDo\":\"x\"}").andExpect(status().isForbidden());
        gui(post("/api/phai-thu/999999/dieu-chinh"), canBoThuPhi(), json).andExpect(status().isNotFound());
        gui(post(url), canBoThuPhi(), json).andExpect(status().isNoContent());
        kyThuService.chotKy(ky, "admin");
        gui(post(url), canBoThuPhi(), "{\"soPhaiThuMoi\":\"50.000\",\"lyDo\":\"Giảm\"}").andExpect(status().isBadRequest());
        gui(post("/api/ky-thu/" + ky + "/huy"), canBoThuPhi(), "{\"lyDo\":\"x\"}").andExpect(status().isBadRequest());
    }

    @Test
    void huyKyLapNhamRoiDoiGiaVaLapLai() throws Exception {
        Long ky = lapKy(9, 2026);
        gui(post("/api/ky-thu/" + ky + "/huy"), canBoThuPhi(), "{\"lyDo\":\"\"}").andExpect(status().isBadRequest());
        gui(post("/api/ky-thu/" + ky + "/huy"), canBoThuPhi(), "{\"lyDo\":\"Sai đơn giá\"}").andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("select count(*) from khoan_phai_thu", Integer.class)).isZero();
        assertThat(nhatKy("HUY_KY_THU")).contains("1 hộ").contains("Sai đơn giá");
        doiGia(9, 2026, "8.000");
        assertThat(phaiThu(lapKy(9, 2026)).getSoPhaiThu()).isEqualByComparingTo("604000");
        gui(post("/api/ky-thu/" + ky + "/huy"), canBoThuPhi(), "{\"lyDo\":\"x\"}").andExpect(status().isNotFound());
    }

    @Test
    void kyDaCoPhieuThuThiKhongHuyKeCaPhieuDaHuy() {
        Long ky = lapKy(9, 2026);
        nop(phaiThu(ky), "100.000");
        assertThatThrownBy(() -> kyThuService.huyKy(ky, new HuyGiaoDichForm("Nhầm"))).hasMessageContaining("đã có phiếu thu");
        nopTienService.huy(jdbc.queryForObject("select id from lan_nop", Long.class), new HuyGiaoDichForm("Nhầm"), "admin");
        assertThatThrownBy(() -> kyThuService.huyKy(ky, new HuyGiaoDichForm("Nhầm"))).hasMessageContaining("đã có phiếu thu");
    }

    // ----- Hai người làm cùng lúc -----

    private <T> Future<T> chay(Callable<T> lenh) {
        var ctx = SecurityContextHolder.getContext();
        return luong.submit(() -> {
            SecurityContextHolder.setContext(ctx);
            try {
                return lenh.call();
            } finally {
                SecurityContextHolder.clearContext();
            }
        });
    }

    /** Lệnh một giữ giao dịch chưa commit; lệnh hai phải chờ rồi thấy kết quả của lệnh một. */
    private Future<?> chenVao(Runnable mot, Callable<?> hai) throws Exception {
        var xongMot = new CountDownLatch(1);
        var tha = new CountDownLatch(1);
        var a = chay(() -> {
            tx.executeWithoutResult(s -> {
                mot.run();
                s.flush();
                xongMot.countDown();
                try {
                    tha.await(10, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            return null;
        });
        assertThat(xongMot.await(5, TimeUnit.SECONDS)).isTrue();
        var b = chay(hai);
        Thread.sleep(300);
        assertThat(b.isDone()).as("phải chờ người trước xong").isFalse();
        tha.countDown();
        a.get(5, TimeUnit.SECONDS);
        return b;
    }

    @Test
    void dangNopTienThiHuyKyPhaiChoRoiBiTuChoi() throws Exception {
        Long ky = lapKy(9, 2026);
        KhoanPhaiThu p = phaiThu(ky);
        var b = chenVao(() -> nop(p, "100.000"), () -> {
            kyThuService.huyKy(ky, new HuyGiaoDichForm("Nhầm"));
            return null;
        });
        assertThatThrownBy(() -> b.get(5, TimeUnit.SECONDS)).hasMessageContaining("đã có phiếu thu");
        assertThat(phaiThu(ky).getSoDaThu()).isEqualByComparingTo("100000");
    }

    @Test
    void dangGiamSoPhaiThuThiNopTheoSoCuBiTuChoi() throws Exception {
        KhoanPhaiThu p = phaiThu(lapKy(9, 2026));
        var b = chenVao(() -> kyThuService.dieuChinhPhaiThu(p.getId(), soMoi("300.000", "Giảm")), () -> {
            nop(p, "528.500");
            return null;
        });
        assertThatThrownBy(() -> b.get(5, TimeUnit.SECONDS)).hasCauseInstanceOf(NghiepVuException.class);
    }

    @Test
    void dangDoiGiaThiLapKyPhaiChoVaDungGiaMoi() throws Exception {
        var b = chenVao(() -> doiGia(9, 2026, "8.000"), () -> lapKy(9, 2026));
        assertThat(phaiThu((Long) b.get(5, TimeUnit.SECONDS)).getSoPhaiThu()).isEqualByComparingTo("604000");
    }

    @Test
    void dangLapKyThiDoiGiaThangDoBiTuChoi() throws Exception {
        var b = chenVao(() -> lapKy(9, 2026), () -> {
            doiGia(9, 2026, "8.000");
            return null;
        });
        assertThatThrownBy(() -> b.get(5, TimeUnit.SECONDS)).hasMessageContaining("Đã lập kỳ");
    }

    // ----- Nợ kỳ trước, điện thoại, tình hình thu -----

    @Test
    void thongBaoPhiKemNoKyTruocVaDanhSachNoCoDienThoai() throws Exception {
        nop(phaiThu(lapKy(8, 2026)), "528.500");
        nop(phaiThu(lapKy(9, 2026)), "500.000");
        lapKy(10, 2026);
        lapKy(11, 2026);
        http(get("/api/thong-bao-phi/ho/" + ho.getId() + "?thang=10&nam=2026").with(user("admin")
                        .authorities(() -> "perm:*:r"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.tongConThieu").value(528500))
                .andExpect(jsonPath("$.noKyTruoc.length()").value(1))
                .andExpect(jsonPath("$.noKyTruoc[0].thang").value(9))
                .andExpect(jsonPath("$.tongNoKyTruoc").value(28500))
                .andExpect(jsonPath("$.tongCanNop").value(557000))
                .andExpect(jsonPath("$.tongCanNopBangChu").isNotEmpty());
        http(get("/api/cong-no?thang=10&nam=2026").with(canBoThuPhi())).andExpect(status().isOk())
                .andExpect(jsonPath("$.ds[0].soDienThoai").value("0912345678"));
        var tep = DocExcel.doc(http(get("/api/cong-no/xuat?thang=10&nam=2026")
                        .with(quyen("khoan_phai_thu:r", "ky_thu:r", "ky_thu:e", "ho:r", "khoan_phai_thu:e")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray());
        assertThat(tep.get(0)).contains("Điện thoại");
        assertThat(tep.get(1)).contains("0912345678");
        assertThat(tep.get(1)).hasSameSizeAs(tep.get(0));
    }

    @Test
    void tinhHinhThuCongDungTungKy() throws Exception {
        taoHo("BS2", "HBS2", "100");
        taoHo("BS3", "HBS3", null);
        nop(phaiThu(lapKy(9, 2026)), "528.500");
        lapKy(10, 2026);
        lapKy(1, 2027);
        http(get("/api/thong-ke/tinh-hinh?nam=2026").with(canBoThuPhi())).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].thang").value(9))
                .andExpect(jsonPath("$[0].soHo").value(3))
                .andExpect(jsonPath("$[0].soHoNopDu").value(1))
                .andExpect(jsonPath("$[0].soHoChuaLap").value(1))
                .andExpect(jsonPath("$[0].phaiThu").value(1228500))
                .andExpect(jsonPath("$[0].conThieu").value(700000))
                .andExpect(jsonPath("$[0].tyLe").value(43.0));
        http(get("/api/thong-ke/tinh-hinh?nam=1999").with(canBoThuPhi())).andExpect(status().isBadRequest());
        http(get("/api/thong-ke/tinh-hinh?nam=2026").with(quyen("ho:r"))).andExpect(status().isForbidden());
    }

    // ----- Nhân khẩu -----

    private NhanKhau them(String ma, String ten, String cccd) {
        NhanKhauForm f = CuDanTest.nhanKhau(ma, ten, "1990-01-01");
        f.setSoCccd(cccd);
        return nhanKhauService.them(ho.getId(), f, "admin");
    }

    private void datChuHo(NhanKhau n) {
        jdbc.update("update ho set chu_ho_id = ?, nguoi_dai_dien = ? where id = ?", n.getId(), n.getHoTen(), ho.getId());
        jdbc.update("update nhan_khau set quan_he_chu_ho = 'Chủ hộ' where id = ?", n.getId());
    }

    @Test
    void suaTenChuHoThiTenTrenHoDoiTheo() throws Exception {
        NhanKhau an = them("BS01", "Nguyễn Văn Am", "001090000001");
        datChuHo(an);
        String url = "/api/ho/" + ho.getId() + "/nhan-khau/" + an.getId();
        String json = "{\"hoTen\":\"Nguyễn Văn An\",\"ngaySinh\":\"1990-02-01\",\"soCccd\":\"001090000002\",\"quanHeChuHo\":\"Con\",\"phienBan\":%d}";
        gui(put(url), chiXem(), json.formatted(0)).andExpect(status().isForbidden());
        gui(put(url), canBoCuDan(), json.formatted(0)).andExpect(status().isOk())
                .andExpect(jsonPath("$.hoTen").value("Nguyễn Văn An")).andExpect(jsonPath("$.quanHeChuHo").value("Chủ hộ"));
        assertThat(jdbc.queryForObject("select nguoi_dai_dien from ho where id = ?", String.class, ho.getId())).isEqualTo("Nguyễn Văn An");
        assertThat(nhatKy("SUA_NHAN_KHAU")).contains("số CCCD").as("nhật ký không được chép số CCCD").doesNotContain("0010900");
        gui(put(url), canBoCuDan(), json.formatted(0)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.thongBao").value(containsString("người khác cập nhật")));
        gui(put("/api/ho/" + taoHo("BS2", "HBS2", "50").getId() + "/nhan-khau/" + an.getId()), canBoCuDan(), json.formatted(1))
                .andExpect(status().isNotFound());
    }

    @Test
    void cccdPhaiDungDangVaKhongTrung() {
        them("BS01", "An", "001090000001");
        NhanKhau binh = them("BS02", "Bình", null);
        assertThatThrownBy(() -> them("BS03", "Châu", "001090000001")).hasMessageContaining("BS01");
        assertThatThrownBy(() -> them("BS03", "Châu", "00109")).hasMessageContaining("12 chữ số");
        NhanKhauForm f = CuDanTest.nhanKhau(null, "Bình", "1990-01-01");
        f.setSoCccd("001090000001");
        assertThatThrownBy(() -> nhanKhauService.sua(ho.getId(), binh.getId(), f)).hasMessageContaining("BS01");
        f.setSoCccd("001090000009");
        nhanKhauService.sua(ho.getId(), binh.getId(), f);
        f.setHoTen("Bình An");
        assertThat(nhanKhauService.sua(ho.getId(), binh.getId(), f).getHoTen()).as("giữ số của chính mình thì được").isEqualTo("Bình An");
    }

    @Test
    void khongTuNhanLaChuHoKhiHoDaCoChuHo() {
        datChuHo(them("BS01", "An", null));
        NhanKhau binh = them("BS02", "Bình", null);
        NhanKhauForm f = CuDanTest.nhanKhau(null, "Bình", "1990-01-01");
        f.setQuanHeChuHo("chủ hộ");
        assertThatThrownBy(() -> nhanKhauService.sua(ho.getId(), binh.getId(), f)).hasMessageContaining("Đổi chủ hộ");
    }

    @Test
    void chiNguoiQuanLyCuDanThayCccd() throws Exception {
        them("BS01", "An", "001090000001");
        http(get("/api/ho/" + ho.getId()).with(canBoCuDan())).andExpect(status().isOk())
                .andExpect(jsonPath("$.dangO[0].soCccd").value("001090000001"));
        http(get("/api/ho/" + ho.getId()).with(chiXem())).andExpect(status().isOk())
                .andExpect(jsonPath("$.dangO[0].soCccd").isEmpty());
        http(get("/api/nhan-khau").with(canBoCuDan())).andExpect(status().isOk())
                .andExpect(content().string(containsString("001090000001")));
        http(get("/api/nhan-khau").with(chiXem())).andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString("001090000001"))));
    }

    // ----- Dừng tạm trú, tạm vắng -----

    private Long tamVang(NhanKhau n, LocalDate tu, LocalDate den) {
        TamTruForm f = new TamTruForm();
        f.setNhanKhauId(n.getId());
        f.setLoai(LoaiTamTru.TAM_VANG);
        f.setTuNgay(tu.toString());
        f.setDenNgay(den.toString());
        return tamTruService.ghi(ho.getId(), f, "admin").getId();
    }

    @Test
    void veSomThiDungDotVaGhiDotMoiDuoc() throws Exception {
        NhanKhau an = them("BS01", "An", null);
        Long dot = tamVang(an, NAY.minusDays(10), NAY.plusDays(20));
        String url = "/api/ho/" + ho.getId() + "/tam-tru/" + dot + "/ket-thuc";
        gui(post(url), chiXem(), "{\"ngayDung\":\"" + NAY + "\"}").andExpect(status().isForbidden());
        for (LocalDate sai : List.of(NAY.minusDays(11), NAY.plusDays(1))) {
            gui(post(url), canBoCuDan(), "{\"ngayDung\":\"" + sai + "\"}").andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.loi.ngayDung").isNotEmpty());
        }
        gui(post(url), canBoCuDan(), "{}").andExpect(status().isBadRequest());
        gui(post(url), canBoCuDan(), "{\"ngayDung\":\"" + NAY + "\"}").andExpect(status().isNoContent());
        gui(post(url), canBoCuDan(), "{\"ngayDung\":\"" + NAY + "\"}").andExpect(status().isBadRequest());
        assertThatThrownBy(() -> tamVang(an, NAY.minusDays(1), NAY.plusDays(2))).as("hôm qua vẫn thuộc đợt cũ")
                .isInstanceOf(NghiepVuException.class);
        tamVang(an, NAY, NAY.plusDays(5));
    }

    @Test
    void dotChuaBatDauThiHuyCaDot() {
        NhanKhau an = them("BS01", "An", null);
        LocalDate tu = NAY.plusDays(5);
        Long dot = tamVang(an, tu, NAY.plusDays(9));
        tamTruService.ketThuc(ho.getId(), dot, new KetThucTamTruForm(tu.toString()));
        tamVang(an, NAY, NAY.plusDays(9));
    }

    // ----- Xuất danh sách hộ -----

    @Test
    void xuatHoDungBoLocVaDemNguoiDangO() throws Exception {
        them("BS01", "An", null);
        NhanKhau binh = them("BS02", "Bình", null);
        nhanKhauService.chuyenDi(ho.getId(), binh.getId(), CuDanTest.chuyenDi(NAY.toString()), "admin");
        taoHo("CS2", "HCS2", null);
        var tatCa = DocExcel.doc(http(get("/api/ho/xuat").with(canBoCuDan())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray());
        assertThat(tatCa).hasSize(3);
        assertThat(tatCa.get(1)).startsWith("HBS1", "BS1").contains("0912345678", "1", "Đang ở");
        var loc = DocExcel.doc(http(get("/api/ho/xuat?kieu=DAU_MA&q=hcs").with(canBoCuDan())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray());
        assertThat(loc).hasSize(2);
        var chua = DocExcel.doc(http(get("/api/ho/xuat?q=cs2").with(canBoCuDan())).andReturn().getResponse().getContentAsByteArray());
        assertThat(chua).hasSize(2);
        http(get("/api/ho/xuat").with(chiXem())).andExpect(status().isForbidden());
    }

    // ----- Cấp lại mật khẩu -----

    private String dangNhap(String ten, String mk, int ma) throws Exception {
        return http(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"" + ten + "\",\"matKhau\":\"" + mk + "\"}"))
                .andExpect(status().is(ma)).andReturn().getResponse().getContentAsString().replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }

    @Test
    void capLaiMatKhauThuHoiPhienCu() throws Exception {
        jdbc.update("""
                insert into tai_khoan (ten_dang_nhap, mat_khau, ho_ten, vai_tro, hoat_dong)
                select 'quenmk', mat_khau, 'Người quên', 'CHI_XEM', true
                from tai_khoan where ten_dang_nhap = 'admin'""");
        Long id = jdbc.queryForObject("select id from tai_khoan where ten_dang_nhap = 'quenmk'", Long.class);
        Long idAdmin = jdbc.queryForObject("select id from tai_khoan where ten_dang_nhap = 'admin'", Long.class);
        String cu = dangNhap("quenmk", "admin12345", 200);
        http(get("/api/ho").header("Authorization", "Bearer " + cu)).andExpect(status().isOk());

        var quanLy = quyen("tai_khoan:r", "tai_khoan:w", "tai_khoan:e", "*:r");
        String url = "/api/tai-khoan/" + id + "/mat-khau";
        gui(post(url), quyen("tai_khoan:r", "tai_khoan:w"), "{\"matKhauMoi\":\"moi-hoan-toan\"}").andExpect(status().isForbidden());
        gui(post(url), quanLy, "{\"matKhauMoi\":\"ngan\"}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.loi.matKhauMoi").isNotEmpty());
        gui(post(url), quanLy, "{}").andExpect(status().isBadRequest());
        gui(post("/api/tai-khoan/" + idAdmin + "/mat-khau"), quanLy, "{\"matKhauMoi\":\"moi-hoan-toan\"}").andExpect(status().isBadRequest());
        gui(post(url), quanLy, "{\"matKhauMoi\":\"moi-hoan-toan\"}").andExpect(status().isNoContent());

        http(get("/api/ho").header("Authorization", "Bearer " + cu)).andExpect(status().isUnauthorized());
        dangNhap("quenmk", "admin12345", 401);
        dangNhap("quenmk", "moi-hoan-toan", 200);
        assertThat(nhatKy("CAP_LAI_MAT_KHAU")).doesNotContain("moi-hoan-toan");
    }
}
