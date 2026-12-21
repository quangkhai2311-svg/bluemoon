package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.chung.MaGiaoDich;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;

/** Qua JWT + MockMvc, mỗi yêu cầu có giao dịch riêng để kiểm tra cả commit và rollback. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:hoi-quy-phi;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class HoiQuyThuPhiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @MockitoSpyBean JdbcTemplate jdbc;
    String bearer;

    @BeforeEach
    void dangNhap() throws Exception {
        bearer = "Bearer " + gui("/auth/login", Map.of("tenDangNhap", "admin",
                "matKhau", "admin12345"), 200).get("token").asText();
    }

    @AfterEach
    void donDep() {
        for (String bang : List.of("lan_nop", "dong_gop", "khoan_phai_thu", "ky_thu",
                "dot_dong_gop", "khoan_thu", "ho", "can_ho")) {
            jdbc.update("delete from " + bang);
        }
    }

    JsonNode gui(String path, Object body, int code) throws Exception {
        var req = body == null ? get("/api" + path)
                : post("/api" + path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        if (bearer != null) req.header("Authorization", bearer);
        return json.readTree(mvc.perform(req).andExpect(status().is(code)).andReturn().getResponse().getContentAsByteArray());
    }

    void taoHo(int n) {
        var can = new ArrayList<Object[]>();
        var ho = new ArrayList<Object[]>();
        for (int i = 1; i <= n; i++) {
            can.add(new Object[]{i, "A" + i, 1, 80});
            ho.add(new Object[]{i, "H%04d".formatted(i), i, "Chủ hộ " + i, LocalDate.now()});
        }
        jdbc.batchUpdate("insert into can_ho (id,ma_can_ho,tang,dien_tich) values (?,?,?,?)", can);
        jdbc.batchUpdate("insert into ho (id,ma_ho,can_ho_id,nguoi_dai_dien,ngay_lap) values (?,?,?,?,?)", ho);
    }

    String taoPhi(String gia) throws Exception {
        var form = ThuPhiTest.khoanThu("PDV", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, gia);
        return "/khoan-thu/" + gui("/khoan-thu", form, 201).get("id").asLong() + "/ky";
    }

    @Test
    void haiDuongLapKyChaySongSongVaPhanTrang() throws Exception {
        var thang = ThuPhiTest.thang(12, 2026);
        String path = taoPhi("7000");
        long id = gui(path, thang, 201).get("kyThu").get("id").asLong();
        taoHo(500);
        var thuTu = new AtomicInteger();
        var ds = GiaoDichNopTienTest.chayCungLuc(2, () -> thuTu.getAndIncrement() == 0
                ? gui(path, thang, 201) : gui("/ky-thu/" + id + "/lap-lai", Map.of(), 200));
        assertThat(ds).extracting(r -> r.get("lapMoi").asInt()).containsExactlyInAnyOrder(0, 500);
        assertThat(jdbc.queryForObject("select count(*) from khoan_phai_thu", Integer.class)).isEqualTo(500);
        ArgumentCaptor<List<Object[]>> lo = ArgumentCaptor.captor();
        verify(jdbc, times(3)).batchUpdate(contains("insert into khoan_phai_thu"), lo.capture());
        assertThat(lo.getAllValues()).extracting(List::size).containsExactly(200, 200, 100);
        assertThat(gui("/ho?page=4&size=100", null, 200).get(99).get("maHo").asText()).isEqualTo("H0500");
        assertThat(gui("/ho?kieu=DUNG_MA&q=h0500", null, 200).size()).isEqualTo(1);
        assertThat(gui("/ho?kieu=DAU_MA&q=h049", null, 200).size()).isEqualTo(10);
        assertThat(gui("/ho?kieu=DAU_MA&q=H_", null, 200).size()).isZero();
    }

    @Test
    void quaGioiHanLoSauRollbackCaKy() throws Exception {
        taoHo(201);
        jdbc.update("update can_ho set dien_tich=999999 where id=201");
        gui(taoPhi("999999999999"), ThuPhiTest.thang(12, 2026), 400);
        assertThat(jdbc.queryForObject("select count(*) from khoan_phai_thu", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from ky_thu", Integer.class)).isZero();
    }

    @Test
    void nopLaiDungPhienVaTuChoiKhacNoiDung() throws Exception {
        taoHo(2);
        long id = gui(taoPhi("7000"), ThuPhiTest.thang(12, 2026), 201).get("kyThu").get("id").asLong();
        var ds = gui("/ky-thu/" + id, null, 200).get("dsPhaiThu");
        var f = new NopTienForm();
        f.setKhoanPhaiThuId(ds.get(0).get("id").asLong());
        f.setMaPhien("phien-thu-1");
        f.setSoTien("100.000");
        f.setHoId(2L);
        gui("/nop-tien", f, 400);
        f.setHoId(1L);
        long phieu = gui("/nop-tien", f, 201).get("lanNop").get("id").asLong();
        f.setSoTien("100000");
        assertThat(gui("/nop-tien", f, 201).get("ghiTrung").asBoolean()).isTrue();
        f.setHinhThuc("KHONG_HOP_LE");
        assertThat(gui("/nop-tien", f, 400).get("loi").has("hinhThuc")).isTrue();
        f.setHinhThuc("CHUYEN_KHOAN");
        gui("/nop-tien", f, 409);
        f.setHinhThuc("TIEN_MAT");
        f.setSoTien("200000");
        gui("/nop-tien", f, 409);
        f.setSoTien("100000");
        f.setHoId(2L);
        f.setKhoanPhaiThuId(ds.get(1).get("id").asLong());
        gui("/nop-tien", f, 409);
        assertThat(jdbc.queryForObject("select sum(so_da_thu) from khoan_phai_thu", Long.class)).isEqualTo(100000);
        jdbc.update("update ho set nguoi_dai_dien='Tên mới' where id=1");
        var xn = gui("/xac-nhan/nop-tien/" + phieu, null, 200);
        assertThat(xn.get("chuHo").asText()).isEqualTo("Chủ hộ 1");
        assertThat(xn.get("maGiaoDich").asText()).isEqualTo(MaGiaoDich.nopTien(phieu));
    }

    @Test
    void tuChoiSoTienQuaTranVaDocDuocPhieuCu() throws Exception {
        taoHo(1);
        gui(taoPhi("20000000000"), ThuPhiTest.thang(12, 2026), 201);
        Long id = jdbc.queryForObject("select id from khoan_phai_thu", Long.class);
        gui("/nop-tien", Map.of("khoanPhaiThuId", id, "maPhien", "qua-tran", "soTien", "1000000000000"), 400);
        assertThat(jdbc.queryForObject("select so_da_thu from khoan_phai_thu", Long.class)).isZero();
        jdbc.update("""
                insert into lan_nop (ma_phien, khoan_phai_thu_id, so_tien, nguoi_thu, thoi_diem)
                values ('cu', ?, 1000000000000, 'admin', current_timestamp)
                """, id);
        Long phieu = jdbc.queryForObject("select id from lan_nop", Long.class);
        assertThat(gui("/xac-nhan/nop-tien/" + phieu, null, 200).get("soTienBangChu").asText())
                .isEqualTo("Một nghìn tỷ đồng");
    }

    @Test
    void dongGopVaGioiHanDuLieu() throws Exception {
        taoHo(2);
        var kt = ThuPhiTest.khoanThu("Q", LoaiKhoanThu.TU_NGUYEN, null, null);
        kt.setGhiChu("a".repeat(256));
        gui("/khoan-thu", kt, 400);
        kt.setGhiChu(null);
        kt.setDonGia("10000000000000");
        gui("/khoan-thu", kt, 400);
        kt.setDonGia(null);
        String path = "/khoan-thu/" + gui("/khoan-thu", kt, 201).get("id").asLong() + "/dot";
        var dot = new DotDongGopForm();
        dot.setNgayBatDau(LocalDate.now().minusDays(1).toString());
        dot.setNgayKetThuc(LocalDate.now().plusDays(1).toString());
        dot.setTenDot("b".repeat(101));
        gui(path, dot, 400);
        dot.setTenDot("Đợt 1");
        var f = new DongGopForm();
        f.setDotId(gui(path, dot, 201).get("id").asLong());
        f.setHoId(1L);
        f.setMaPhien("phien-dong-1");
        f.setSoTien("90000");
        long phieu = gui("/dong-gop", f, 201).get("dongGop").get("id").asLong();
        assertThat(gui("/dong-gop", f, 201).get("ghiTrung").asBoolean()).isTrue();
        f.setHinhThuc("KHONG_HOP_LE");
        assertThat(gui("/dong-gop", f, 400).get("loi").has("hinhThuc")).isTrue();
        f.setHinhThuc("CHUYEN_KHOAN");
        gui("/dong-gop", f, 409);
        f.setHinhThuc("TIEN_MAT");
        f.setHoId(2L);
        gui("/dong-gop", f, 409);
        f.setHoId(1L);
        f.setSoTien("50000");
        gui("/dong-gop", f, 409);
        assertThat(jdbc.queryForObject("select count(*) from dong_gop", Integer.class)).isOne();
        jdbc.update("update ho set nguoi_dai_dien='Tên mới' where id=1");
        var xn = gui("/xac-nhan/dong-gop/" + phieu, null, 200);
        assertThat(xn.get("chuHo").asText()).isEqualTo("Chủ hộ 1");
        assertThat(xn.get("maGiaoDich").asText()).isEqualTo(MaGiaoDich.dongGop(phieu));
    }

    @Test
    void xuatCongNoQuaNhieuLoKhongMatKhoanCungHo() throws Exception {
        taoHo(201);
        var thang = ThuPhiTest.thang(12, 2026);
        gui(taoPhi("7000"), thang, 201);
        for (String ma : List.of("PHI2", "PHI3")) {
            var phi = ThuPhiTest.khoanThu(ma, LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "20000");
            long id = gui("/khoan-thu", phi, 201).get("id").asLong();
            gui("/khoan-thu/" + id + "/ky", thang, 201);
        }
        var file = mvc.perform(get("/api/cong-no/xuat?thang=12&nam=2026").header("Authorization", bearer))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        var dong = DocExcel.doc(file);
        assertThat(dong).hasSize(605);
        for (int i = 0; i < 603; i++) {
            assertThat(dong.get(i + 1).getFirst()).isEqualTo("H%04d".formatted(i / 3 + 1));
        }
        assertThat(new java.math.BigDecimal(dong.getLast().get(8))).isEqualByComparingTo("120600000");
    }
}
