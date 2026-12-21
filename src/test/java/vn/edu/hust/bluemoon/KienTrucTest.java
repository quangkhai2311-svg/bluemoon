package vn.edu.hust.bluemoon;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.spi.ToolProvider;
import org.junit.jupiter.api.Test;

/** Kiểm tra bytecode đã biên dịch bằng jdeps có sẵn trong JDK, kể cả lời gọi bên trong lambda. */
class KienTrucTest {
    private static final String GOC = "vn.edu.hust.bluemoon.";

    @Test
    void kiemTraChieuPhuThuoc() throws Exception {
        var jdeps = ToolProvider.findFirst("jdeps").orElseThrow();
        var classes = Path.of(BlueMoonApplication.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        var log = new StringWriter();
        var out = new PrintWriter(log);
        int ma = jdeps.run(out, out, "-verbose:class", "-filter:none", classes.toString());
        assertThat(ma).as(log.toString()).isZero();
        var loi = new ArrayList<String>();
        int soCanh = 0;
        for (String dong : log.toString().lines().toList()) {
            String[] cot = dong.strip().split("\\s+");
            if (cot.length < 3 || !cot[0].startsWith(GOC) || !cot[1].equals("->")) continue;
            soCanh++;
            String tu = cot[0];
            String den = cot[2];
            boolean controller = tu.split("\\$")[0].endsWith("Controller");
            boolean service = tu.contains(".service.");
            boolean truyCapDb = den.contains(".repo.") || den.startsWith("org.springframework.jdbc.")
                    || den.startsWith("org.springframework.data.jpa.") || den.equals("jakarta.persistence.EntityManager")
                    || den.startsWith("java.sql.") || den.equals("javax.sql.DataSource");
            if (den.startsWith(GOC) && den.contains(".repo.") && !tu.contains(".gateway.") && !tu.contains(".repo.")
                    || controller && (truyCapDb || den.contains(".gateway.") || den.startsWith(GOC + "cauhinh.db.")
                        || den.startsWith("org.springframework.transaction."))
                    || service && (truyCapDb || den.startsWith(GOC + "api.") || den.startsWith("jakarta.servlet.")
                        || den.startsWith("org.springframework.web.") || den.startsWith("org.springframework.http."))
                    || tu.contains(".entity.") && den.startsWith(GOC) && den.contains(".dto.")
                    || tu.startsWith(GOC + "cauhinh.") && den.startsWith(GOC) && den.contains(".service.")) {
                loi.add(tu + " -> " + den);
            }
        }
        assertThat(soCanh).isPositive();
        assertThat(loi).isEmpty();
    }
}
