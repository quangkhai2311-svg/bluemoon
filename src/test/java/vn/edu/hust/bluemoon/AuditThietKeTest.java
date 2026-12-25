package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canDua;
import static vn.edu.hust.bluemoon.cauhinh.db.CanDong.canSua;

import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.hibernate.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import vn.edu.hust.bluemoon.cauhinh.db.BangDaDoc;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.cauhinh.db.ThaoTacThu;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.chung.PhanTrang;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.entity.NhanKhau;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.NhanKhauCuaHo;
import vn.edu.hust.bluemoon.thuphi.entity.CachTinh;
import vn.edu.hust.bluemoon.thuphi.entity.LoaiKhoanThu;

/** Dùng riêng H2. Mỗi POST qua JWT có giao dịch riêng, kể cả khi gửi đồng thời. */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:audit-thiet-ke;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "bluemoon.redis.enabled=false"})
@AutoConfigureMockMvc
class AuditThietKeTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EntityManager em;
    @Autowired TransactionTemplate tx;
    @Autowired DbGateway db;
    @MockitoSpyBean JdbcTemplate jdbc;

    @BeforeEach
    void donDuLieuRieng() throws java.sql.SQLException {
        try (var conn = java.util.Objects.requireNonNull(jdbc.getDataSource()).getConnection()) {
            org.junit.jupiter.api.Assumptions.assumeTrue(
                    "jdbc:h2:mem:audit-thiet-ke".equals(conn.getMetaData().getURL()),
                    "Chỉ dùng bộ dữ liệu H2 cô lập của test này");
        }
        for (String bang : List.of("lan_nop", "khoan_phai_thu", "ky_thu", "khoan_thu", "nhan_khau", "ho", "can_ho"))
            jdbc.update("delete from " + bang);
    }

    void taoHo(int n) {
        jdbc.update("insert into can_ho(id,ma_can_ho,tang,dien_tich) select i,concat('A',i),1,80 from system_range(1,?) as seq(i)", n);
        jdbc.update("""
                insert into ho(id,ma_ho,can_ho_id,can_ho_dang_o_id,nguoi_dai_dien,ngay_lap)
                select id,concat('H',id),id,id,'An',current_date from can_ho""");
    }

    JsonNode gui(String token, String path, Object form, int code) throws Exception {
        var req = post("/api" + path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(form));
        if (token != null) req.header("Authorization", "Bearer " + token);
        return json.readTree(mvc.perform(req).andExpect(status().is(code)).andReturn().getResponse().getContentAsByteArray());
    }

    String dangNhap() throws Exception {
        return gui(null, "/auth/login", Map.of("tenDangNhap", "admin", "matKhau", "admin12345"), 200).get("token").asText();
    }

    void lapKy(String token) throws Exception {
        var f = ThuPhiTest.khoanThu("AUD", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_HO, "500000");
        long id = gui(token, "/khoan-thu", f, 201).get("id").asLong();
        gui(token, "/khoan-thu/" + id + "/ky", ThuPhiTest.thang(12, 2026), 201);
    }

    @ParameterizedTest
    @ValueSource(ints = {200, 600, 1200})
    void lapKyChiGiuMotLoTrongPersistenceContext(int soHo) throws Exception {
        taoHo(soHo);
        List<Integer> dangQuanLy = new ArrayList<>();
        doAnswer(inv -> {
            dangQuanLy.add(em.unwrap(Session.class).getStatistics().getEntityCount());
            return inv.callRealMethod();
        }).when(jdbc).batchUpdate(contains("insert into khoan_phai_thu"), org.mockito.ArgumentMatchers.<Object[]>anyList());
        lapKy(dangNhap());
        assertThat(jdbc.queryForObject("select count(*) from khoan_phai_thu", Integer.class)).isEqualTo(soHo);
        // Một hộ và một căn mỗi dòng, cộng dư 10 entity cho kỳ, khoản thu và dữ liệu cố định.
        System.out.println("AUDIT soHo=" + soHo + " entityTruocMoiLo=" + dangQuanLy);
        assertThat(dangQuanLy).isNotEmpty().allMatch(n -> n <= 2 * PhanTrang.KICH_THUOC_LO + 10);
    }

    @Test
    void lapLaiQuaNhieuLoChiBoSungKhoanThieuDienTich() throws Exception {
        taoHo(401);
        jdbc.update("update can_ho set dien_tich=0 where id > 1");
        String token = dangNhap();
        var f = ThuPhiTest.khoanThu("AUD", LoaiKhoanThu.BAT_BUOC, CachTinh.THEO_DIEN_TICH, "7000");
        long id = gui(token, "/khoan-thu", f, 201).get("id").asLong();
        var ky = gui(token, "/khoan-thu/" + id + "/ky", ThuPhiTest.thang(12, 2026), 201);
        assertThat(ky.get("chuaLapDuoc").asInt()).isEqualTo(400);
        String path = "/ky-thu/" + ky.get("kyThu").get("id").asLong() + "/lap-lai";
        jdbc.update("update can_ho set dien_tich=50");
        var lai = gui(token, path, Map.of(), 200);
        assertThat(lai.get("lapMoi").asInt()).isEqualTo(400);
        assertThat(lai.get("giuNguyen").asInt()).isOne();
        assertThat(gui(token, path, Map.of(), 200).get("lapMoi").asInt()).isZero();
        assertThat(jdbc.queryForObject("select count(*) from khoan_phai_thu", Integer.class)).isEqualTo(401);
        assertThat(jdbc.queryForObject("select so_phai_thu from khoan_phai_thu where ho_id=1", Long.class))
                .isEqualTo(560000L);
        assertThat(jdbc.queryForObject("""
                select count(*) from khoan_phai_thu where ho_id>1 and so_phai_thu=350000
                and phien_ban=1 and trang_thai='DA_LAP' and ly_do is null""", Integer.class)).isEqualTo(400);
    }

    @Test
    void haiYeuCauDongThoiCungMaChiCongTienMotLan() throws Exception {
        taoHo(1);
        String token = dangNhap();
        lapKy(token);
        long id = jdbc.queryForObject("select id from khoan_phai_thu", Long.class);
        var f = Map.of("maPhien", "audit-nop-01", "hoId", 1, "khoanPhaiThuId", id, "soTien", "100000");
        var ds = GiaoDichNopTienTest.chayCungLuc(2, () -> gui(token, "/nop-tien", f, 201));
        assertThat(ds).extracting(r -> r.get("ghiTrung").asBoolean()).containsExactlyInAnyOrder(false, true);
        long phieu = ds.getFirst().get("lanNop").get("id").asLong();
        assertThat(phieu).isPositive();
        assertThat(ds).extracting(r -> r.get("lanNop").get("id").asLong()).containsOnly(phieu);
        gui(token, "/nop-tien", Map.of("maPhien", "audit-nop-01", "hoId", 1, "khoanPhaiThuId", id, "soTien", "90000"), 409);
        assertThat(jdbc.queryForObject("select count(*) from lan_nop", Integer.class)).isOne();
        assertThat(jdbc.queryForObject("select so_da_thu from khoan_phai_thu", Long.class)).isEqualTo(100000L);
    }

    @Test
    @VoiQuyenQuanTri
    void doiChieuPhienBanCaKhiTimIdSauKhiGiuHo() {
        taoHo(1);
        jdbc.update("""
                insert into nhan_khau(ma_nhan_khau,ho_id,ho_ten,ngay_sinh,gioi_tinh,trang_thai,phien_ban)
                values ('NK1',1,'An','1990-12-12','NAM','DANG_O',2)""");
        var can = canSua(NhanKhau.class, NhanKhauCuaHo.dangO(1L));
        assertThatThrownBy(() -> ThaoTacThu.chay(() -> tx.executeWithoutResult(s ->
                db.lay(canDua(Ho.class, 1L), can.phienBan(1L))))).isInstanceOf(NghiepVuException.class);
        ThaoTacThu.chay(() -> tx.executeWithoutResult(s ->
                assertThat(db.lay(canDua(Ho.class, 1L), can.phienBan(2L)).het(NhanKhau.class)).hasSize(1)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ho", "`ho`", "public.ho", "`public` . `ho`", "\"ho\"", "/* join sai */ ho"})
    void phuThuocCachePhaiNhanRaCungMotBang(String ten) throws Exception {
        taoHo(1);
        var bang = new TreeSet<String>();
        int n = BangDaDoc.nghe(bang, () -> jdbc.queryForObject("select count(*) from " + ten, Integer.class));
        assertThat(n).isOne();
        assertThat(bang).containsExactly("ho");
    }
}
