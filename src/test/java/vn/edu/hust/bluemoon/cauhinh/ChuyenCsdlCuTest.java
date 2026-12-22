package vn.edu.hust.bluemoon.cauhinh;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import vn.edu.hust.bluemoon.cauhinh.db.ChuyenCsdlCu;

/** Nâng cấp CSDL do Hibernate tự tạo ở bản đầu, trước khi có Flyway. */
class ChuyenCsdlCuTest {

    @TempDir Path thuMuc;
    private DriverManagerDataSource ds;
    private JdbcTemplate jdbc;

    @BeforeEach
    void taoCsdlCu() {
        ds = nguon("cu");
        jdbc = new JdbcTemplate(ds);
        new ResourceDatabasePopulator(false, false, "UTF-8", new ClassPathResource("csdl-truoc-flyway.sql")).execute(ds);
    }

    private DriverManagerDataSource nguon(String ten) {
        return new DriverManagerDataSource("jdbc:h2:file:" + thuMuc.resolve(ten)
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE", "sa", "");
    }

    private static Flyway flyway(DriverManagerDataSource ds) {
        return Flyway.configure().dataSource(ds).load();
    }

    private void nangCap() {
        new ChuyenCsdlCu().migrate(flyway(ds));
    }

    private void kiemTraDuLieu() {
        assertThat(jdbc.queryForObject("select h.nguoi_dai_dien from ho h join nhan_khau n on n.id = h.chu_ho_id where h.id = 3 and h.can_ho_dang_o_id = 1",
                String.class)).as("giữ nguyên ID và V10 gắn được chủ hộ").isEqualTo("Nguyễn Văn An");
        assertThat(jdbc.queryForObject("select so_da_thu from khoan_phai_thu where id = 9", BigDecimal.class)).isEqualByComparingTo("200000");
        assertThat(jdbc.queryForObject("select count(*) from lan_nop where id = 11 and ma_phien = 'phien-cu-1'", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select mat_khau from tai_khoan where vai_tro = 'QUAN_TRI'", String.class)).isEqualTo("da-bam");
        assertThat(jdbc.queryForObject("select count(*) from information_schema.tables where table_name like 'cu!_%' escape '!'", Integer.class)).isZero();
        assertThat(flyway(ds).info().pending()).isEmpty();
        flyway(ds).validate();
    }

    @Test
    void chuyenDuDuLieuRoiThemDongMoiDuoc() {
        nangCap();
        kiemTraDuLieu();
        jdbc.update("insert into can_ho (ma_can_ho, dien_tich) values ('A103', 50)");
        assertThat(jdbc.queryForObject("select id from can_ho where ma_can_ho = 'A103'", Long.class))
                .as("số tự tăng phải nối tiếp ID cũ").isGreaterThan(5);
        assertThat(thuMuc.toFile().listFiles((d, ten) -> ten.contains("-truoc-nang-cap-") && ten.endsWith(".zip")))
                .as("tự sao lưu một lần trước khi đổi").hasSize(1).allMatch(f -> f.length() > 0);
        nangCap();
        assertThat(thuMuc.toFile().listFiles((d, ten) -> ten.endsWith(".zip"))).as("chạy lại không chuyển nữa").hasSize(1);
    }

    @Test
    void csdlTungBiBaselineNhamRoiHongOV4VanChuyenDuoc() {
        assertThatThrownBy(() -> Flyway.configure().dataSource(ds).baselineOnMigrate(true).baselineVersion("1").load().migrate())
                .hasMessageContaining("dong_gop");
        nangCap();
        kiemTraDuLieu();
    }

    @Test
    void haiHoChungCanThiDungTruocKhiDoiGi() {
        jdbc.update("insert into ho (ma_ho, can_ho_id, nguoi_dai_dien, ngay_lap) values ('H002', 1, 'Trần Bình', current_date)");
        assertThatThrownBy(this::nangCap).hasMessageContaining("A101").hasMessageContaining("chưa bị thay đổi");
        assertThat(jdbc.queryForObject("select count(*) from ho", Integer.class)).isEqualTo(2);
        assertThat(thuMuc.toFile().listFiles((File d, String ten) -> ten.endsWith(".zip"))).isEmpty();
    }

    @Test
    void lanTruocDoDangThiDungChuKhongGhiDe() {
        jdbc.execute("create table cu_can_ho (id bigint)");
        assertThatThrownBy(this::nangCap).hasMessageContaining("bị dở");
        assertThat(jdbc.queryForObject("select count(*) from ho", Integer.class)).isEqualTo(1);
    }

    @Test
    void csdlMoiVaCsdlDaDungFlywayKhongBiDung() {
        var moi = nguon("moi");
        new ChuyenCsdlCu().migrate(flyway(moi));
        var j = new JdbcTemplate(moi);
        j.update("insert into can_ho (ma_can_ho, dien_tich) values ('B1', 50)");
        new ChuyenCsdlCu().migrate(flyway(moi));
        assertThat(j.queryForObject("select count(*) from can_ho", Integer.class)).isEqualTo(1);
        assertThat(thuMuc.toFile().listFiles((d, ten) -> ten.endsWith(".zip"))).isEmpty();
    }
}
