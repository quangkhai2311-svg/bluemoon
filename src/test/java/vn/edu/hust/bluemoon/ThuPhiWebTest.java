package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.cudan.*;
import vn.edu.hust.bluemoon.taikhoan.VaiTro;
import vn.edu.hust.bluemoon.thuphi.*;

/** Phân quyền thu phí (NFR-001, R-07) và các luồng thu phí chạy qua giao diện web. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ThuPhiWebTest {

    @Autowired MockMvc mvc;
    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired KhoanThuService khoanThuService;
    @Autowired KyThuService kyThuService;
    @Autowired LanNopRepository lanNopRepo;
    @Autowired KhoanThuRepository khoanThuRepo;

    /** Người dùng giả lập mang đúng tập quyền của vai trò. */
    static RequestPostProcessor vaiTro(VaiTro v) {
        GrantedAuthority[] q = v.getQuyen().stream().map(x -> new SimpleGrantedAuthority(x.name())).toArray(GrantedAuthority[]::new);
        return user(v.name().toLowerCase()).authorities(Arrays.asList(q));
    }

    Ho ho;
    KyThu ky;
    KhoanPhaiThu phaiThu;

    @BeforeEach
    void chuanBi() {
        CanHo c = canHoService.tao(CuDanTest.canHo("A1203", "75.5"));
        ho = hoService.tao(CuDanTest.ho("H001", c.getId(), "Nguyễn Văn An"));
        KhoanThu k = khoanThuService.tao(ThuPhiTest.khoanThu("PDV", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7.000"), "canbothu");
        ky = kyThuService.lapKy(k.getId(), ThuPhiTest.thang(12, 2026), "canbothu").kyThu();
        phaiThu = kyThuService.dsPhaiThu(ky.getId()).getFirst();
    }

    String moFormLayMaPhien(RequestPostProcessor ai) throws Exception {
        String html = mvc.perform(get("/nop-tien/moi").param("phaiThu", phaiThu.getId().toString()).with(ai))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Matcher m = Pattern.compile("name=\"maPhien\" value=\"([0-9a-f-]{36})\"").matcher(html);
        assertThat(m.find()).as("form có mã phiên").isTrue();
        return m.group(1);
    }

    @Nested
    class PhanQuyen {

        @Test
        void thuQuyGhiNopDuocNhungKhongTaoKhoanThuKhongLapKy() throws Exception {
            RequestPostProcessor tq = vaiTro(VaiTro.THU_QUY);
            mvc.perform(get("/khoan-thu").with(tq)).andExpect(status().isOk());
            mvc.perform(get("/khoan-thu/them").with(tq)).andExpect(status().isForbidden());
            mvc.perform(post("/khoan-thu").with(tq).with(csrf()).param("maKhoanThu", "X").param("tenKhoanThu", "X")
                    .param("loai", "TU_NGUYEN")).andExpect(status().isForbidden());
            mvc.perform(post("/ky-thu/{id}/lap-lai", ky.getId()).with(tq).with(csrf())).andExpect(status().isForbidden());
            mvc.perform(post("/nop-tien").with(tq).with(csrf()).param("khoanPhaiThuId", phaiThu.getId().toString())
                    .param("maPhien", moFormLayMaPhien(tq)).param("soTien", "100.000")).andExpect(status().is3xxRedirection());
            assertThat(lanNopRepo.count()).isEqualTo(1);
            // thủ quỹ xem được hộ để tìm người nộp nhưng không sửa hồ sơ cư dân
            mvc.perform(get("/ho").with(tq)).andExpect(status().isOk());
            mvc.perform(get("/ho/{id}/sua", ho.getId()).with(tq)).andExpect(status().isForbidden());
        }

        @Test
        void canBoThuPhiLapKyDuocNhungKhongGhiTien() throws Exception {
            RequestPostProcessor cb = vaiTro(VaiTro.CAN_BO_THU_PHI);
            mvc.perform(get("/khoan-thu/them").with(cb)).andExpect(status().isOk());
            mvc.perform(post("/khoan-thu").with(cb).with(csrf()).param("maKhoanThu", "QKH").param("tenKhoanThu", "Quỹ khuyến học")
                    .param("loai", "TU_NGUYEN")).andExpect(status().is3xxRedirection());
            assertThat(khoanThuRepo.existsByMaKhoanThuIgnoreCase("QKH")).isTrue();
            mvc.perform(get("/nop-tien/moi").param("phaiThu", phaiThu.getId().toString()).with(cb)).andExpect(status().isForbidden());
            mvc.perform(post("/nop-tien").with(cb).with(csrf()).param("khoanPhaiThuId", phaiThu.getId().toString())
                    .param("maPhien", "11111111-1111-1111-1111-111111111111").param("soTien", "100.000"))
                    .andExpect(status().isForbidden());
            assertThat(lanNopRepo.count()).isZero();
        }

        @Test
        void chiXemXemDuocThuPhiNhungKhongThaoTacDuoc() throws Exception {
            RequestPostProcessor xem = vaiTro(VaiTro.CHI_XEM);
            mvc.perform(get("/ky-thu/{id}", ky.getId()).with(xem)).andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Ghi nộp</a>"))));
            mvc.perform(post("/khoan-thu/{id}/ky", ky.getKhoanThu().getId()).with(xem).with(csrf())
                    .param("thang", "1").param("nam", "2027")).andExpect(status().isForbidden());
            mvc.perform(post("/nop-tien").with(xem).with(csrf())).andExpect(status().isForbidden());
        }

        @Test
        void canBoCuDanKhongXemThuPhi() throws Exception {
            RequestPostProcessor cd = vaiTro(VaiTro.CAN_BO_CU_DAN);
            for (String url : new String[]{"/khoan-thu", "/ky-thu/" + ky.getId(), "/nop-tien", "/nop-tien/ho/" + ho.getId()}) {
                mvc.perform(get(url).with(cd)).andExpect(status().isForbidden());
            }
        }
    }

    @Nested
    class GiaoDien {

        @Test
        void US011_guiLaiCungFormHaiLanChiGhiMotLan() throws Exception {
            RequestPostProcessor tq = vaiTro(VaiTro.THU_QUY);
            String maPhien = moFormLayMaPhien(tq);
            for (int i = 0; i < 2; i++) {
                mvc.perform(post("/nop-tien").with(tq).with(csrf()).param("khoanPhaiThuId", phaiThu.getId().toString())
                        .param("maPhien", maPhien).param("soTien", "528.500"))
                        .andExpect(status().is3xxRedirection())
                        .andExpect(i == 0 ? flash().attributeExists("thongBao") : flash().attribute("canhBao", containsString("không ghi thêm")));
            }
            assertThat(lanNopRepo.count()).isEqualTo(1);
            // mở form mới là một lần nộp khác, mang mã phiên khác
            assertThat(moFormLayMaPhien(tq)).isNotEqualTo(maPhien);
        }

        @Test
        void US010_AC2_loiNhapHienCanhO() throws Exception {
            RequestPostProcessor tq = vaiTro(VaiTro.THU_QUY);
            mvc.perform(post("/nop-tien").with(tq).with(csrf()).param("khoanPhaiThuId", phaiThu.getId().toString())
                            .param("maPhien", moFormLayMaPhien(tq)).param("soTien", "abc"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Số tiền phải là số")));
            mvc.perform(post("/nop-tien").with(tq).with(csrf()).param("khoanPhaiThuId", phaiThu.getId().toString())
                            .param("maPhien", moFormLayMaPhien(tq)).param("soTien", "999.999.999"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("vượt số còn thiếu (528.500 đ)")));
            assertThat(lanNopRepo.count()).isZero();
        }

        @Test
        void US003_timHoKhongThayThiBao() throws Exception {
            RequestPostProcessor tq = vaiTro(VaiTro.THU_QUY);
            mvc.perform(get("/ho").param("q", "H999").with(tq)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("Không tìm thấy hộ nào khớp")));
            mvc.perform(get("/ho").param("q", "a1203").with(tq)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("Tìm thấy 1 hộ")));
        }

        @Test
        void US003_suaHoBoTrongThiBaoLoiCanhO() throws Exception {
            RequestPostProcessor cd = vaiTro(VaiTro.CAN_BO_CU_DAN);
            mvc.perform(post("/ho/{id}/sua", ho.getId()).with(cd).with(csrf()).param("nguoiDaiDien", ""))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Chưa nhập người đại diện")));
            mvc.perform(post("/ho/{id}/sua", ho.getId()).with(cd).with(csrf()).param("nguoiDaiDien", "Trần Thị Bình"))
                    .andExpect(status().is3xxRedirection());
            assertThat(hoService.lay(ho.getId()).getNguoiDaiDien()).isEqualTo("Trần Thị Bình");
        }

        @Test
        void US006_ghiTamVangQuaGiaoDienThiHienTrongHo() throws Exception {
            RequestPostProcessor cd = vaiTro(VaiTro.CAN_BO_CU_DAN);
            mvc.perform(post("/ho/{id}/nhan-khau", ho.getId()).with(cd).with(csrf())
                    .param("maNhanKhau", "NK001").param("hoTen", "Nguyễn Văn An").param("ngaySinh", "1980-05-20"));
            Long nhanKhauId = mvc.perform(get("/ho/{id}", ho.getId()).with(cd)).andReturn().getModelAndView()
                    .getModel().entrySet().stream().filter(e -> e.getKey().equals("dangO")).findFirst()
                    .map(e -> ((java.util.List<?>) e.getValue()).getFirst()).map(n -> ((NhanKhau) n).getId()).orElseThrow();
            java.time.LocalDate homNay = java.time.LocalDate.now();
            mvc.perform(post("/ho/{id}/tam-tru", ho.getId()).with(cd).with(csrf()).param("nhanKhauId", nhanKhauId.toString())
                            .param("loai", "TAM_VANG").param("tuNgay", homNay.minusDays(1).toString())
                            .param("denNgay", homNay.plusDays(1).toString()).param("diaDiem", "Đà Nẵng"))
                    .andExpect(status().is3xxRedirection());
            mvc.perform(get("/ho/{id}", ho.getId()).with(cd)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("Tạm vắng đến")));
            mvc.perform(post("/ho/{id}/tam-tru", ho.getId()).with(cd).with(csrf()).param("nhanKhauId", nhanKhauId.toString())
                            .param("loai", "TAM_TRU").param("tuNgay", "2027-01-10").param("denNgay", "2027-01-01"))
                    .andExpect(status().isOk()).andExpect(content().string(containsString("Ngày kết thúc phải từ ngày bắt đầu")));
        }

        @Test
        void cacTrangThuPhiHienThiDuocVoiQuanTri() throws Exception {
            RequestPostProcessor qt = vaiTro(VaiTro.QUAN_TRI);
            mvc.perform(post("/nop-tien").with(qt).with(csrf()).param("khoanPhaiThuId", phaiThu.getId().toString())
                    .param("maPhien", moFormLayMaPhien(qt)).param("soTien", "100.000"));
            Long lanNopId = lanNopRepo.findAll().getFirst().getId();
            for (String url : new String[]{"/", "/khoan-thu", "/khoan-thu/them", "/khoan-thu/" + ky.getKhoanThu().getId(),
                    "/ky-thu/" + ky.getId(), "/nop-tien", "/nop-tien?q=H001", "/nop-tien/ho/" + ho.getId(),
                    "/nop-tien/" + lanNopId, "/ho/" + ho.getId(), "/ho/" + ho.getId() + "/sua"}) {
                mvc.perform(get(url).with(qt)).andExpect(status().isOk());
            }
            mvc.perform(get("/ky-thu/{id}", ky.getId()).with(qt))
                    .andExpect(content().string(containsString("528.500 đ")))
                    .andExpect(content().string(containsString("428.500 đ")));
        }
    }
}
