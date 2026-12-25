package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.jdbc.core.JdbcTemplate;

/** Các cờ kết nối của application-mysql.properties bớt lượt hỏi CSDL, nhưng không được làm mất lớp bảo vệ nào. */
@SpringBootTest
class KetNoiMySqlTest {

    @Autowired JdbcTemplate jdbc;
    @Value("${spring.datasource.url}") String url;
    @Value("${spring.datasource.username}") String nguoiDung;
    @Value("${spring.datasource.password:}") String matKhau;

    @Test
    void coKetNoiVanGiuCachLyVaChanGhiKhiChiDoc() throws Exception {
        assumeTrue(url.startsWith("jdbc:mysql:"));
        String that = PropertiesLoaderUtils.loadProperties(new ClassPathResource("application-mysql.properties")).getProperty("spring.datasource.url");
        String co = that.substring(that.indexOf('?'));
        jdbc.execute("create table if not exists thu_ket_noi (a int)");
        try (Connection c = DriverManager.getConnection(url.replaceAll("\\?.*", "") + co, nguoiDung, matKhau); Statement s = c.createStatement()) {
            for (int muc : new int[]{Connection.TRANSACTION_READ_COMMITTED, Connection.TRANSACTION_REPEATABLE_READ, Connection.TRANSACTION_READ_COMMITTED}) {
                c.setTransactionIsolation(muc);
                try (ResultSet r = s.executeQuery("select @@session.transaction_isolation")) {
                    r.next();
                    assertThat(r.getString(1)).isEqualTo(muc == Connection.TRANSACTION_READ_COMMITTED ? "READ-COMMITTED" : "REPEATABLE-READ");
                }
            }
            c.setAutoCommit(false);
            c.setReadOnly(true);
            assertThatThrownBy(() -> s.executeUpdate("insert into thu_ket_noi values (1)")).isInstanceOf(SQLException.class);
            assertThatThrownBy(() -> c.prepareStatement("insert into thu_ket_noi values (1)").executeUpdate()).isInstanceOf(SQLException.class);
            c.rollback();
            c.setReadOnly(false);
            s.executeUpdate("insert into thu_ket_noi values (2)");
            c.rollback();
            c.setAutoCommit(true);
            assertThat(jdbc.queryForObject("select count(*) from thu_ket_noi", Long.class)).isZero();
        } finally {
            jdbc.execute("drop table thu_ket_noi");
        }
    }
}
