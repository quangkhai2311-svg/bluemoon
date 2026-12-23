package vn.edu.hust.bluemoon.cauhinh.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.context.annotation.Import;
import org.springframework.core.type.filter.RegexPatternTypeFilter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.bluemoon.VoiQuyenQuanTri;
import vn.edu.hust.bluemoon.chung.KhongTimThayException;
import vn.edu.hust.bluemoon.chung.NghiepVuException;
import vn.edu.hust.bluemoon.cudan.entity.CanHo;

/** Khung chạy {@code @Luat}: thứ tự, gom lỗi, và không có đường nào ghi mà bỏ qua luật. */
@SpringBootTest
@VoiQuyenQuanTri
@Import(ChayLuatTest.DichVuThu.class)
class ChayLuatTest {

    record HaiLoi() {
        @Luat(truong = "a", loi = "a sai")
        boolean a() { return false; }

        @Luat(truong = "a", loi = "a sai kiểu khác")
        boolean aKhac() { return false; }

        @Luat(truong = "b")
        String b() { return "b sai"; }

        @Luat(loi = "đúng nên không báo")
        boolean dung() { return true; }
    }

    record CoChan() {
        @Luat(truong = "z", loi = "dừng ở đây", chan = true)
        boolean z() { return false; }

        @Luat(truong = "a")
        String a() { throw new AssertionError("không được xét tới"); }
    }

    record KhongCo() {
        @Luat(loi = "Không có", khongTimThay = true)
        boolean co() { return false; }
    }

    record ThieuCauBao() {
        @Luat
        boolean a() { return true; }
    }

    record KhongLuat() {}

    record LuonSai() {
        @Luat(loi = "luôn sai")
        boolean a() { return false; }
    }

    record TuGhi(DbGateway db) {
        @Luat(loi = "x")
        boolean a() {
            db.them(new CanHo("LUAT1", 1, null, null));
            return true;
        }
    }

    @Service
    @Transactional
    static class DichVuThu {
        private final DbGateway db;

        DichVuThu(DbGateway db) {
            this.db = db;
        }

        @TheoLuat(LuonSai.class)
        public void ghiTruocKhiLay() {
            db.them(new CanHo("LUAT2", 1, null, null));
        }

        @TheoLuat(LuonSai.class)
        public void layRoiGhi() {
            db.lay(CanDong.canSua(CanHo.class, List.of()));
            db.them(new CanHo("LUAT3", 1, null, null));
        }

        @TheoLuat(TuGhi.class)
        public void luatTuGhi() {
            db.lay(CanDong.canSua(CanHo.class, List.of()));
        }

        @TheoLuat(LuonSai.class)
        public void quenLay() {
        }
    }

    @Autowired ApplicationContext ctx;
    @Autowired DichVuThu dichVu;

    private static void xet(Record r) {
        ChayLuatAspect.xetHet(r, ChayLuatAspect.luatCua(r.getClass()));
    }

    @Test
    void gomMoiLoiMoiTruongGiuLoiVietTruoc() {
        assertThatThrownBy(() -> xet(new HaiLoi())).isInstanceOfSatisfying(NghiepVuException.class,
                e -> assertThat(e.getLoi()).isEqualTo(Map.of("a", "a sai", "b", "b sai")));
    }

    @Test
    void luatChanThiDungLai() {
        assertThatThrownBy(() -> xet(new CoChan())).isInstanceOfSatisfying(NghiepVuException.class,
                e -> assertThat(e.getLoi()).isEqualTo(Map.of("z", "dừng ở đây")));
        assertThatThrownBy(() -> xet(new KhongCo())).isInstanceOf(KhongTimThayException.class).hasMessage("Không có");
    }

    @Test
    void vietSaiThiKhongKhoiDongDuoc() {
        assertThatThrownBy(() -> ChayLuatAspect.luatCua(ThieuCauBao.class)).hasMessageContaining("phải trả boolean kèm loi");
        assertThatThrownBy(() -> ChayLuatAspect.luatCua(KhongLuat.class)).hasMessageContaining("không có hàm @Luat nào");
    }

    @Test
    void khongGhiDuocKhiLuatChuaDung() {
        assertThatThrownBy(() -> thaoTac(dichVu::ghiTruocKhiLay)).isInstanceOf(IllegalStateException.class).hasMessageContaining("Phải gọi db.lay");
        assertThatThrownBy(() -> thaoTac(dichVu::layRoiGhi)).isInstanceOf(NghiepVuException.class).hasMessage("luôn sai");
        assertThatThrownBy(() -> thaoTac(dichVu::luatTuGhi)).isInstanceOf(IllegalStateException.class).hasMessageContaining("Phải gọi db.lay");
        assertThatThrownBy(() -> thaoTac(dichVu::quenLay)).isInstanceOf(IllegalStateException.class).hasMessageContaining("không gọi db.lay");
    }

    /** Lớp test không nằm trong gói service nên tự mở phạm vi mà ThuLaiKhiDeadlockAspect vẫn mở cho mỗi thao tác. */
    private static void thaoTac(Runnable viec) {
        try (var phamVi = ThuTuKhoa.batDau()) {
            viec.run();
        }
    }

    /** Viết luật mà quên gắn vào hàm service thì luật không bao giờ chạy. */
    @Test
    void luatNaoCungDuocGan() throws Exception {
        var daGan = new ArrayList<Class<?>>();
        for (String ten : ctx.getBeanDefinitionNames()) {
            Class<?> loai = AopUtils.getTargetClass(ctx.getBean(ten));
            for (var m : loai.getDeclaredMethods()) {
                TheoLuat t = m.getAnnotation(TheoLuat.class);
                if (t != null) daGan.add(t.value());
            }
        }
        var quet = new ClassPathScanningCandidateComponentProvider(false);
        quet.addIncludeFilter(new RegexPatternTypeFilter(Pattern.compile(".*\\.service\\.Luat\\w+\\$\\w+")));
        var thieu = new ArrayList<Class<?>>();
        for (var b : quet.findCandidateComponents("vn.edu.hust.bluemoon")) {
            Class<?> c = Class.forName(b.getBeanClassName());
            if (c.isRecord() && !daGan.contains(c)) thieu.add(c);
        }
        assertThat(daGan).hasSizeGreaterThan(20);
        assertThat(thieu).isEmpty();
    }
}
