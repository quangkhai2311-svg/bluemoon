package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.LinkedHashMap;
import java.util.Map;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import vn.edu.hust.bluemoon.taikhoan.dto.CapLaiMatKhauRequest;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanCacheService;
import vn.edu.hust.bluemoon.taikhoan.service.TaiKhoanService;

/** Người được ủy quyền quản lý tài khoản (không có quyền xem vai trò) chỉ động được tới tài khoản không hơn quyền mình. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:uy-quyen;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
@WithMockUser(username = "uyquyen", authorities = {"perm:tai_khoan:r", "perm:tai_khoan:w", "perm:tai_khoan:e", "perm:can_ho:r"})
class UyQuyenTaiKhoanTest {

    @Autowired TaiKhoanService service;
    @Autowired TaiKhoanCacheService cache;
    @Autowired JdbcTemplate jdbc;
    Long id;

    @BeforeEach
    void taoTaiKhoanDich() {
        jdbc.update("insert into vai_tro (ma_vai_tro, ten_vai_tro, quyen_chuoi, mac_dinh) values ('DICH', 'Đích', 'can_ho:r', false)");
        jdbc.update("insert into tai_khoan (ten_dang_nhap, mat_khau, ho_ten, vai_tro, hoat_dong) values ('dich', 'x', 'Đích', 'DICH', true)");
        id = jdbc.queryForObject("select id from tai_khoan where ten_dang_nhap = 'dich'", Long.class);
        assertThat(cache.lay("dich").orElseThrow().quyenChuoi()).isEqualTo("can_ho:r"); // cache đang giữ quyền thấp
    }

    @AfterEach
    void donDep() {
        jdbc.update("delete from tai_khoan where ten_dang_nhap = 'dich'");
        jdbc.update("delete from vai_tro where ma_vai_tro = 'DICH'");
    }

    @Test
    void quyenNgangMinhThiLamDuocDuKhongXemDuocBangVaiTro() {
        service.khoa(id, "uyquyen");
        assertThat(jdbc.queryForObject("select hoat_dong from tai_khoan where id = ?", Boolean.class, id)).isFalse();
        service.moKhoa(id);
        assertThat(jdbc.queryForObject("select hoat_dong from tai_khoan where id = ?", Boolean.class, id)).isTrue();
    }

    /** Máy khác vừa nâng quyền vai trò mà lệnh xóa cache chưa tới máy này. */
    @Test
    @WithMockUser(username = "uyquyen", authorities = {"perm:tai_khoan:r", "perm:tai_khoan:w", "perm:tai_khoan:e", "perm:can_ho:r", "perm:vai_tro:r"})
    void vuaDuocNangQuyenThiKhongDongDuocDuCacheConCu() {
        jdbc.update("update vai_tro set quyen_chuoi = 'can_ho:rw' where ma_vai_tro = 'DICH'");
        assertThat(cache.lay("dich").orElseThrow().quyenChuoi()).as("cache vẫn cũ").isEqualTo("can_ho:r");
        String truoc = jdbc.queryForMap("select * from tai_khoan where id = ?", id).toString();
        Map<String, ThrowingCallable> viec = new LinkedHashMap<>();
        viec.put("khóa", () -> service.khoa(id, "uyquyen"));
        viec.put("mở khóa", () -> service.moKhoa(id));
        viec.put("cấp lại mật khẩu", () -> service.capLaiMatKhau(id, new CapLaiMatKhauRequest("mat-khau-moi-1"), "uyquyen"));
        viec.put("đổi vai trò", () -> service.doiMaVaiTro(id, "CHI_XEM", "uyquyen"));
        viec.forEach((ten, lam) -> assertThatThrownBy(lam).as(ten).isInstanceOf(AccessDeniedException.class).hasMessageContaining("cao hơn"));
        assertThat(jdbc.queryForMap("select * from tai_khoan where id = ?", id).toString()).isEqualTo(truoc);
    }
}
