package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.spi.ToolProvider;
import org.junit.jupiter.api.Test;

/**
 * Mỗi tầng chỉ thấy tầng ngay dưới: api → service → DbGateway → repo; service và repo chỉ gặp nhau ở câu hỏi (truyvan).
 * Kiểm tra bytecode đã biên dịch bằng jdeps có sẵn trong JDK, kể cả lời gọi bên trong lambda.
 */
class KienTrucTest {
    private static final String GOC = "vn.edu.hust.bluemoon.";
    private static final Pattern LOP_SERVICE = Pattern.compile("\\.service\\.\\w+Service\\b");

    @Test
    void kiemTraChieuPhuThuoc() throws Exception {
        var jdeps = ToolProvider.findFirst("jdeps").orElseThrow();
        var classes = Path.of(BlueMoonApplication.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        var log = new StringWriter();
        var out = new PrintWriter(log);
        int ma = jdeps.run(out, out, "-verbose:class", "-filter:none", classes.toString());
        assertThat(ma).as(log.toString()).isZero();
        var loi = new ArrayList<String>();
        var phuThuoc = new TreeMap<String, Set<String>>();
        int soCanh = 0;
        for (String dong : log.toString().lines().toList()) {
            String[] cot = dong.strip().split("\\s+");
            if (cot.length < 3 || !cot[0].startsWith(GOC) || !cot[1].equals("->")) continue;
            soCanh++;
            String tu = cot[0];
            String den = cot[2];
            boolean api = tu.startsWith(GOC + "api.");
            boolean service = tu.contains(".service.");
            boolean truyCapDb = den.startsWith("org.springframework.jdbc.")
                    || den.startsWith("org.springframework.data.jpa.") || den.equals("jakarta.persistence.EntityManager")
                    || den.startsWith("java.sql.") && !den.equals("java.sql.SQLException") || den.equals("javax.sql.DataSource");
            if (den.startsWith(GOC) && den.contains(".repo.") && !tu.contains(".repo.")
                    || tu.contains(".repo.") && den.contains(".service.")
                    || api && den.contains(".truyvan.")
                    || tu.contains(".truyvan.") && den.contains(".service.")
                    || LOP_SERVICE.matcher(tu).find() && den.equals(GOC + "chung.NghiepVuException")
                    || tu.contains(".gateway.")
                    || api && (truyCapDb || den.startsWith(GOC + "cauhinh.db.")
                        || den.startsWith("org.springframework.transaction.")
                            && !den.startsWith("org.springframework.transaction.event."))
                    || service && (truyCapDb || den.startsWith(GOC + "api.") || den.startsWith("jakarta.servlet.")
                        || den.startsWith("org.springframework.web.") || den.startsWith("org.springframework.http."))
                    || tu.contains(".entity.") && den.startsWith(GOC) && den.contains(".dto.")
                    || den.startsWith("org.hibernate.") && (den.contains(".spi.") || den.contains(".internal."))
                    || module(tu).equals("cauhinh") && den.startsWith(GOC) && !Set.of("cauhinh", "chung").contains(module(den))) {
                loi.add(tu + " -> " + den);
            }
            if (den.startsWith(GOC) && !module(tu).equals(module(den))) {
                phuThuoc.computeIfAbsent(module(tu), k -> new TreeSet<>()).add(module(den));
            }
        }
        assertThat(soCanh).isPositive();
        assertThat(loi).isEmpty();
        // Gỡ dần module không còn phụ thuộc module nào khác; còn sót lại là có vòng. Module mới tự được kiểm tra.
        while (phuThuoc.values().removeIf(den -> den.stream().noneMatch(phuThuoc::containsKey))) { }
        assertThat(phuThuoc).as("các module phụ thuộc vòng").isEmpty();
    }

    private static String module(String lop) {
        String[] p = lop.substring(GOC.length()).split("\\.");
        return p.length > 1 ? p[0] : "goc";
    }
}
