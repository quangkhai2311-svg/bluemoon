package vn.edu.hust.bluemoon.cauhinh.db;

import jakarta.persistence.EntityManagerFactory;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DelegatingDataSource;
import org.springframework.stereotype.Component;
import vn.edu.hust.bluemoon.chung.BangEntity;
import vn.edu.hust.bluemoon.chung.ThucThe;

/** Mỗi bảng có một dòng trong {@code cong_ghi} để {@link KiemTraCuoi} khóa. Bảng mới tự có dòng khi khởi động. */
@Component
class CongGhi implements SmartInitializingSingleton {

    private final EntityManagerFactory emf;
    private final JdbcTemplate jdbc;

    CongGhi(EntityManagerFactory emf, JdbcTemplate jdbc) {
        this.emf = emf;
        this.jdbc = jdbc;
    }

    @Override
    public void afterSingletonsInstantiated() {
        Set<String> cacBang = emf.getMetamodel().getEntities().stream().map(e -> BangEntity.tenBang(e.getJavaType().asSubclass(ThucThe.class))).collect(Collectors.toSet());
        cacBang.removeAll(Set.copyOf(jdbc.queryForList("select ten from cong_ghi", String.class)));
        for (String bang : cacBang) {
            try {
                jdbc.update("insert into cong_ghi (ten) values (?)", bang);
            } catch (DuplicateKeyException e) {
                // Máy khác trong cụm khởi động cùng lúc đã thêm.
            }
        }
    }

    /** Cho {@link KiemTraCuoi} thấy mọi câu SQL, kể cả native và JDBC, nên không ai phải khai mình đọc hay ghi bảng nào. */
    @Component
    static class NgheSql implements BeanPostProcessor {

        private static final Pattern CO_SQL = Pattern.compile("prepare|execute|addBatch");

        @Override
        public Object postProcessAfterInitialization(Object bean, String ten) {
            if (!(bean instanceof DataSource goc) || bean instanceof DelegatingDataSource) return bean;
            return new DelegatingDataSource(goc) {
                @Override
                public Connection getConnection() throws SQLException {
                    return nghe(super.getConnection());
                }

                @Override
                public Connection getConnection(String nguoiDung, String matKhau) throws SQLException {
                    return nghe(super.getConnection(nguoiDung, matKhau));
                }
            };
        }

        private static Connection nghe(Connection goc) {
            return boc(Connection.class, goc);
        }

        /** SQL nằm ở prepare... của Connection, hoặc ở execute.../addBatch của Statement thường. */
        private static <T> T boc(Class<T> loai, T goc) {
            return loai.cast(Proxy.newProxyInstance(NgheSql.class.getClassLoader(), new Class<?>[]{loai}, (p, ham, doiSo) -> {
                if (doiSo != null && doiSo[0] instanceof String sql && CO_SQL.matcher(ham.getName()).lookingAt()) {
                    BangDaDoc.sapChay(sql);
                    KiemTraCuoi cuoi = KiemTraCuoi.hienTai();
                    if (cuoi != null) cuoi.sapChay(CauLenh.doc(sql));
                }
                try {
                    Object kq = ham.invoke(goc, doiSo);
                    return ham.getName().equals("createStatement") ? boc(Statement.class, (Statement) kq) : kq;
                } catch (InvocationTargetException e) {
                    throw e.getCause();
                }
            }));
        }
    }

    /**
     * @param kieu select, insert, update, delete...
     * @param tu   mọi từ có thể là tên bảng, theo thứ tự trong câu. Lấy thừa chỉ làm giữ thêm cổng, không làm sai.
     */
    record CauLenh(String kieu, Set<String> tu) {

        private static final int SO_CAU_NHO = 2000;
        private static final Map<String, CauLenh> DA_DOC = new ConcurrentHashMap<>();

        static CauLenh doc(String sql) {
            CauLenh c = DA_DOC.get(sql);
            if (c != null) return c;
            if (DA_DOC.size() >= SO_CAU_NHO) DA_DOC.clear();
            Set<String> tu = new LinkedHashSet<>();
            for (String t : sql.replaceAll("(?s)/\\*.*?\\*/|'[^']*'", " ").toLowerCase().split("\\W+")) if (!t.isEmpty()) tu.add(t);
            c = new CauLenh(tu.isEmpty() ? "" : tu.iterator().next(), tu);
            DA_DOC.put(sql, c);
            return c;
        }

        boolean ghi() {
            return !kieu.equals("select") && !kieu.equals("with") && !kieu.equals("set");
        }
    }
}
