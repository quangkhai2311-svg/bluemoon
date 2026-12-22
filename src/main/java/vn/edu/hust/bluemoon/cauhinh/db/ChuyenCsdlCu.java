package vn.edu.hust.bluemoon.cauhinh.db;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.stereotype.Component;

/**
 * CSDL có từ trước khi dùng Flyway do Hibernate tự tạo: thiếu bảng dong_gop, cột kiểu ENUM, tên ràng buộc ngẫu nhiên,
 * nên các bản nâng cấp sau V1 không chạy được trên đó. Lớp này đổi tên bảng cũ, để V1 tạo bảng đúng chuẩn,
 * chép dữ liệu sang rồi mới cho Flyway chạy tiếp. CSDL mới hoặc đã đi đúng đường Flyway thì không bị đụng tới.
 */
@Component
public class ChuyenCsdlCu implements FlywayMigrationStrategy {

    private static final Logger log = LoggerFactory.getLogger(ChuyenCsdlCu.class);
    private static final String CU = "cu_";
    /** Bảng của V1, bảng cha đứng trước bảng con. */
    private static final List<String> BANG = List.of("can_ho", "ho", "nhan_khau", "bien_dong", "tam_tru_tam_vang",
            "khoan_thu", "dot_dong_gop", "ky_thu", "khoan_phai_thu", "lan_nop", "dong_gop", "tai_khoan");

