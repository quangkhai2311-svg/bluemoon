package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.sql.SQLException;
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
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import vn.edu.hust.bluemoon.cauhinh.baomat.PhienHeThong;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.MoCong;
import vn.edu.hust.bluemoon.chung.MaGiaoDich;
import vn.edu.hust.bluemoon.thuphi.dto.DongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.DotDongGopForm;
import vn.edu.hust.bluemoon.thuphi.dto.NopTienForm;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuRepository;

/** Qua JWT + MockMvc, mỗi yêu cầu có giao dịch riêng để kiểm tra cả commit và rollback. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:hoi-quy-phi;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class HoiQuyThuPhiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired DbGateway dbGateway;
    @MockitoSpyBean JdbcTemplate jdbc;
    @MockitoSpyBean KhoanPhaiThuRepository phaiThu;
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
            ho.add(new Object[]{i, "H%04d".formatted(i), i, i, "Chủ hộ " + i, LocalDate.now()});
        }
        jdbc.batchUpdate("insert into can_ho (id,ma_can_ho,tang,dien_tich) values (?,?,?,?)", can);
        jdbc.batchUpdate("insert into ho (id,ma_ho,can_ho_id,can_ho_dang_o_id,nguoi_dai_dien,ngay_lap) values (?,?,?,?,?,?)", ho);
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

    /** US-013 AC1: giấy xác nhận phải khớp với giao dịch đã lưu trong CSDL, đủ sáu mục cư dân cần đối chiếu. */
    @Test
    void US013_AC1_giayXacNhanDuMaHoKhoanTienNgayNguoiThu() throws Exception {
        taoHo(2);
        long ky = gui(taoPhi("7000"), ThuPhiTest.thang(12, 2026), 201).get("kyThu").get("id").asLong();
        var f = new NopTienForm();
        f.setKhoanPhaiThuId(gui("/ky-thu/" + ky, null, 200).get("dsPhaiThu").get(1).get("id").asLong());
        f.setMaPhien("phien-us013");
        f.setSoTien("123.000");
        long phieu = gui("/nop-tien", f, 201).get("lanNop").get("id").asLong();
        var luu = jdbc.queryForMap("select so_tien, nguoi_thu, thoi_diem from lan_nop where id = ?", phieu);
        var xn = gui("/xac-nhan/nop-tien/" + phieu, null, 200);
        assertThat(xn.get("maGiaoDich").asText()).isEqualTo(MaGiaoDich.nopTien(phieu));
        assertThat(xn.get("maHo").asText()).isEqualTo("H0002");
        assertThat(xn.get("noiDung").asText()).contains(
                jdbc.queryForObject("select ten_khoan_thu from khoan_thu", String.class), "12/2026");
        assertThat(xn.get("soTien").decimalValue()).isEqualByComparingTo("123000")
                .isEqualByComparingTo((java.math.BigDecimal) luu.get("so_tien"));
        var luc = java.time.LocalDateTime.parse(xn.get("thoiDiem").asText());
        assertThat(luc.toLocalDate()).isEqualTo(LocalDate.now());
        assertThat(luc).isEqualTo(((java.sql.Timestamp) luu.get("thoi_diem")).toLocalDateTime());
        assertThat(xn.get("nguoiThu").asText()).isNotBlank().isEqualTo(jdbc.queryForObject(
                "select ho_ten from tai_khoan where ten_dang_nhap = ?", String.class, luu.get("nguoi_thu")));
    }

    @Test
    void BUG011_giayXacNhanTachRoChuHoVaNguoiNop() throws Exception {
        taoHo(1);
        long ky = gui(taoPhi("7000"), ThuPhiTest.thang(12, 2026), 201).get("kyThu").get("id").asLong();
        var f = new NopTienForm();
        f.setKhoanPhaiThuId(gui("/ky-thu/" + ky, null, 200).get("dsPhaiThu").get(0).get("id").asLong());
        f.setMaPhien("phien-bug011");
        f.setSoTien("1000");
        f.setNguoiNop("Người nộp hộ");
        var xn = gui("/xac-nhan/nop-tien/" + gui("/nop-tien", f, 201).get("lanNop").get("id").asLong(), null, 200);
        assertThat(xn.get("chuHo").asText()).isEqualTo("Chủ hộ 1");
        assertThat(xn.get("nguoiNop").asText()).isEqualTo("Người nộp hộ");
    }

    /** Bốn người cùng lưu một mã: đúng một người được, những người còn lại nhận lời báo trùng ở ô mã chứ không phải lỗi 500. */
    @Test
    void BUG012_cungTaoMotMaThiChiMotNguoiDuocVaKhongAiGapLoi500() throws Exception {
        for (int lan = 0; lan < 10; lan++) {
            var canHo = Map.of("maCanHo", "TR" + lan, "tang", 1, "dienTich", 50);
            var khoanThu = ThuPhiTest.khoanThu("TR" + lan, LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7000");
            for (var viec : Map.of("/can-ho", canHo, "/khoan-thu", (Object) khoanThu).entrySet()) {
                byte[] than = json.writeValueAsBytes(viec.getValue());
                var ma = GiaoDichNopTienTest.chayCungLuc(4, () -> mvc.perform(post("/api" + viec.getKey()).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(than)).andReturn().getResponse().getStatus());
                assertThat(ma).as(viec.getKey() + " lần " + lan).containsOnlyOnce(201).allMatch(m -> m == 201 || m == 400 || m == 409);
            }
            assertThat(jdbc.queryForObject("select count(*) from can_ho where ma_can_ho = ?", Integer.class, "TR" + lan)).isEqualTo(1);
            assertThat(jdbc.queryForObject("select count(*) from khoan_thu where ma_khoan_thu = ?", Integer.class, "TR" + lan)).isEqualTo(1);
        }
    }

    /** Trang công nợ đọc danh sách rồi mới đọc phần quá hạn. Cho người khác nộp tiền đúng vào giữa hai lần đọc: các con số vẫn phải khớp nhau. */
    @Test
    void BUG017_congNoVaTongTienKhopNhauDuCoNguoiNopChenGiua() throws Exception {
        taoHo(3);
        long ky = gui(taoPhi("7000"), ThuPhiTest.thang(12, 2026), 201).get("kyThu").get("id").asLong();
        jdbc.update("update ky_thu set han_nop = ?", LocalDate.now().minusDays(1));
        var f = new NopTienForm();
        f.setKhoanPhaiThuId(gui("/ky-thu/" + ky, null, 200).get("dsPhaiThu").get(0).get("id").asLong());
        f.setMaPhien("phien-bug017");
        f.setSoTien("1000");
        var daChen = new AtomicInteger();
        PhienHeThong.chay("khoan_phai_thu:r", () -> MoCong.doc(dbGateway, KhoanPhaiThu.class, () -> doAnswer(goi -> {
            Object ds = mockingDetails(goi.getMock()).getMockCreationSettings().getDefaultAnswer().answer(goi);
            if (daChen.getAndIncrement() == 0) {
                GiaoDichNopTienTest.chayCungLuc(1, () -> gui("/nop-tien", f, 201));
            }
            return ds;
        }).when(phaiThu).conThieuDto(anyInt(), anyInt(), any(), any(), any())));

        var cn = gui("/cong-no?thang=12&nam=2026&size=200", null, 200);
        long tong = 0;
        for (JsonNode d : cn.get("ds")) tong += d.get("soConThieu").asLong();
        assertThat(daChen.get()).isEqualTo(1);
        assertThat(jdbc.queryForObject("select sum(so_da_thu) from khoan_phai_thu", Long.class)).isEqualTo(1000);
        assertThat(cn.get("tongConThieu").asLong()).isEqualTo(tong);
        assertThat(cn.get("tongQuaHan").asLong()).isEqualTo(tong);
    }

    @Test
    void thongBaoPhiDocDuocTongVuotTranTungKhoan() throws Exception {
        taoHo(1);
        jdbc.update("update can_ho set dien_tich=999999 where id=1");
        var thang = ThuPhiTest.thang(12, 2026);
        gui(taoPhi("600000000"), thang, 201);
        var phi = ThuPhiTest.khoanThu("PHI2", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "600000000");
        long id = gui("/khoan-thu", phi, 201).get("id").asLong();
        gui("/khoan-thu/" + id + "/ky", thang, 201);
        var tb = gui("/thong-bao-phi/ho/1?thang=12&nam=2026", null, 200);
        assertThat(tb.get("tongConThieu").asLong()).isEqualTo(1_199_998_800_000_000L);
        assertThat(tb.get("tongConThieuBangChu").asText()).isEqualTo(
                "Một triệu một trăm chín mươi chín nghìn chín trăm chín mươi tám tỷ tám trăm triệu đồng");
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

    private void taoCongNoNhieuLo() throws Exception {
        taoHo(201);
        var thang = ThuPhiTest.thang(12, 2026);
        gui(taoPhi("7000"), thang, 201);
        for (String ma : List.of("PHI2", "PHI3")) {
            var phi = ThuPhiTest.khoanThu(ma, LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "20000");
            long id = gui("/khoan-thu", phi, 201).get("id").asLong();
            gui("/khoan-thu/" + id + "/ky", thang, 201);
        }
    }

    @Test
    void deadlockLoThuHaiKhongPhatLaiCacDongExcelDaGhi() throws Exception {
        taoCongNoNhieuLo();
        var soLan = new AtomicInteger();
        // Repo chỉ nhận lời gọi trong phạm vi DbGateway, kể cả lời gọi để đặt giả lập.
        PhienHeThong.chay("khoan_phai_thu:r", () -> MoCong.doc(dbGateway, KhoanPhaiThu.class, () -> doAnswer(inv -> {
            if (soLan.incrementAndGet() == 2) {
                throw new CannotAcquireLockException("giả lập", new SQLException("deadlock", "40001", 1213));
            }
            return mockingDetails(inv.getMock()).getMockCreationSettings().getDefaultAnswer().answer(inv);
        }).when(phaiThu).loConThieu(anyInt(), anyInt(), any(), any(), any(), any(), any())));

        var loi = gui("/cong-no/xuat?thang=12&nam=2026", null, 409);
        assertThat(loi.get("thongBao").asText()).isNotBlank();
        assertThat(soLan.get()).isEqualTo(2);
        // Người dùng tải lại bằng yêu cầu mới, tệp phải đủ đúng 603 dòng dữ liệu.
        kiemTraTepCongNo();
    }

    @Test
    void xuatCongNoQuaNhieuLoKhongMatKhoanCungHo() throws Exception {
        taoCongNoNhieuLo();
        kiemTraTepCongNo();
    }

    private void kiemTraTepCongNo() throws Exception {
        var file = mvc.perform(get("/api/cong-no/xuat?thang=12&nam=2026").header("Authorization", bearer))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        var dong = DocExcel.doc(file);
        assertThat(dong).hasSize(605);
        for (int i = 0; i < 603; i++) {
            assertThat(dong.get(i + 1).getFirst()).isEqualTo("H%04d".formatted(i / 3 + 1));
        }
        assertThat(new java.math.BigDecimal(dong.getLast().get(9))).isEqualByComparingTo("120600000");
    }

    @Test
    void xuatDongGopNhieuLoCungThoiDiemKhongTrungKhongSot() throws Exception {
        taoHo(1);
        var kt = ThuPhiTest.khoanThu("QUY", LoaiKhoanThu.TU_NGUYEN, null, null);
        long id = gui("/khoan-thu", kt, 201).get("id").asLong();
        var dot = new DotDongGopForm();
        dot.setNgayBatDau(LocalDate.now().minusDays(1).toString());
        dot.setNgayKetThuc(LocalDate.now().plusDays(1).toString());
        dot.setTenDot("Quỹ thử nghiệm");
        long dotId = gui("/khoan-thu/" + id + "/dot", dot, 201).get("id").asLong();
        var ds = new ArrayList<Object[]>();
        for (int i = 1; i <= 401; i++) {
            ds.add(new Object[]{"xuat-" + i, dotId, "Người " + i,
                    LocalDate.now().minusDays(i == 401 ? 1 : 0).atStartOfDay(), i == 201 ? "DA_HUY" : "HOP_LE"});
        }
        jdbc.batchUpdate("""
                insert into dong_gop (ma_phien, dot_dong_gop_id, ho_id, so_tien, nguoi_thu, nguoi_dong, thoi_diem, trang_thai)
                values (?, ?, 1, 1000, 'admin', ?, ?, ?)
                """, ds);
        var res = mvc.perform(get("/api/dong-gop/dot/" + dotId + "/xuat").header("Authorization", bearer))
                .andExpect(status().isOk()).andReturn().getResponse();
        var dong = DocExcel.doc(res.getContentAsByteArray());
        assertThat(dong).hasSize(403);
        for (int i = 1; i <= 400; i++) assertThat(dong.get(i).get(5)).isEqualTo("Người " + (401 - i));
        assertThat(dong.get(401).get(5)).isEqualTo("Người 401");
        assertThat(new java.math.BigDecimal(dong.getLast().get(7))).isEqualByComparingTo("400000");
    }
}
