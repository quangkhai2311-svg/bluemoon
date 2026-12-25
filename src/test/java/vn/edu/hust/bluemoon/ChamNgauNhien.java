package vn.edu.hust.bluemoon;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.ThreadLocalRandom;

import javax.sql.DataSource;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.datasource.AbstractDataSource;

/**
 * Thỉnh thoảng dừng vài mili giây trước một câu SQL. Khe giữa lúc đọc và lúc ghi của một thao tác thường chưa tới 1 ms,
 * không nới ra thì các luồng gần như không bao giờ chen được vào giữa và bài chạy cùng lúc chẳng thử được gì.
 */
@TestConfiguration
class ChamNgauNhien {

    static volatile boolean bat;

    @Bean
    static BeanPostProcessor chamTruocCauSql() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String ten) {
                return bean instanceof DataSource goc && !(bean instanceof Cham) ? new Cham(goc) : bean;
            }
        };
    }

    private static final class Cham extends AbstractDataSource {
        private final DataSource goc;

        Cham(DataSource goc) {
            this.goc = goc;
        }

        @Override
        public Connection getConnection() throws SQLException {
            return boc(goc.getConnection());
        }

        @Override
        public Connection getConnection(String ten, String matKhau) throws SQLException {
            return boc(goc.getConnection(ten, matKhau));
        }

        private static Connection boc(Connection c) {
            return (Connection) Proxy.newProxyInstance(Cham.class.getClassLoader(), new Class<?>[]{Connection.class}, (p, ham, doiSo) -> {
                if (bat && (ham.getName().equals("prepareStatement") || ham.getName().equals("commit")) && ThreadLocalRandom.current().nextInt(5) == 0) {
                    Thread.sleep(1 + ThreadLocalRandom.current().nextInt(6));
                }
                try {
                    return ham.invoke(c, doiSo);
                } catch (InvocationTargetException e) {
                    throw e.getCause();
                }
            });
        }
    }
}
