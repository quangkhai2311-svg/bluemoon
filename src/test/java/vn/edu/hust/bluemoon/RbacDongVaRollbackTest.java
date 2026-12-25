package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;
import vn.edu.hust.bluemoon.cauhinh.baomat.QuyenChuoi;
import vn.edu.hust.bluemoon.cauhinh.db.MoCong;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.entity.Ho;
import vn.edu.hust.bluemoon.cudan.repo.CanHoRepository;
import vn.edu.hust.bluemoon.cudan.repo.HoRepository;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.MaCanHoDaCo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.SoCanHo;
import vn.edu.hust.bluemoon.taikhoan.service.NhatKyKiemToanService;
import vn.edu.hust.bluemoon.thuphi.entity.KhoanPhaiThu;
import vn.edu.hust.bluemoon.thuphi.repo.KhoanPhaiThuBatchRepository;

/**
 * Kiểm thử RBAC động theo chuỗi <bang>:<r|w|e> và lớp chặn thời gian chạy (Runtime DB Guard) tự động ROLLBACK.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RbacDongVaRollbackTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired CacheManager cacheManager;
    @Autowired TransactionTemplate txTemplate;
    @Autowired CanHoRepository canHoRepo;
    @Autowired HoRepository hoRepo;
    @Autowired vn.edu.hust.bluemoon.cauhinh.db.DbGateway dbGateway;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void xoaCache() {
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
    }

    @AfterEach
    void donDep() {
        SecurityContextHolder.clearContext();
        jdbc.update("delete from ho");
        jdbc.update("delete from can_ho");
        jdbc.update("delete from tai_khoan where ten_dang_nhap <> 'admin'");
        jdbc.update("delete from vai_tro where mac_dinh = false");
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
    }

    /** Nhìn thẳng vào bảng, không qua DbGateway: lúc này không còn ai đăng nhập. */
    private int soDong(String bang) {
        return jdbc.queryForObject("select count(*) from " + bang, Integer.class);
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
    void taoVaiTroMoiVaThuHoiQuyenDongKhongCanSuaCode() throws Exception {
        String adminToken = login("admin", "admin12345");

        // 1. Admin tạo vai trò động mới: chỉ được đọc+ghi can_ho và chỉ đọc ho
        MvcResult roleRes = mvc.perform(post("/api/vai-tro")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maVaiTro\":\"QL_CAN_HO\",\"tenVaiTro\":\"Quản lý căn hộ\",\"quyenChuoi\":\"can_ho:rw,ho:r\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quyenChuoi").value("can_ho:rw,ho:r"))
                .andReturn();
        long roleId = mapper.readTree(roleRes.getResponse().getContentAsString()).get("id").asLong();

        // 2. Tạo tài khoản gán vai trò mới QL_CAN_HO và đăng nhập
        mvc.perform(post("/api/tai-khoan")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"qlch\",\"hoTen\":\"Cán bộ căn hộ\",\"matKhau\":\"matkhau123\",\"vaiTro\":\"QL_CAN_HO\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenVaiTro").value("Quản lý căn hộ"));
        String qlToken = login("qlch", "matkhau123");

        // 3. Được POST /api/can-ho (201) và GET /api/ho (200), nhưng bị chặn 403 khi POST /api/ho
        mvc.perform(post("/api/can-ho").header("Authorization", "Bearer " + qlToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maCanHo\":\"R101\",\"dienTich\":60}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/ho").header("Authorization", "Bearer " + qlToken))
                .andExpect(status().isOk());
        mvc.perform(post("/api/ho").header("Authorization", "Bearer " + qlToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maHo\":\"HR01\",\"canHoId\":1,\"nguoiDaiDien\":\"Test\"}"))
                .andExpect(status().isForbidden());

        // 4. Admin thu hồi quyền ghi can_ho trên vai trò QL_CAN_HO -> token cũ bị chặn 403 ngay lập tức
        mvc.perform(put("/api/vai-tro/{id}", roleId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenVaiTro\":\"Chỉ xem căn hộ\",\"quyenChuoi\":\"can_ho:r\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/can-ho").header("Authorization", "Bearer " + qlToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maCanHo\":\"R102\",\"dienTich\":65}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/ca-nhan").header("Authorization", "Bearer " + qlToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tenVaiTro").value("Chỉ xem căn hộ"));
        mvc.perform(put("/api/ca-nhan/thong-tin").header("Authorization", "Bearer " + qlToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"hoTen\":\"Tên mới\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tenVaiTro").value("Chỉ xem căn hộ"))
                .andExpect(jsonPath("$.hoTen").value("Tên mới"));
    }

    @Test
    void chanLucHamDangChayVaTuDongRollbackToanBoTransaction() {
        // Người dùng chỉ có quyền can_ho:rw, ho:r (KHÔNG có ho:w)
        var authorities = QuyenChuoi.moRongAuthorities("can_ho:rw,ho:r").stream()
                .map(SimpleGrantedAuthority::new).toList();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("qlch", null, authorities));

        // Gọi lách thẳng Repository (không qua DbGateway) -> bị BaoVeTruyCapDbAspect chặn ngay lập tức!
        assertThatThrownBy(() -> txTemplate.executeWithoutResult(status ->
                canHoRepo.saveAndFlush(new CanHo("BYPASS1", 1, new BigDecimal("70"), "Đi lách"))))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(dbGateway.hoi(new MaCanHoDaCo("BYPASS1"))).isFalse();

        // Trong 1 transaction thật qua DbGateway: Bước 1 ghi can_ho (HỢP LỆ), Bước 2 ghi ho (VI PHẠM -> bị chặn & rollback!)
        assertThatThrownBy(() -> txTemplate.executeWithoutResult(status -> {
            CanHo c = MoCong.ghi(dbGateway, CanHo.class,
                    () -> canHoRepo.saveAndFlush(new CanHo("RB001", 1, new BigDecimal("70"), "Sẽ bị rollback")));
            MoCong.ghi(dbGateway, Ho.class,
                    () -> hoRepo.saveAndFlush(new Ho("HRB01", c, "Người vi phạm", null, LocalDate.now())));
        })).isInstanceOf(AccessDeniedException.class);

        // Kiểm tra ngoài transaction: Bước 1 (can_ho RB001) đã bị ROLLBACK sạch, không có dòng nào trong DB!
        SecurityContextHolder.clearContext();
        vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen.donDepLuong();
        assertThat(soDong("can_ho where ma_can_ho = 'RB001'")).isZero();
        assertThat(soDong("ho")).isZero();
    }

    @Test
    void phienJwtHetHanGiuaChungThiChanVaTuDongRollback() {
        var authorities = QuyenChuoi.moRongAuthorities("*:rwe").stream()
                .map(SimpleGrantedAuthority::new).toList();
        var auth = new UsernamePasswordAuthenticationToken("admin", null, authorities);
        // Giả lập JWT vừa hết hạn 1 giây trước
        auth.setDetails(new vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen.ThongTinPhienJwt(
                java.time.Instant.now().getEpochSecond() - 1));
        SecurityContextHolder.getContext().setAuthentication(auth);

        assertThatThrownBy(() -> txTemplate.executeWithoutResult(status ->
                MoCong.ghi(dbGateway, CanHo.class,
                        () -> canHoRepo.saveAndFlush(new CanHo("EXP01", 1, new BigDecimal("70"), "Phiên hết hạn")))))
                .isInstanceOf(AccessDeniedException.class);

        SecurityContextHolder.clearContext();
        vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen.donDepLuong();
        assertThat(soDong("can_ho where ma_can_ho = 'EXP01'")).isZero();
    }

    @Test
    void quanTriToiCaoLuonGiuToanQuyenVaKhongTheBiTuoc() throws Exception {
        String adminToken = login("admin", "admin12345");
        Long quanTriId = jdbc.queryForObject(
                "select id from vai_tro where ma_vai_tro = 'QUAN_TRI'", Long.class);

        // Thử tước quyền QUAN_TRI xuống chỉ còn can_ho:r -> bị chặn 400
        mvc.perform(put("/api/vai-tro/" + quanTriId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tenHienThi":"Quản trị","quyenChuoi":"can_ho:r"}
                                """))
                .andExpect(status().isBadRequest());

        // Kiểm tra QUAN_TRI vẫn giữ nguyên *:rwe và admin luôn có đủ perm:*:r/w/e
        String quyenChuoi = jdbc.queryForObject(
                "select quyen_chuoi from vai_tro where id = ?", String.class, quanTriId);
        assertThat(quyenChuoi).isEqualTo("*:rwe");
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nguoiDung.quyen", org.hamcrest.Matchers.containsInAnyOrder(
                        "perm:*:r", "perm:*:w", "perm:*:e")));
    }

    @Test
    void dbGatewayChanGhiTraiQuyenVaTuDongRollback() {
        var authorities = QuyenChuoi.moRongAuthorities("can_ho:rw,ho:r").stream()
                .map(SimpleGrantedAuthority::new).toList();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("gw_user", null, authorities));

        assertThatThrownBy(() -> txTemplate.executeWithoutResult(status -> {
            CanHo c = MoCong.ghi(dbGateway, CanHo.class,
                    () -> canHoRepo.saveAndFlush(new CanHo("GW001", 2, new BigDecimal("80"), "Qua DbGateway")));
            MoCong.ghi(dbGateway, Ho.class,
                    () -> hoRepo.saveAndFlush(new Ho("HGW01", c, "Bị chặn bởi DbGateway", null, LocalDate.now())));
        })).isInstanceOf(AccessDeniedException.class);

        SecurityContextHolder.clearContext();
        vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen.donDepLuong();
        assertThat(soDong("can_ho where ma_can_ho = 'GW001'")).isZero();
        assertThat(soDong("ho")).isZero();
    }

    @Test
    void lenhSaveDatNhamTrongDbDocVanBiChanVaRollback() {
        // Người dùng chỉ có quyền can_ho:r (KHÔNG có can_ho:w)
        var authorities = QuyenChuoi.moRongAuthorities("can_ho:r").stream()
                .map(SimpleGrantedAuthority::new).toList();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("chi_doc", null, authorities));

        // Cố tình đặt save() bên trong db.doc(CAN_HO, ...) -> bị BaoVeTruyCapDbAspect chặn ngay lập tức!
        assertThatThrownBy(() -> txTemplate.executeWithoutResult(status ->
                MoCong.doc(dbGateway, CanHo.class,
                        () -> canHoRepo.saveAndFlush(new CanHo("DOC_SAVE", 1, new BigDecimal("60"), "Ghi lén trong doc")))))
                .isInstanceOf(AccessDeniedException.class);

        SecurityContextHolder.clearContext();
        vn.edu.hust.bluemoon.cauhinh.baomat.BoKiemTraQuyen.donDepLuong();
        assertThat(soDong("can_ho where ma_can_ho = 'DOC_SAVE'")).isZero();
    }

    @Autowired KhoanPhaiThuBatchRepository batch;
    @Autowired NhatKyKiemToanService nhatKy;

    @Test
    @VoiQuyenQuanTri
    void jdbcBatBuocDungBangVaQuyenGhi() {
        assertThatThrownBy(() -> batch.ghiLo(List.of())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> MoCong.doc(dbGateway, KhoanPhaiThu.class, () -> {
            batch.ghiLo(List.of());
            return true;
        })).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> MoCong.ghi(dbGateway, Ho.class, () -> batch.ghiLo(List.of())))
                .isInstanceOf(AccessDeniedException.class);
        txTemplate.executeWithoutResult(tx -> MoCong.ghi(dbGateway, KhoanPhaiThu.class, () -> batch.ghiLo(List.of())));
    }

    @Test
    @WithMockUser(username = "thuquy", authorities = {"perm:lan_nop:w"})
    void nhatKyChiThemTrongGiaoDichVaRollbackCungNghiepVu() {
        String dem = "select count(*) from nhat_ky_kiem_toan where doi_tuong='ROLLBACK_TEST' and nguoi_thuc_hien='thuquy'";
        txTemplate.executeWithoutResult(tx -> {
            nhatKy.ghi("HUY_LAN_NOP", "ROLLBACK_TEST", "Ghi thử");
            assertThat(jdbc.queryForObject(dem, Long.class)).isOne();
            tx.setRollbackOnly();
        });
        assertThat(jdbc.queryForObject(dem, Long.class)).isZero();
        assertThatThrownBy(() -> nhatKy.dsDto(org.springframework.data.domain.Pageable.unpaged()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void haiQuanTriCungSuaMotVaiTroThiNguoiSauPhaiTaiLai() throws Exception {
        String token = "Bearer " + login("admin", "admin12345");
        var tao = mvc.perform(post("/api/vai-tro").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maVaiTro\":\"VT_PB\",\"tenVaiTro\":\"Gốc\",\"quyenChuoi\":\"ho:r\"}"))
                .andExpect(status().isCreated()).andReturn();
        var vt = mapper.readTree(tao.getResponse().getContentAsString());
        String sua = "{\"tenVaiTro\":\"%s\",\"quyenChuoi\":\"%s\",\"phienBan\":%d}";
        long cu = vt.get("phienBan").asLong();
        mvc.perform(put("/api/vai-tro/{id}", vt.get("id").asLong()).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(sua.formatted("Người một", "ho:rw", cu)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.phienBan").value(cu + 1));
        mvc.perform(put("/api/vai-tro/{id}", vt.get("id").asLong()).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(sua.formatted("Người hai", "ho:r", cu)))
                .andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("select quyen_chuoi from vai_tro where ma_vai_tro = 'VT_PB'", String.class))
                .isEqualTo("ho:rw");
    }

    @Test
    void kiemTraDoDaiQuyenSauChuanHoa() throws Exception {
        String token = "Bearer " + login("admin", "admin12345");
        String hopLe = "a".repeat(998) + ":r";
        String quaDai = "a".repeat(997) + ":*";
        String body = "{\"maVaiTro\":\"VT_MAX\",\"tenVaiTro\":\"Vai trò\",\"quyenChuoi\":\"%s\"}";
        mvc.perform(post("/api/vai-tro").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body.formatted(quaDai)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.loi.quyenChuoi").isNotEmpty());
        var res = mvc.perform(post("/api/vai-tro").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body.formatted(hopLe)))
                .andExpect(status().isCreated()).andReturn();
        long id = mapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(put("/api/vai-tro/{id}", id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body.formatted(quaDai)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.loi.quyenChuoi").isNotEmpty());
    }

    @Test
    void khongCoPhienVanPhaiQuaCongVaKhongTuMoDocHeThong() {
        SecurityContextHolder.clearContext();
        assertThatThrownBy(() -> canHoRepo.count()).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> dbGateway.hoiHeThong(new SoCanHo()))
                .isInstanceOf(AccessDeniedException.class);
    }
}
