package vn.edu.hust.bluemoon.cauhinh;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import vn.edu.hust.bluemoon.cauhinh.db.ChuyenCsdlCu;

/**
 * Dựng CSDL ở một phiên bản cũ bất kỳ, đổ dữ liệu ngẫu nhiên (có khi xấu) vào, rồi nâng lên bản mới nhất. Phải được một trong hai:
 * lên trọn vẹn không mất dòng nào; hoặc dừng trước khi đổi gì, nói rõ sửa ở đâu, và sửa xong chạy lại thì lên được.
 * Test tự nhận các bản nâng cấp thêm sau này. Chạy lại đúng một ca: -Dnangcap.hat=...
 */
class NangCapCsdlTest {

    @TempDir Path thuMuc;
    private DriverManagerDataSource ds;
    private JdbcTemplate jdbc;
    private Random r;

    /** MySQL chỉ chạy khi bộ test được trỏ vào một MySQL. */
    private void csdlMoi(String loai, int thu) {
        if (loai.equals("h2")) {
            ds = new DriverManagerDataSource("jdbc:h2:file:" + thuMuc.resolve("nc" + thu) + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=5", "sa", "");
        } else {
            String url = System.getProperty("spring.datasource.url", "");
            assumeTrue(url.contains("mysql"));
            String ten = System.getProperty("spring.datasource.username"), mk = System.getProperty("spring.datasource.password", "");
            // Tự tạo CSDL riêng, không trông vào createDatabaseIfNotExist trong địa chỉ.
            var chinh = new JdbcTemplate(new DriverManagerDataSource(url, ten, mk));
            String rieng = chinh.queryForObject("select database()", String.class) + "_nangcap";
            chinh.execute("drop database if exists " + rieng);
            chinh.execute("create database " + rieng);
            ds = new DriverManagerDataSource(url.replaceFirst("(//[^/]+/)\\w+", "$1" + rieng), ten, mk);
        }
        jdbc = new JdbcTemplate(ds);
    }

    private Flyway flyway(String den) {
        return Flyway.configure().dataSource(ds).target(den).load();
    }

    private void nangCap() {
        new ChuyenCsdlCu().migrate(flyway("latest"));
    }

    private void doDuLieu() {
        int n = 2 + r.nextInt(5);
        boolean canDangO = jdbc.queryForObject("select count(*) from information_schema.columns where table_name = 'ho' and column_name = 'can_ho_dang_o_id' and table_schema = "
                + (laH2() ? "current_schema" : "database()"), Integer.class) > 0;
        for (int i = 1; i <= n; i++) {
            jdbc.update("insert into can_ho (id, ma_can_ho, dien_tich) values (?, ?, 50)", i, "C" + i);
            jdbc.update("insert into ho (id, ma_ho, can_ho_id, nguoi_dai_dien, ngay_lap" + (canDangO ? ", can_ho_dang_o_id" : "")
                    + ") values (?, ?, ?, ?, '2026-01-01'" + (canDangO ? ", " + i : "") + ")", i, "H" + i, i, "Người " + i);
            for (int j = 0; j < 2; j++) {
                String cccd = switch (r.nextInt(8)) { case 0 -> ""; case 1 -> "  "; case 2, 4 -> "00109" + r.nextInt(3); case 3 -> "0020" + i + j; default -> null; };
                String sql = "insert into nhan_khau (ma_nhan_khau, ho_ten, ngay_sinh, ho_id, trang_thai, so_cccd, quan_he_chu_ho) values (?, ?, '1990-01-01', ?, 'DANG_O', ?, ?)";
                String quanHe = r.nextBoolean() ? "Chủ hộ" : null;
                try {
                    jdbc.update(sql, "N" + i + j, "Người " + i, i, cccd, quanHe);
                } catch (DuplicateKeyException e) { // bản đã có ràng buộc CCCD thì dữ liệu trùng không vào được
                    jdbc.update(sql, "N" + i + j, "Người " + i, i, null, quanHe);
                }
            }
        }
        jdbc.update("insert into khoan_thu (id, ma_khoan_thu, ten_khoan_thu, loai, cach_tinh, don_gia, nguoi_tao, thoi_diem_tao) values (1, 'K1', 'Phí', 'BAT_BUOC', 'THEO_HO', 1000, 'a', '2026-01-01 00:00:00')");
        jdbc.update("insert into ky_thu (id, khoan_thu_id, nam, thang, don_gia, cach_tinh, nguoi_lap, thoi_diem_lap) values (1, 1, 2026, 1, 1000, 'THEO_HO', 'a', '2026-01-01 00:00:00')");
        for (int i = 1; i <= n; i++) {
            boolean lapDuoc = r.nextInt(4) > 0;
            // Bản cũ chưa có lớp chặn ở CSDL nên số đã thu có thể sai; từ V8 trở đi thì không chèn được dòng sai.
            Long thu = r.nextInt(12) == 0 ? lapDuoc ? 1500L : 1L : lapDuoc ? (long) r.nextInt(1001) : 0L;
            try {
                jdbc.update("insert into khoan_phai_thu (id, ky_thu_id, ho_id, so_phai_thu, so_da_thu, trang_thai) values (?, 1, ?, ?, ?, ?)",
                        i, i, lapDuoc ? 1000 : null, thu, lapDuoc ? "DA_LAP" : "CHUA_LAP_DUOC");
            } catch (DataAccessException e) {
                assertThat(thu).as("chỉ dòng sai mới bị CSDL chặn").isIn(1500L, 1L);
            }
        }
        jdbc.update("insert into tai_khoan (ten_dang_nhap, mat_khau, ho_ten, vai_tro) values ('admin', 'x', 'Quản trị', 'QUAN_TRI')");
    }

    private List<String> cacBang() {
        return jdbc.queryForList("select table_name from information_schema.tables where table_schema = " + (laH2() ? "current_schema" : "database()")
                + " and table_type like '%TABLE' order by table_name", String.class);
    }

    private boolean laH2() { return ds.getUrl().startsWith("jdbc:h2"); }

    private Map<String, List<Map<String, Object>>> chup() {
        Map<String, List<Map<String, Object>>> m = new TreeMap<>();
        for (String b : cacBang()) m.put(b, jdbc.queryForList("select * from " + b + " order by 1").stream().map(d -> (Map<String, Object>) new TreeMap<>(d)).toList());
        return m;
    }

    /** Mọi ô của bản cũ còn nguyên ở bản mới. Riêng CCCD để trống thì V12 đổi thành null để lập được khóa duy nhất. */
    private void khongMatGi(int tu, Map<String, List<Map<String, Object>>> cu, Map<String, List<Map<String, Object>>> moi) {
        cu.forEach((b, dong) -> {
            if (b.startsWith("flyway")) return;
            var sau = moi.get(b);
            assertThat(sau).as(b).isNotNull().hasSize(dong.size());
            for (int i = 0; i < dong.size(); i++) {
                int vt = i;
                dong.get(i).forEach((cot, v) -> {
                    Object kyVong = tu < 12 && cot.equals("so_cccd") && v != null && v.toString().isBlank() ? null : v;
                    assertThat(sau.get(vt).get(cot)).as(b + "." + cot).isEqualTo(kyVong);
                });
            }
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"h2", "mysql"})
    void lenTronVenHoacDungTruocKhiDoiGi(String loai) {
        long hat = Long.getLong("nangcap.hat", System.nanoTime());
        int soCa = Integer.getInteger("nangcap.ca", 12), dung = 0, len = 0;
        for (int ca = 0; ca < soCa; ca++) {
            r = new Random(hat + ca);
            csdlMoi(loai, ca);
            int banMoiNhat = Integer.parseInt(flyway("latest").info().all()[flyway("latest").info().all().length - 1].getVersion().toString());
            int tu = 1 + r.nextInt(banMoiNhat);
            flyway(String.valueOf(tu)).migrate();
            doDuLieu();
            String ten = "hạt " + (hat + ca) + " từ V" + tu;
            var truoc = chup();
            Throwable e = catchThrowable(this::nangCap);
            if (e != null) {
                dung++;
                assertThat(e).as(ten).isInstanceOf(IllegalStateException.class).hasMessageContaining("Dữ liệu chưa bị thay đổi");
                assertThat(chup()).as(ten + ": từ chối thì không được đụng gì").isEqualTo(truoc);
                // Người quản lý sửa dữ liệu theo lời báo rồi khởi động lại.
                jdbc.update("update khoan_phai_thu set so_da_thu = coalesce(so_phai_thu, 0) where so_da_thu > coalesce(so_phai_thu, 0)");
                jdbc.update("update nhan_khau set so_cccd = null where so_cccd like '00109%'");
                truoc = chup();
                nangCap();
            } else {
                len++;
            }
            assertThat(flyway("latest").info().pending()).as(ten).isEmpty();
            khongMatGi(tu, truoc, chup());
        }
        System.out.println("NANGCAP loai=" + loai + " len=" + len + " dung=" + dung);
    }

    @ParameterizedTest
    @ValueSource(strings = {"h2", "mysql"})
    void matBangLichSuThiKhongTuongLaBanCu(String loai) {
        for (int tu = 5; tu < 15; tu += 3) {
            r = new Random(tu);
            csdlMoi(loai, 200 + tu);
            flyway(String.valueOf(tu)).migrate();
            doDuLieu();
            jdbc.execute("drop table flyway_schema_history");
            var truoc = chup();
            assertThat(catchThrowable(this::nangCap)).isInstanceOf(IllegalStateException.class).hasMessageContaining("flyway_schema_history")
                    .hasMessageContaining("Dữ liệu chưa bị thay đổi");
            assertThat(chup()).isEqualTo(truoc);
        }
    }

    /**
     * Máy lên sau có thể nhìn thấy CSDL đúng lúc máy trước đang tạo bảng dở. Từng tưởng đó là CSDL đời cũ rồi đổi tên bảng của máy kia.
     * Chỉ thử trên MySQL: tệp H2 chỉ một tiến trình mở được.
     */
    @Test
    void nhieuMayKhoiDongLechNhau() throws Exception {
        r = new Random();
        for (int ca = 0; ca < 8; ca++) {
            csdlMoi("mysql", 0);
            if (ca % 4 == 3) {
                flyway("9").migrate();
                jdbc.update("insert into can_ho (id, ma_can_ho, dien_tich) values (1, 'C1', 50)");
            }
            try (var pool = Executors.newFixedThreadPool(3)) {
                List<Callable<Object>> viec = new ArrayList<>();
                for (int i = 0; i < 3; i++) {
                    int tre = i * r.nextInt(150);
                    viec.add(() -> {
                        Thread.sleep(tre);
                        nangCap();
                        return null;
                    });
                }
                for (var f : pool.invokeAll(viec)) f.get();
            }
            assertThat(flyway("latest").info().pending()).isEmpty();
            assertThat(cacBang()).noneMatch(b -> b.startsWith("cu_"));
            assertThat(jdbc.queryForObject("select count(*) from can_ho", Integer.class)).isEqualTo(ca % 4 == 3 ? 1 : 0);
        }
    }
}