    @Override
    public void migrate(Flyway flyway) {
        String lichSu = flyway.getConfiguration().getTable();
        try (Connection c = flyway.getConfiguration().getDataSource().getConnection()) {
            khoa(c);
            try {
                chuyenNeuCan(c, flyway, lichSu);
            } finally {
                moKhoa(c);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Không đọc được cấu trúc CSDL", e);
        }
        flyway.migrate();
    }

    private void chuyenNeuCan(Connection c, Flyway flyway, String lichSu) throws SQLException {
        Set<String> dangCo = bang(c);
        if (dangCo.contains(CU + "can_ho")) {
            throw new IllegalStateException("Lần chuyển CSDL cũ trước bị dở, dữ liệu gốc còn trong các bảng "
                    + CU + "*. Hãy khôi phục bản sao lưu rồi chạy lại.");
        }
        // V1 luôn tạo dong_gop. Có lịch sử mà thiếu bảng này nghĩa là CSDL cũ từng bị baseline nhầm thành V1.
        if (dangCo.contains("can_ho") && (!dangCo.contains(lichSu) || !dangCo.contains("dong_gop"))) {
            chuyen(c, flyway, dangCo, lichSu);
        }
    }

    /** Khóa của Flyway chưa có tác dụng ở bước này, nên tự khóa để hai máy chủ khởi động cùng lúc không cùng chuyển. */
    private static void khoa(Connection c) throws SQLException {
        if (!laH2(c) && !List.of("1").equals(chuoi(c, "SELECT GET_LOCK('bluemoon_chuyen_csdl_cu', 10)"))) {
            throw new IllegalStateException("Máy chủ khác đang chuyển CSDL cũ, hãy khởi động lại sau");
        }
    }

    private static void moKhoa(Connection c) throws SQLException {
        if (!laH2(c)) chuoi(c, "SELECT RELEASE_LOCK('bluemoon_chuyen_csdl_cu')");
    }

    private void chuyen(Connection c, Flyway flyway, Set<String> dangCo, String lichSu) throws SQLException {
        // Bản cũ không chặn hai hộ chung một căn, bản mới thì có. Kiểm tra trước khi đổi gì.
        List<String> trung = chuoi(c, "SELECT c.ma_can_ho FROM ho h JOIN can_ho c ON c.id = h.can_ho_id GROUP BY c.ma_can_ho HAVING COUNT(*) > 1");
        if (!trung.isEmpty()) {
            throw new IllegalStateException("Chưa chuyển CSDL cũ: căn hộ có nhiều hộ cùng ở " + trung
                    + ". Hãy sửa bằng bản phần mềm cũ rồi chạy lại. Dữ liệu chưa bị thay đổi.");
        }
        String saoLuu = saoLuuH2(c);
        log.warn("CSDL tạo trước khi có Flyway, bắt đầu chuyển sang cấu trúc mới. Bản sao lưu: {}", saoLuu);
        List<String> cu = BANG.stream().filter(dangCo::contains).toList();
        try {
            for (String b : List.of(lichSu, "vai_tro")) {
                if (dangCo.contains(b)) chay(c, "DROP TABLE " + b);
            }
            for (String b : cu) goKhoaNgoai(c, b);
            for (String b : cu) {
                if (laH2(c)) goTenTrungH2(c, b);
                chay(c, "ALTER TABLE " + b + " RENAME TO " + CU + b);
            }
            Flyway.configure().configuration(flyway.getConfiguration())
                    .baselineOnMigrate(true).baselineVersion("0").target("1").load().migrate();
            chepDuLieu(c, cu);
            for (String b : cu) chay(c, "DROP TABLE " + CU + b);
        } catch (SQLException | RuntimeException e) {
            throw new IllegalStateException("Chưa chuyển được CSDL cũ. Dữ liệu gốc còn trong các bảng " + CU
                    + "* và bản sao lưu: " + saoLuu, e);
        }
        log.warn("Đã chuyển xong {} bảng của CSDL cũ", cu.size());
    }

    private static void chepDuLieu(Connection c, List<String> cu) throws SQLException {
        c.setAutoCommit(false);
        try {
            for (String b : cu) {
                Set<String> chung = cot(c, b);
                chung.retainAll(cot(c, CU + b));
                String ds = String.join(", ", chung);
                chay(c, "INSERT INTO " + b + " (" + ds + ") SELECT " + ds + " FROM " + CU + b + " ORDER BY id");
                if (dem(c, b) != dem(c, CU + b)) throw new IllegalStateException("Bảng " + b + " chép thiếu dòng");
            }
            c.commit();
        } catch (SQLException | RuntimeException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }

    /** H2 chạy từ tệp thì tự sao lưu cạnh tệp dữ liệu. MySQL phải sao lưu bằng mysqldump trước khi nâng cấp. */
    private static String saoLuuH2(Connection c) throws SQLException {
        if (!laH2(c)) return "không có, hãy tự sao lưu MySQL trước khi nâng cấp";
        String tep = chuoi(c, "SELECT DATABASE_PATH()").stream().findFirst().orElse(null);
        if (tep == null) return "không có, CSDL chỉ nằm trong bộ nhớ";
        String dich = tep + "-truoc-nang-cap-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".zip";
        chay(c, "BACKUP TO '" + dich.replace("'", "''") + "'");
        return dich;
    }

    private static void goKhoaNgoai(Connection c, String b) throws SQLException {
        Set<String> ten = new LinkedHashSet<>();
        try (ResultSet r = c.getMetaData().getImportedKeys(c.getCatalog(), c.getSchema(), b)) {
            while (r.next()) ten.add(r.getString("FK_NAME"));
        }
        for (String t : ten) chay(c, "ALTER TABLE " + b + " DROP CONSTRAINT " + trich(c, t));
    }

    /** Trong H2 tên ràng buộc và chỉ mục là duy nhất trên cả schema, nên phải gỡ để V1 dùng lại được. */
    private static void goTenTrungH2(Connection c, String b) throws SQLException {
        for (String t : chuoi(c, "SELECT constraint_name FROM information_schema.table_constraints WHERE table_schema = '"
                + c.getSchema() + "' AND table_name = '" + b + "' AND constraint_type = 'UNIQUE'")) {
            chay(c, "ALTER TABLE " + b + " DROP CONSTRAINT " + trich(c, t));
        }
        for (String t : chuoi(c, "SELECT index_name FROM information_schema.indexes WHERE table_schema = '"
                + c.getSchema() + "' AND table_name = '" + b + "' AND index_type_name <> 'PRIMARY KEY'")) {
            chay(c, "DROP INDEX IF EXISTS " + trich(c, t));
        }
    }

    private static Set<String> bang(Connection c) throws SQLException {
        Set<String> ds = new LinkedHashSet<>();
        try (ResultSet r = c.getMetaData().getTables(c.getCatalog(), c.getSchema(), "%", null)) {
            while (r.next()) ds.add(r.getString("TABLE_NAME").toLowerCase(Locale.ROOT));
        }
        return ds;
    }

    private static Set<String> cot(Connection c, String b) throws SQLException {
        Set<String> ds = new LinkedHashSet<>();
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT * FROM " + b + " WHERE 1 = 0")) {
            for (int i = 1; i <= r.getMetaData().getColumnCount(); i++) {
                ds.add(r.getMetaData().getColumnName(i).toLowerCase(Locale.ROOT));
            }
        }
        return ds;
    }

    private static boolean laH2(Connection c) throws SQLException {
        return "H2".equals(c.getMetaData().getDatabaseProductName());
    }

    private static String trich(Connection c, String ten) throws SQLException {
        DatabaseMetaData m = c.getMetaData();
        return m.getIdentifierQuoteString() + ten + m.getIdentifierQuoteString();
    }

    private static long dem(Connection c, String b) throws SQLException {
        return Long.parseLong(chuoi(c, "SELECT COUNT(*) FROM " + b).getFirst());
    }

    private static List<String> chuoi(Connection c, String sql) throws SQLException {
        List<String> ds = new ArrayList<>();
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            while (r.next()) {
                if (r.getString(1) != null) ds.add(r.getString(1));
            }
        }
        return ds;
    }

    private static void chay(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }
}
