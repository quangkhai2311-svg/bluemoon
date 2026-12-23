package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.validation.Valid;
import jakarta.validation.Validator;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.RegexPatternTypeFilter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.concurrent.DelegatingSecurityContextRunnable;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.dto.CanHoForm;
import vn.edu.hust.bluemoon.cudan.dto.HoForm;
import vn.edu.hust.bluemoon.cudan.service.CanHoService;
import vn.edu.hust.bluemoon.cudan.service.HoService;

/** Dữ liệu gửi lên được kiểm tra bằng annotation, trước khi vào thân hàm service. */
@SpringBootTest
@VoiQuyenQuanTri
class KiemTraNhapLieuTest {

    @Autowired CanHoService canHoService;
    @Autowired HoService hoService;
    @Autowired Validator validator;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager giaoDich;

    @AfterEach
    void don() {
        jdbc.update("delete from can_ho where ma_can_ho = 'KTNL'");
    }

    @Test
    void baoMoiLoiCungLucVaFormRongCungDuocBao() {
        assertThatThrownBy(() -> hoService.tao(new HoForm()))
                .asInstanceOf(InstanceOfAssertFactories.type(NghiepVuException.class))
                .satisfies(e -> assertThat(e.getLoi()).containsOnlyKeys("maHo", "canHoId", "nguoiDaiDien"));
        assertThatThrownBy(() -> hoService.tao(null))
                .asInstanceOf(InstanceOfAssertFactories.type(NghiepVuException.class))
                .satisfies(e -> assertThat(e.getLoi()).containsOnlyKeys("chung"));
    }

    @Test
    @WithMockUser(authorities = "perm:ho:r")
    void khongCoQuyenThiBiChanTruocKhiKiemTraForm() {
        assertThatThrownBy(() -> hoService.tao(new HoForm())).isInstanceOf(AccessDeniedException.class);
    }

    /** Người kia đã thêm nhưng chưa commit: annotation chưa thấy, UNIQUE mới là nơi chặn. */
    @Test
    void trungMaDoHaiNguoiCungThemVanBaoDungTruong() throws Exception {
        var f = new CanHoForm();
        f.setMaCanHo("KTNL");
        f.setTang(1);
        f.setDienTich(new BigDecimal(50));
        CompletableFuture<Void> nguoiSau = new TransactionTemplate(giaoDich).execute(t -> {
            jdbc.update("insert into can_ho (ma_can_ho, tang, dien_tich) values ('KTNL', 1, 50)");
            var viec = CompletableFuture.runAsync(new DelegatingSecurityContextRunnable(() -> canHoService.tao(f)));
            assertThatThrownBy(() -> viec.get(700, TimeUnit.MILLISECONDS)).as("đang chờ người trước")
                    .isInstanceOf(java.util.concurrent.TimeoutException.class);
            return viec;
        });
        assertThatThrownBy(() -> nguoiSau.get(20, TimeUnit.SECONDS)).cause()
                .asInstanceOf(InstanceOfAssertFactories.type(NghiepVuException.class))
                .satisfies(e -> assertThat(e.getLoi()).containsOnlyKeys("maCanHo"));
    }

    /** Quên @Valid thì mọi annotation trên form lặng lẽ không chạy. */
    @Test
    void formCoRangBuocThiThamSoPhaiGanValid() throws Exception {
        var quet = new ClassPathScanningCandidateComponentProvider(false);
        quet.addIncludeFilter(new RegexPatternTypeFilter(Pattern.compile(".*\\.service\\.[A-Z]\\w*Service")));
        List<String> thieu = new ArrayList<>();
        int soForm = 0;
        for (var bean : quet.findCandidateComponents("vn.edu.hust.bluemoon")) {
            for (Method m : Class.forName(bean.getBeanClassName()).getDeclaredMethods()) {
                if (!Modifier.isPublic(m.getModifiers()) || m.isSynthetic()) continue;
                for (Parameter p : m.getParameters()) {
                    if (!p.getType().getPackageName().endsWith(".dto") || !validator.getConstraintsForClass(p.getType()).isBeanConstrained()) continue;
                    soForm++;
                    if (!p.isAnnotationPresent(Valid.class)) thieu.add(m.toString());
                }
            }
        }
        assertThat(soForm).isGreaterThan(20);
        assertThat(thieu).as("thêm @Valid trước form").isEmpty();
    }
}
