package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.cauhinh.baomat.PhienHeThong;
import vn.edu.hust.bluemoon.cauhinh.db.CanDong;
import vn.edu.hust.bluemoon.cauhinh.db.DbGateway;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.ThucThe;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;
import vn.edu.hust.bluemoon.cudan.truyvan.HoiCuDan.SoCanHo;
import vn.edu.hust.bluemoon.taikhoan.truyvan.HoiTaiKhoan.SoTaiKhoan;

/** Không biết ai đang hỏi thì DbGateway phải từ chối, trên mọi bảng và mọi lối vào. */
@SpringBootTest
class ChuaDangNhapTest {

    @Autowired DbGateway db;
    @Autowired TransactionTemplate tx;
    @Autowired JdbcTemplate jdbc;
    @Autowired jakarta.persistence.EntityManagerFactory emf;

    @AfterEach
    void donDep() {
        SecurityContextHolder.clearContext();
    }

    /** Ba kiểu "không có ai": luồng mới chưa có phiên, khách chưa đăng nhập, và phiên chưa xác thực xong dù khai đủ quyền. */
    static Stream<Authentication> khongCoAi() {
        return Stream.of(null,
                new AnonymousAuthenticationToken("k", "anonymousUser", AuthorityUtils.createAuthorityList("perm:*:r", "perm:*:w", "perm:*:e")),
                UsernamePasswordAuthenticationToken.unauthenticated("admin", "x"));
    }

    @ParameterizedTest
    @MethodSource("khongCoAi")
    @SuppressWarnings("unchecked")
    void khongMoDuocBangNao(Authentication auth) {
        List<String> lot = new ArrayList<>();
        int soBang = 0;
        for (var e : emf.getMetamodel().getEntities()) {
            var loai = (Class<? extends ThucThe>) e.getJavaType();
            soBang++;
            String bang = BangEntity.tenBang(loai);
            thu(auth, lot, bang + " tim", () -> db.tim(loai, 1L));
            thu(auth, lot, bang + " canSua", () -> db.lay(CanDong.canSua(loai, 1L)));
            thu(auth, lot, bang + " canDua", () -> db.lay(CanDong.canDua(loai, 1L)));
        }
        thu(auth, lot, "hoi", () -> db.hoi(new SoCanHo()));
        thu(auth, lot, "them", () -> db.them(new CanHo("CDN1", 1, null, null)));
        assertThat(soBang).isGreaterThan(10);
        assertThat(lot).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from can_ho where ma_can_ho = 'CDN1'", Integer.class)).isZero();
    }

    private void thu(Authentication auth, List<String> lot, String ten, Supplier<?> viec) {
        SecurityContextHolder.clearContext();
        if (auth != null) SecurityContextHolder.getContext().setAuthentication(auth);
        try {
            tx.executeWithoutResult(t -> viec.get());
            lot.add(ten + ": cho qua");
        } catch (AccessDeniedException dung) {
            // bị chặn đúng cách
        } catch (RuntimeException e) {
            lot.add(ten + ": " + e);
        }
    }

    @Test
    void phienHeThongChiCoDungQuyenDaKhaiVaTraLaiNhuCu() {
        PhienHeThong.chay("tai_khoan:r", () -> {
            assertThat(db.hoi(new SoTaiKhoan())).isPositive();
            assertThatThrownBy(() -> db.hoi(new SoCanHo())).isInstanceOf(AccessDeniedException.class);
        });
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThatThrownBy(() -> PhienHeThong.chay("*:rwe", () -> { throw new IllegalArgumentException("hỏng"); }))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThatThrownBy(() -> db.hoi(new SoTaiKhoan())).isInstanceOf(AccessDeniedException.class);
    }

    /** Mọi yêu cầu HTTP đều có danh tính, ít nhất là khách, nên không yêu cầu nào mượn được phiên của máy chủ. */
    @Test
    void dangPhucVuNguoiKhacThiKhongMuonDuocPhienHeThong() {
        khongCoAi().filter(a -> a != null).forEach(a -> {
            SecurityContextHolder.getContext().setAuthentication(a);
            assertThatThrownBy(() -> PhienHeThong.chay("*:rwe", () -> db.hoi(new SoCanHo()))).isInstanceOf(AccessDeniedException.class);
            assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(a);
        });
    }
}
